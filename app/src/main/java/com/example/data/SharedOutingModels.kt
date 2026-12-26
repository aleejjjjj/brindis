package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.security.SecureRandom
import java.util.Locale

@Keep
@IgnoreExtraProperties
data class SharedOuting(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val inviteCode: String = "",
    val memberUids: List<String> = emptyList(),
    val memberNames: Map<String, String> = emptyMap(),
    val title: String = "",
    val anecdote: String = "",
    val location: String = "",
    val outingDateMillis: Long = 0L,
    val year: Int = 2026,
    val month: Int = 1,
    val dayOfWeek: Int = 5,
    val mood: String = OutingMood.CHILL.name,
    val rating: Int = 5,
    val favoriteDrinkName: String = "",
    val beerCount: Int = 0,
    val wineCount: Int = 0,
    val cocktailCount: Int = 0,
    val spiritCount: Int = 0,
    val mocktailCount: Int = 0,
    val otherCount: Int = 0,
    val totalDrinks: Int = 0,
    val friends: List<String> = emptyList(),
    val coverPhotoBase64: String? = null,
    val photoCount: Int = 0,
    val entryCount: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val moodEnum: OutingMood
        get() = OutingMood.fromRaw(mood)

    val displayCode: String
        get() = inviteCode.ifBlank { id }

    fun displayMembers(): List<Pair<String, String>> =
        memberUids.map { uid -> uid to (memberNames[uid]?.ifBlank { "Amigo" } ?: "Amigo") }

    fun countFor(category: DrinkCategory): Int = when (category) {
        DrinkCategory.BEER -> beerCount
        DrinkCategory.WINE -> wineCount
        DrinkCategory.COCKTAIL -> cocktailCount
        DrinkCategory.SPIRIT -> spiritCount
        DrinkCategory.MOCKTAIL -> mocktailCount
        DrinkCategory.OTHER -> otherCount
    }

    fun computedTotalDrinks(): Int =
        beerCount + wineCount + cocktailCount + spiritCount + mocktailCount + otherCount

    fun toOuting(): Outing = Outing(
        id = "shared_$id",
        userId = ownerId,
        title = title,
        anecdote = anecdote,
        location = location,
        outingDateMillis = outingDateMillis,
        year = year,
        month = month,
        dayOfWeek = dayOfWeek,
        mood = mood,
        rating = rating,
        favoriteDrinkName = favoriteDrinkName,
        beerCount = beerCount,
        wineCount = wineCount,
        cocktailCount = cocktailCount,
        spiritCount = spiritCount,
        mocktailCount = mocktailCount,
        otherCount = otherCount,
        totalDrinks = maxOf(totalDrinks, computedTotalDrinks()),
        friends = (friends + memberNames.values).map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase(Locale.getDefault()) }
            .take(20),
        coverPhotoBase64 = coverPhotoBase64,
        photoCount = photoCount,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    fun toDraft(): OutingDraft = OutingDraft(
        existingId = id,
        isShared = true,
        title = title,
        anecdote = anecdote,
        location = location,
        outingDateMillis = outingDateMillis.takeIf { it > 0L } ?: System.currentTimeMillis(),
        mood = moodEnum,
        rating = rating.coerceIn(1, 5),
        favoriteDrinkName = favoriteDrinkName,
        beerCount = beerCount,
        wineCount = wineCount,
        cocktailCount = cocktailCount,
        spiritCount = spiritCount,
        mocktailCount = mocktailCount,
        otherCount = otherCount,
        friends = friends,
        photosBase64 = emptyList()
    )
}

@Keep
@IgnoreExtraProperties
data class SharedEntry(
    @DocumentId val id: String = "",
    val sharedId: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val text: String = "",
    val drinkName: String = "",
    val drinksCount: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SharedPhoto(
    @DocumentId val id: String = "",
    val sharedId: String = "",
    val uploaderUid: String = "",
    val uploaderName: String = "",
    val imageBase64: String = "",
    val caption: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class UnifiedOuting(
    val outing: Outing,
    val isShared: Boolean = false,
    val shared: SharedOuting? = null
) {
    val key: String
        get() = if (isShared && shared != null) "shared_${shared.id}" else "personal_${outing.id}"
}

private const val INVITE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
private val inviteRandom = SecureRandom()

fun generateInviteCode(length: Int = 8): String = buildString(length) {
    repeat(length) {
        append(INVITE_ALPHABET[inviteRandom.nextInt(INVITE_ALPHABET.length)])
    }
}

fun normalizeInviteCode(raw: String): String =
    raw.uppercase(Locale.ROOT).filter { it in 'A'..'Z' || it in '0'..'9' }.take(16)

fun buildSharedOutingInviteText(title: String, inviteCode: String): String =
    "¡Únete a nuestra salida compartida \"$title\" en Brindis! 🥂\n\n" +
        "Abre Brindis → toca \"Unirse\" en Salidas e ingresa el código:\n" +
        "$inviteCode\n\n" +
        "Ahí podemos subir fotos, anécdotas y bebidas juntos en tiempo real."
