package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class OutingRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Debes iniciar sesión con Google antes de acceder a Firestore.")

    private fun outingsCollection(uid: String) =
        db.collection("users").document(uid).collection("outings")

    fun observeOutings(
        userId: String,
        yearFilter: Int? = null,
        limit: Long = DEFAULT_PAGE_SIZE
    ): Flow<List<Outing>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "La sesión cambió; evitando consulta cruzada." }
        val path = "users/$uid/outings"
        var query: Query = outingsCollection(uid)
        if (yearFilter != null) {
            query = query.whereEqualTo("year", yearFilter)
        }
        query = query
            .orderBy("outingDateMillis", Query.Direction.DESCENDING)
            .limit(limit.coerceIn(1L, MAX_QUERY_LIMIT))
        emitAll(
            query
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Outing::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun getOutingPhotos(userId: String, outingId: String): Result<List<OutingPhoto>> {
        val path = "users/$userId/outings/$outingId/photos"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "La sesión cambió." }
            require(outingId.isNotBlank()) { "El ID de la salida no puede estar vacío." }
            val snapshot = outingsCollection(uid)
                .document(outingId)
                .collection("photos")
                .orderBy("sortOrder", Query.Direction.ASCENDING)
                .limit(MAX_PHOTOS_PER_OUTING.toLong())
                .get()
                .await()
            val photos = snapshot.toObjects(
                OutingPhoto::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            Result.success(photos)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun saveOuting(userId: String, draft: OutingDraft): Result<String> {
        val isEdit = !draft.existingId.isNullOrBlank()
        val path = "users/$userId/outings/${draft.existingId ?: "new"}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "La sesión cambió; no se puede guardar." }

            val cleanTitle = draft.title.trim()
            require(cleanTitle.isNotEmpty() && cleanTitle.length <= 120) {
                "El título debe tener entre 1 y 120 caracteres."
            }
            val cleanAnecdote = draft.anecdote.trim().take(1500)
            val cleanLocation = draft.location.trim().take(120)
            val cleanFavDrink = draft.favoriteDrinkName.trim().take(80)
            val cleanFriends = draft.friends
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .take(20)
            val cleanPhotos = draft.photosBase64
                .filter { it.isNotBlank() && it.length <= 300_000 }
                .take(3)
            val coverBase64 = cleanPhotos.firstOrNull()?.let {
                ImageEncoding.createCoverThumbnail(it)
            }

            val (year, month, dayOfWeek) = draft.dateParts()
            val docRef = if (isEdit) {
                outingsCollection(uid).document(draft.existingId!!)
            } else {
                outingsCollection(uid).document()
            }
            val outingId = docRef.id

            val beer = draft.beerCount.coerceIn(0, 50)
            val wine = draft.wineCount.coerceIn(0, 50)
            val cocktail = draft.cocktailCount.coerceIn(0, 50)
            val spirit = draft.spiritCount.coerceIn(0, 50)
            val mocktail = draft.mocktailCount.coerceIn(0, 50)
            val other = draft.otherCount.coerceIn(0, 50)
            val totalDrinks = (beer + wine + cocktail + spirit + mocktail + other).coerceIn(0, 300)

            val commonFields = mutableMapOf<String, Any?>(
                "title" to cleanTitle,
                "anecdote" to cleanAnecdote,
                "location" to cleanLocation,
                "outingDateMillis" to draft.outingDateMillis.coerceAtLeast(1L),
                "year" to year,
                "month" to month,
                "dayOfWeek" to dayOfWeek,
                "mood" to draft.mood.name,
                "rating" to draft.rating.coerceIn(1, 5),
                "favoriteDrinkName" to cleanFavDrink,
                "beerCount" to beer,
                "wineCount" to wine,
                "cocktailCount" to cocktail,
                "spiritCount" to spirit,
                "mocktailCount" to mocktail,
                "otherCount" to other,
                "totalDrinks" to totalDrinks,
                "friends" to cleanFriends,
                "photoCount" to cleanPhotos.size,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            // Commit parent outing + deterministic photo slots in ONE atomic batch (0 pre-reads)
            val batch = db.batch()
            if (isEdit) {
                commonFields["coverPhotoBase64"] = coverBase64 ?: FieldValue.delete()
                @Suppress("UNCHECKED_CAST")
                batch.update(docRef, commonFields as Map<String, Any>)
            } else {
                commonFields["userId"] = uid
                commonFields["createdAt"] = FieldValue.serverTimestamp()
                if (coverBase64 != null) {
                    commonFields["coverPhotoBase64"] = coverBase64
                }
                batch.set(docRef, commonFields.filterValues { it != null })
            }

            val photosRef = docRef.collection("photos")
            cleanPhotos.forEachIndexed { index, base64 ->
                val photoDoc = photosRef.document("photo_$index")
                batch.set(
                    photoDoc,
                    mapOf(
                        "userId" to uid,
                        "outingId" to outingId,
                        "imageBase64" to base64,
                        "sortOrder" to index,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            if (isEdit) {
                for (index in cleanPhotos.size until MAX_PHOTOS_PER_OUTING) {
                    batch.delete(photosRef.document("photo_$index"))
                }
            }
            batch.commit().await()

            Result.success(outingId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (isEdit) OperationType.UPDATE else OperationType.CREATE,
                path
            )
            Result.failure(e)
        }
    }

    suspend fun deleteOuting(userId: String, outingId: String): Result<Unit> {
        val path = "users/$userId/outings/$outingId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "La sesión cambió." }
            require(outingId.isNotBlank()) { "El ID de la salida no puede estar vacío." }

            val docRef = outingsCollection(uid).document(outingId)
            val photosRef = docRef.collection("photos")
            // Delete deterministic photo slots + parent in one atomic batch (no pre-read needed)
            val batch = db.batch()
            for (index in 0 until MAX_PHOTOS_PER_OUTING) {
                batch.delete(photosRef.document("photo_$index"))
            }
            batch.delete(docRef)
            batch.commit().await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    companion object {
        const val DEFAULT_PAGE_SIZE = 50L
        const val MAX_QUERY_LIMIT = 500L
        const val MAX_PHOTOS_PER_OUTING = 3
    }
}
