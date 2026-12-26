package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Calendar
import java.util.Locale

enum class OutingMood(val label: String, val emoji: String) {
    CHILL("Chill", "🌙"),
    EPICA("Épica", "🔥"),
    RISAS("Risas", "😂"),
    CELEBRACION("Celebración", "🎉"),
    IMPROVISADA("Improvisada", "⚡"),
    TRANQUI("Tranqui", "✨");

    companion object {
        fun fromRaw(raw: String): OutingMood =
            entries.firstOrNull { it.name == raw } ?: CHILL
    }
}

enum class DrinkCategory(val label: String, val pluralLabel: String) {
    BEER("Cerveza", "Cervezas"),
    WINE("Vino", "Vinos"),
    COCKTAIL("Cóctel", "Cócteles"),
    SPIRIT("Destilado", "Destilados"),
    MOCKTAIL("Sin alcohol", "Sin alcohol"),
    OTHER("Otro", "Otros")
}

@Keep
@IgnoreExtraProperties
data class Outing(
    @DocumentId val id: String = "",
    val userId: String = "",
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
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val moodEnum: OutingMood
        get() = OutingMood.fromRaw(mood)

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
}

@Keep
@IgnoreExtraProperties
data class OutingPhoto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val outingId: String = "",
    val imageBase64: String = "",
    val sortOrder: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class OutingDraft(
    val existingId: String? = null,
    val isShared: Boolean = false,
    val title: String = "",
    val anecdote: String = "",
    val location: String = "",
    val outingDateMillis: Long = System.currentTimeMillis(),
    val mood: OutingMood = OutingMood.CHILL,
    val rating: Int = 5,
    val favoriteDrinkName: String = "",
    val beerCount: Int = 0,
    val wineCount: Int = 0,
    val cocktailCount: Int = 0,
    val spiritCount: Int = 0,
    val mocktailCount: Int = 0,
    val otherCount: Int = 0,
    val friends: List<String> = emptyList(),
    val photosBase64: List<String> = emptyList()
) {
    val totalDrinks: Int
        get() = (beerCount + wineCount + cocktailCount + spiritCount + mocktailCount + otherCount)
            .coerceIn(0, 300)

    fun dateParts(): Triple<Int, Int, Int> {
        val cal = Calendar.getInstance().apply { timeInMillis = outingDateMillis }
        val year = cal.get(Calendar.YEAR).coerceIn(2000, 2100)
        val month = (cal.get(Calendar.MONTH) + 1).coerceIn(1, 12)
        val isoDay = when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 1
            Calendar.TUESDAY -> 2
            Calendar.WEDNESDAY -> 3
            Calendar.THURSDAY -> 4
            Calendar.FRIDAY -> 5
            Calendar.SATURDAY -> 6
            Calendar.SUNDAY -> 7
            else -> 5
        }
        return Triple(year, month, isoDay)
    }

    fun countFor(category: DrinkCategory): Int = when (category) {
        DrinkCategory.BEER -> beerCount
        DrinkCategory.WINE -> wineCount
        DrinkCategory.COCKTAIL -> cocktailCount
        DrinkCategory.SPIRIT -> spiritCount
        DrinkCategory.MOCKTAIL -> mocktailCount
        DrinkCategory.OTHER -> otherCount
    }

    fun withCount(category: DrinkCategory, newCount: Int): OutingDraft {
        val clamped = newCount.coerceIn(0, 50)
        return when (category) {
            DrinkCategory.BEER -> copy(beerCount = clamped)
            DrinkCategory.WINE -> copy(wineCount = clamped)
            DrinkCategory.COCKTAIL -> copy(cocktailCount = clamped)
            DrinkCategory.SPIRIT -> copy(spiritCount = clamped)
            DrinkCategory.MOCKTAIL -> copy(mocktailCount = clamped)
            DrinkCategory.OTHER -> copy(otherCount = clamped)
        }
    }
}

data class NamedCount(val name: String, val count: Int)
data class CategoryCount(val category: DrinkCategory, val count: Int)

data class WrappedStats(
    val label: String,
    val totalOutings: Int,
    val totalDrinks: Int,
    val totalPhotos: Int,
    val totalAnecdotes: Int,
    val averageRating: Float,
    val topDrinkCategory: CategoryCount?,
    val drinkBreakdown: List<CategoryCount>,
    val topDrinkName: String?,
    val topFriends: List<NamedCount>,
    val uniqueFriendsCount: Int,
    val topLocation: NamedCount?,
    val topMood: Pair<OutingMood, Int>?,
    val topDayOfWeek: NamedCount?,
    val monthlyCounts: List<Int>,
    val busiestMonthName: String?,
    val bestOuting: Outing?,
    val longestOutingStreakFriends: Int
)

private val MONTH_NAMES_ES = listOf(
    "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
    "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
)

private val DAY_NAMES_ES = mapOf(
    1 to "Lunes",
    2 to "Martes",
    3 to "Miércoles",
    4 to "Jueves",
    5 to "Viernes",
    6 to "Sábado",
    7 to "Domingo"
)

fun shortMonthLabel(monthIndexZeroBased: Int): String =
    listOf("E", "F", "M", "A", "M", "J", "J", "A", "S", "O", "N", "D")
        .getOrElse(monthIndexZeroBased) { "" }

fun monthNameSpanish(monthOneBased: Int): String =
    MONTH_NAMES_ES.getOrElse(monthOneBased - 1) { "" }

fun computeWrappedStats(outings: List<Outing>, label: String): WrappedStats {
    if (outings.isEmpty()) {
        return WrappedStats(
            label = label,
            totalOutings = 0,
            totalDrinks = 0,
            totalPhotos = 0,
            totalAnecdotes = 0,
            averageRating = 0f,
            topDrinkCategory = null,
            drinkBreakdown = emptyList(),
            topDrinkName = null,
            topFriends = emptyList(),
            uniqueFriendsCount = 0,
            topLocation = null,
            topMood = null,
            topDayOfWeek = null,
            monthlyCounts = List(12) { 0 },
            busiestMonthName = null,
            bestOuting = null,
            longestOutingStreakFriends = 0
        )
    }

    val categoryTotals = DrinkCategory.entries.map { cat ->
        CategoryCount(cat, outings.sumOf { it.countFor(cat) })
    }.filter { it.count > 0 }.sortedByDescending { it.count }

    val totalDrinks = outings.sumOf { maxOf(it.totalDrinks, it.computedTotalDrinks()) }
    val totalPhotos = outings.sumOf { it.photoCount }
    val totalAnecdotes = outings.count { it.anecdote.isNotBlank() }
    val avgRating = outings.map { it.rating }.average().toFloat()

    val drinkNameCounts = outings
        .map { it.favoriteDrinkName.trim() }
        .filter { it.isNotEmpty() }
        .groupingBy { it.lowercase(Locale.getDefault()) }
        .eachCount()
    val topDrinkNameKey = drinkNameCounts.maxByOrNull { it.value }?.key
    val topDrinkName = topDrinkNameKey?.let { key ->
        outings.firstOrNull { it.favoriteDrinkName.trim().lowercase(Locale.getDefault()) == key }
            ?.favoriteDrinkName?.trim()
    }

    val friendCounts = mutableMapOf<String, Int>()
    val displayNames = mutableMapOf<String, String>()
    outings.forEach { outing ->
        outing.friends
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase(Locale.getDefault()) }
            .forEach { friend ->
                val norm = friend.lowercase(Locale.getDefault())
                friendCounts[norm] = (friendCounts[norm] ?: 0) + 1
                displayNames.putIfAbsent(norm, friend)
            }
    }
    val topFriends = friendCounts.entries
        .sortedByDescending { it.value }
        .take(5)
        .map { NamedCount(displayNames[it.key] ?: it.key, it.value) }

    val locationCounts = mutableMapOf<String, Int>()
    val locationDisplay = mutableMapOf<String, String>()
    outings.forEach { outing ->
        val loc = outing.location.trim()
        if (loc.isNotEmpty()) {
            val norm = loc.lowercase(Locale.getDefault())
            locationCounts[norm] = (locationCounts[norm] ?: 0) + 1
            locationDisplay.putIfAbsent(norm, loc)
        }
    }
    val topLocation = locationCounts.maxByOrNull { it.value }?.let {
        NamedCount(locationDisplay[it.key] ?: it.key, it.value)
    }

    val topMood = outings
        .groupingBy { it.moodEnum }
        .eachCount()
        .maxByOrNull { it.value }
        ?.let { it.key to it.value }

    val topDayOfWeek = outings
        .groupingBy { it.dayOfWeek }
        .eachCount()
        .maxByOrNull { it.value }
        ?.let { NamedCount(DAY_NAMES_ES[it.key] ?: "Viernes", it.value) }

    val monthly = MutableList(12) { 0 }
    outings.forEach { outing ->
        val idx = (outing.month - 1).coerceIn(0, 11)
        monthly[idx] = monthly[idx] + 1
    }
    val maxMonthIdx = monthly.indices.maxByOrNull { monthly[it] }
    val busiestMonthName = maxMonthIdx?.takeIf { monthly[it] > 0 }?.let { MONTH_NAMES_ES[it] }

    val bestOuting = outings
        .sortedWith(
            compareByDescending<Outing> { it.rating }
                .thenByDescending { it.anecdote.length }
                .thenByDescending { if (!it.coverPhotoBase64.isNullOrBlank()) 1 else 0 }
                .thenByDescending { it.outingDateMillis }
        )
        .firstOrNull()

    return WrappedStats(
        label = label,
        totalOutings = outings.size,
        totalDrinks = totalDrinks,
        totalPhotos = totalPhotos,
        totalAnecdotes = totalAnecdotes,
        averageRating = avgRating,
        topDrinkCategory = categoryTotals.firstOrNull(),
        drinkBreakdown = categoryTotals,
        topDrinkName = topDrinkName,
        topFriends = topFriends,
        uniqueFriendsCount = friendCounts.size,
        topLocation = topLocation,
        topMood = topMood,
        topDayOfWeek = topDayOfWeek,
        monthlyCounts = monthly,
        busiestMonthName = busiestMonthName,
        bestOuting = bestOuting,
        longestOutingStreakFriends = outings.maxOfOrNull { it.friends.size } ?: 0
    )
}

fun buildShareText(stats: WrappedStats): String {
    val sb = StringBuilder()
    sb.appendLine("✨ Mi Brindis Wrapped ${stats.label} ✨")
    sb.appendLine("• ${stats.totalOutings} salidas registradas")
    sb.appendLine("• ${stats.totalDrinks} bebidas brindadas")
    stats.topDrinkCategory?.let {
        sb.appendLine("• Bebida estrella: ${it.category.pluralLabel} (${it.count})")
    }
    stats.topFriends.firstOrNull()?.let {
        sb.appendLine("• Cómplice #1: ${it.name} (${it.count} salidas juntos)")
    }
    stats.topLocation?.let {
        sb.appendLine("• Spot favorito: ${it.name}")
    }
    stats.bestOuting?.let {
        sb.appendLine("• Mejor recuerdo: \"${it.title}\"")
    }
    sb.append("\nHecho con Brindis 🥂")
    return sb.toString()
}
