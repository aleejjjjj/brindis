package com.example.data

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

class SharedOutingRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Debes iniciar sesión con Google primero.")

    private fun sharedCollection() = db.collection("sharedOutings")

    private fun safeMemberName(raw: String): String =
        raw.trim().ifBlank { "Amigo" }.take(60)

    fun observeSharedOutings(
        userId: String,
        yearFilter: Int? = null,
        limit: Long = DEFAULT_SHARED_PAGE_SIZE
    ): Flow<List<SharedOuting>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "La sesión cambió; evitando consulta cruzada." }
        var query: Query = sharedCollection()
            .whereArrayContains("memberUids", uid)
        if (yearFilter != null) {
            query = query.whereEqualTo("year", yearFilter)
        }
        query = query
            .orderBy("outingDateMillis", Query.Direction.DESCENDING)
            .limit(limit.coerceIn(1L, MAX_SHARED_LIMIT))
        emitAll(
            query
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SharedOuting::class.java,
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
                        handleFirestoreError(exceptionToLog, OperationType.LIST, "sharedOutings")
                    }
                    throw error
                }
        )
    }

    fun observeEntries(
        sharedId: String,
        limit: Long = DEFAULT_ENTRIES_PAGE_SIZE
    ): Flow<List<SharedEntry>> = flow {
        val uid = requireUserId()
        val path = "sharedOutings/$sharedId/entries"
        emitAll(
            sharedCollection()
                .document(sharedId)
                .collection("entries")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limit.coerceIn(1L, MAX_ENTRIES_LIMIT))
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SharedEntry::class.java,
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

    fun observePhotos(
        sharedId: String,
        limit: Long = DEFAULT_PHOTOS_PAGE_SIZE
    ): Flow<List<SharedPhoto>> = flow {
        val uid = requireUserId()
        val path = "sharedOutings/$sharedId/photos"
        emitAll(
            sharedCollection()
                .document(sharedId)
                .collection("photos")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limit.coerceIn(1L, MAX_PHOTOS_LIMIT))
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SharedPhoto::class.java,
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

    suspend fun createSharedOuting(
        ownerUid: String,
        ownerName: String,
        draft: OutingDraft
    ): Result<String> {
        val code = generateInviteCode(8)
        val path = "sharedOutings/$code"
        return try {
            val uid = requireUserId()
            check(uid == ownerUid) { "La sesión cambió." }

            val cleanTitle = draft.title.trim()
            require(cleanTitle.isNotEmpty() && cleanTitle.length <= 120) {
                "El título debe tener entre 1 y 120 caracteres."
            }
            val cleanName = safeMemberName(ownerName)
            val cleanPhotos = draft.photosBase64
                .filter { it.isNotBlank() && it.length <= 300_000 }
                .take(3)
            val coverBase64 = cleanPhotos.firstOrNull()?.let {
                ImageEncoding.createCoverThumbnail(it)
            }
            val (year, month, dayOfWeek) = draft.dateParts()

            val beer = draft.beerCount.coerceIn(0, 50)
            val wine = draft.wineCount.coerceIn(0, 50)
            val cocktail = draft.cocktailCount.coerceIn(0, 50)
            val spirit = draft.spiritCount.coerceIn(0, 50)
            val mocktail = draft.mocktailCount.coerceIn(0, 50)
            val other = draft.otherCount.coerceIn(0, 50)
            val totalDrinks = (beer + wine + cocktail + spirit + mocktail + other).coerceIn(0, 500)

            val payload = mutableMapOf<String, Any?>(
                "ownerId" to uid,
                "inviteCode" to code,
                "memberUids" to listOf(uid),
                "memberNames" to mapOf(uid to cleanName),
                "title" to cleanTitle,
                "anecdote" to draft.anecdote.trim().take(1500),
                "location" to draft.location.trim().take(120),
                "outingDateMillis" to draft.outingDateMillis.coerceAtLeast(1L),
                "year" to year,
                "month" to month,
                "dayOfWeek" to dayOfWeek,
                "mood" to draft.mood.name,
                "rating" to draft.rating.coerceIn(1, 5),
                "favoriteDrinkName" to draft.favoriteDrinkName.trim().take(80),
                "beerCount" to beer,
                "wineCount" to wine,
                "cocktailCount" to cocktail,
                "spiritCount" to spirit,
                "mocktailCount" to mocktail,
                "otherCount" to other,
                "totalDrinks" to totalDrinks,
                "friends" to draft.friends.map { it.trim() }.filter { it.isNotEmpty() }.take(20),
                "photoCount" to cleanPhotos.size,
                "entryCount" to 0,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (coverBase64 != null) {
                payload["coverPhotoBase64"] = coverBase64
            }

            // Commit parent outing + initial photos atomically (rules use getAfter())
            val docRef = sharedCollection().document(code)
            val batch = db.batch()
            batch.set(docRef, payload.filterValues { it != null })
            cleanPhotos.forEach { base64 ->
                val photoDoc = docRef.collection("photos").document()
                batch.set(
                    photoDoc,
                    mapOf(
                        "sharedId" to code,
                        "uploaderUid" to uid,
                        "uploaderName" to cleanName,
                        "imageBase64" to base64,
                        "caption" to "",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()

            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSharedOuting(
        ownerUid: String,
        sharedId: String,
        draft: OutingDraft
    ): Result<Unit> {
        val path = "sharedOutings/$sharedId"
        return try {
            val uid = requireUserId()
            check(uid == ownerUid) { "Solo el creador puede editar los datos principales de la salida." }
            val cleanTitle = draft.title.trim()
            require(cleanTitle.isNotEmpty() && cleanTitle.length <= 120) {
                "El título debe tener entre 1 y 120 caracteres."
            }
            val (year, month, dayOfWeek) = draft.dateParts()
            val beer = draft.beerCount.coerceIn(0, 50)
            val wine = draft.wineCount.coerceIn(0, 50)
            val cocktail = draft.cocktailCount.coerceIn(0, 50)
            val spirit = draft.spiritCount.coerceIn(0, 50)
            val mocktail = draft.mocktailCount.coerceIn(0, 50)
            val other = draft.otherCount.coerceIn(0, 50)
            val totalDrinks = (beer + wine + cocktail + spirit + mocktail + other).coerceIn(0, 500)

            val updates = mapOf<String, Any>(
                "title" to cleanTitle,
                "anecdote" to draft.anecdote.trim().take(1500),
                "location" to draft.location.trim().take(120),
                "outingDateMillis" to draft.outingDateMillis.coerceAtLeast(1L),
                "year" to year,
                "month" to month,
                "dayOfWeek" to dayOfWeek,
                "mood" to draft.mood.name,
                "rating" to draft.rating.coerceIn(1, 5),
                "favoriteDrinkName" to draft.favoriteDrinkName.trim().take(80),
                "beerCount" to beer,
                "wineCount" to wine,
                "cocktailCount" to cocktail,
                "spiritCount" to spirit,
                "mocktailCount" to mocktail,
                "otherCount" to other,
                "totalDrinks" to totalDrinks,
                "friends" to draft.friends.map { it.trim() }.filter { it.isNotEmpty() }.take(20),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            sharedCollection().document(sharedId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinByInviteCode(
        userId: String,
        displayName: String,
        rawCode: String
    ): Result<String> {
        val code = normalizeInviteCode(rawCode)
        if (code.length < 6) {
            return Result.failure(IllegalArgumentException("Escribe un código válido de invitación."))
        }
        val path = "sharedOutings/$code"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "La sesión cambió." }
            val cleanName = safeMemberName(displayName)

            val docRef = sharedCollection().document(code)
            docRef.update(
                mapOf(
                    "memberUids" to FieldValue.arrayUnion(uid),
                    "memberNames.$uid" to cleanName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            val msg = when (e.code) {
                FirebaseFirestoreException.Code.NOT_FOUND ->
                    "No encontramos ninguna salida con el código $code."
                FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                    "No se pudo unir: verifica el código o que no esté llena."
                else -> e.localizedMessage ?: "No pudimos unirte a la salida."
            }
            Result.failure(IllegalStateException(msg))
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun leaveSharedOuting(userId: String, sharedId: String): Result<Unit> {
        val path = "sharedOutings/$sharedId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "La sesión cambió." }
            sharedCollection().document(sharedId).update(
                mapOf(
                    "memberUids" to FieldValue.arrayRemove(uid),
                    "memberNames.$uid" to FieldValue.delete(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSharedOuting(ownerUid: String, sharedId: String): Result<Unit> {
        val path = "sharedOutings/$sharedId"
        return try {
            val uid = requireUserId()
            check(uid == ownerUid) { "La sesión cambió." }
            val docRef = sharedCollection().document(sharedId)
            val entriesSnap = docRef.collection("entries").get().await()
            val photosSnap = docRef.collection("photos").get().await()
            val batch = db.batch()
            entriesSnap.documents.forEach { batch.delete(it.reference) }
            photosSnap.documents.forEach { batch.delete(it.reference) }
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

    suspend fun addEntry(
        sharedId: String,
        authorUid: String,
        authorName: String,
        text: String,
        drinkName: String,
        drinksCount: Int
    ): Result<Unit> {
        val path = "sharedOutings/$sharedId/entries"
        return try {
            val uid = requireUserId()
            check(uid == authorUid) { "La sesión cambió." }
            val cleanText = text.trim().take(1000)
            val cleanDrink = drinkName.trim().take(80)
            val cleanCount = drinksCount.coerceIn(0, 50)
            require(cleanText.isNotEmpty() || cleanDrink.isNotEmpty() || cleanCount > 0) {
                "Escribe una anécdota o registra una bebida."
            }

            val docRef = sharedCollection().document(sharedId)
            val entryRef = docRef.collection("entries").document()
            val batch = db.batch()
            batch.set(
                entryRef,
                mapOf(
                    "sharedId" to sharedId,
                    "authorUid" to uid,
                    "authorName" to safeMemberName(authorName),
                    "text" to cleanText,
                    "drinkName" to cleanDrink,
                    "drinksCount" to cleanCount,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            val parentUpdates = mutableMapOf<String, Any>(
                "entryCount" to FieldValue.increment(1),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanCount > 0) {
                parentUpdates["totalDrinks"] = FieldValue.increment(cleanCount.toLong())
            }
            batch.update(docRef, parentUpdates)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteEntry(
        sharedId: String,
        entryId: String,
        currentEntryCount: Int,
        currentTotalDrinks: Int,
        drinksToSubtract: Int
    ): Result<Unit> {
        val path = "sharedOutings/$sharedId/entries/$entryId"
        return try {
            requireUserId()
            val docRef = sharedCollection().document(sharedId)
            val batch = db.batch()
            batch.delete(docRef.collection("entries").document(entryId))
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (currentEntryCount > 0) {
                updates["entryCount"] = FieldValue.increment(-1)
            }
            val safeSubtract = drinksToSubtract.coerceAtLeast(0)
            if (safeSubtract > 0 && currentTotalDrinks >= safeSubtract) {
                updates["totalDrinks"] = FieldValue.increment(-safeSubtract.toLong())
            }
            batch.update(docRef, updates)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addPhoto(
        sharedId: String,
        uploaderUid: String,
        uploaderName: String,
        imageBase64: String,
        caption: String,
        shouldSetCover: Boolean
    ): Result<Unit> {
        val path = "sharedOutings/$sharedId/photos"
        return try {
            val uid = requireUserId()
            check(uid == uploaderUid) { "La sesión cambió." }
            require(imageBase64.isNotBlank() && imageBase64.length <= 300_000) {
                "La foto es demasiado pesada."
            }

            val docRef = sharedCollection().document(sharedId)
            val photoRef = docRef.collection("photos").document()
            val batch = db.batch()
            batch.set(
                photoRef,
                mapOf(
                    "sharedId" to sharedId,
                    "uploaderUid" to uid,
                    "uploaderName" to safeMemberName(uploaderName),
                    "imageBase64" to imageBase64,
                    "caption" to caption.trim().take(200),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            val updates = mutableMapOf<String, Any>(
                "photoCount" to FieldValue.increment(1),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (shouldSetCover) {
                ImageEncoding.createCoverThumbnail(imageBase64)?.let { thumb ->
                    updates["coverPhotoBase64"] = thumb
                }
            }
            batch.update(docRef, updates)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePhoto(
        sharedId: String,
        photoId: String,
        currentPhotoCount: Int
    ): Result<Unit> {
        val path = "sharedOutings/$sharedId/photos/$photoId"
        return try {
            requireUserId()
            val docRef = sharedCollection().document(sharedId)
            val batch = db.batch()
            batch.delete(docRef.collection("photos").document(photoId))
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (currentPhotoCount > 0) {
                updates["photoCount"] = FieldValue.increment(-1)
            }
            batch.update(docRef, updates)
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
        const val DEFAULT_SHARED_PAGE_SIZE = 30L
        const val MAX_SHARED_LIMIT = 200L
        const val DEFAULT_ENTRIES_PAGE_SIZE = 50L
        const val MAX_ENTRIES_LIMIT = 200L
        const val DEFAULT_PHOTOS_PAGE_SIZE = 15L
        const val MAX_PHOTOS_LIMIT = 30L
    }
}
