package com.example.prefs

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.brindisDataStore by preferencesDataStore(name = "brindis_customization")

enum class AppThemeId(
    val displayName: String,
    val subtitle: String,
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    val surfaceContainerHighest: Color,
    val outline: Color,
    val outlineVariant: Color,
    val primary: Color,
    val primaryContainer: Color,
    val secondary: Color,
    val secondaryContainer: Color,
    val tertiary: Color,
    val tertiaryContainer: Color,
    val onBackground: Color,
    val onSurfaceVariant: Color,
    val onAccent: Color,
    val bgHex: Int,
    val primaryHex: Int,
    val secondaryHex: Int,
    val textHex: Int
) {
    MIDNIGHT(
        displayName = "Medianoche",
        subtitle = "Ciruela y coral",
        isDark = true,
        background = Color(0xFF120C1E),
        surface = Color(0xFF1B132B),
        surfaceContainer = Color(0xFF231937),
        surfaceContainerHigh = Color(0xFF2D2145),
        surfaceContainerHighest = Color(0xFF362853),
        outline = Color(0xFF3E2F5C),
        outlineVariant = Color(0xFF2F2347),
        primary = Color(0xFFFF5C6C),
        primaryContainer = Color(0xFF4A1826),
        secondary = Color(0xFFC7F464),
        secondaryContainer = Color(0xFF1E3224),
        tertiary = Color(0xFFFFD166),
        tertiaryContainer = Color(0xFF3E2E14),
        onBackground = Color(0xFFFFF6F0),
        onSurfaceVariant = Color(0xFFBBAED2),
        onAccent = Color(0xFF120C1E),
        bgHex = 0xFF1B132B.toInt(),
        primaryHex = 0xFFFF5C6C.toInt(),
        secondaryHex = 0xFFC7F464.toInt(),
        textHex = 0xFFFFF6F0.toInt()
    ),
    ACID_LIME(
        displayName = "Verde Ácido",
        subtitle = "Obsidiana y lima",
        isDark = true,
        background = Color(0xFF081412),
        surface = Color(0xFF0F201D),
        surfaceContainer = Color(0xFF142A26),
        surfaceContainerHigh = Color(0xFF1C3833),
        surfaceContainerHighest = Color(0xFF244640),
        outline = Color(0xFF2D554E),
        outlineVariant = Color(0xFF1F3E38),
        primary = Color(0xFFC7F464),
        primaryContainer = Color(0xFF223614),
        secondary = Color(0xFF48E5C2),
        secondaryContainer = Color(0xFF11352F),
        tertiary = Color(0xFFFFE066),
        tertiaryContainer = Color(0xFF3C3312),
        onBackground = Color(0xFFF3FFF8),
        onSurfaceVariant = Color(0xFF9AC2B8),
        onAccent = Color(0xFF081412),
        bgHex = 0xFF0F201D.toInt(),
        primaryHex = 0xFFC7F464.toInt(),
        secondaryHex = 0xFF48E5C2.toInt(),
        textHex = 0xFFF3FFF8.toInt()
    ),
    SUNSET(
        displayName = "Atardecer",
        subtitle = "Vino y mandarina",
        isDark = true,
        background = Color(0xFF1C0D16),
        surface = Color(0xFF26121E),
        surfaceContainer = Color(0xFF311727),
        surfaceContainerHigh = Color(0xFF3F1E32),
        surfaceContainerHighest = Color(0xFF4C253D),
        outline = Color(0xFF5D2F4B),
        outlineVariant = Color(0xFF442136),
        primary = Color(0xFFFF8A3D),
        primaryContainer = Color(0xFF4B2413),
        secondary = Color(0xFFFF477E),
        secondaryContainer = Color(0xFF491428),
        tertiary = Color(0xFFFFD166),
        tertiaryContainer = Color(0xFF423015),
        onBackground = Color(0xFFFFF4EE),
        onSurfaceVariant = Color(0xFFD5A9BC),
        onAccent = Color(0xFF1C0D16),
        bgHex = 0xFF26121E.toInt(),
        primaryHex = 0xFFFF8A3D.toInt(),
        secondaryHex = 0xFFFF477E.toInt(),
        textHex = 0xFFFFF4EE.toInt()
    ),
    NEON_OCEAN(
        displayName = "Océano Neón",
        subtitle = "Zafiro y menta",
        isDark = true,
        background = Color(0xFF091322),
        surface = Color(0xFF101E33),
        surfaceContainer = Color(0xFF152741),
        surfaceContainerHigh = Color(0xFF1D3354),
        surfaceContainerHighest = Color(0xFF254067),
        outline = Color(0xFF31507D),
        outlineVariant = Color(0xFF20385A),
        primary = Color(0xFF4CC9F0),
        primaryContainer = Color(0xFF113549),
        secondary = Color(0xFF72EFDD),
        secondaryContainer = Color(0xFF12393B),
        tertiary = Color(0xFFFF5D8F),
        tertiaryContainer = Color(0xFF4A182D),
        onBackground = Color(0xFFF0F9FF),
        onSurfaceVariant = Color(0xFF9EB9D8),
        onAccent = Color(0xFF091322),
        bgHex = 0xFF101E33.toInt(),
        primaryHex = 0xFF4CC9F0.toInt(),
        secondaryHex = 0xFF72EFDD.toInt(),
        textHex = 0xFFF0F9FF.toInt()
    ),
    VINTAGE_GOLD(
        displayName = "Oro Vintage",
        subtitle = "Espresso y ámbar",
        isDark = true,
        background = Color(0xFF17110B),
        surface = Color(0xFF211910),
        surfaceContainer = Color(0xFF2B2116),
        surfaceContainerHigh = Color(0xFF372A1C),
        surfaceContainerHighest = Color(0xFF433423),
        outline = Color(0xFF56422C),
        outlineVariant = Color(0xFF3D2F20),
        primary = Color(0xFFF4C95D),
        primaryContainer = Color(0xFF423314),
        secondary = Color(0xFFE07A5F),
        secondaryContainer = Color(0xFF46221A),
        tertiary = Color(0xFFA8DADC),
        tertiaryContainer = Color(0xFF1F383B),
        onBackground = Color(0xFFF7EFE6),
        onSurfaceVariant = Color(0xFFCBBBA4),
        onAccent = Color(0xFF17110B),
        bgHex = 0xFF211910.toInt(),
        primaryHex = 0xFFF4C95D.toInt(),
        secondaryHex = 0xFFE07A5F.toInt(),
        textHex = 0xFFF7EFE6.toInt()
    ),
    POP_CREAM(
        displayName = "Crema Pop",
        subtitle = "Claro editorial",
        isDark = false,
        background = Color(0xFFFFF8F0),
        surface = Color(0xFFFFF1E4),
        surfaceContainer = Color(0xFFFFFFFF),
        surfaceContainerHigh = Color(0xFFF9EADC),
        surfaceContainerHighest = Color(0xFFF1DCCB),
        outline = Color(0xFFDCC0AB),
        outlineVariant = Color(0xFFEBD5C4),
        primary = Color(0xFFE63956),
        primaryContainer = Color(0xFFFFDCE2),
        secondary = Color(0xFF1D785A),
        secondaryContainer = Color(0xFFD5F3E6),
        tertiary = Color(0xFFD98200),
        tertiaryContainer = Color(0xFFFFEBC7),
        onBackground = Color(0xFF1B112B),
        onSurfaceVariant = Color(0xFF6B5872),
        onAccent = Color(0xFFFFFFFF),
        bgHex = 0xFFFFFFFF.toInt(),
        primaryHex = 0xFFE63956.toInt(),
        secondaryHex = 0xFF1D785A.toInt(),
        textHex = 0xFF1B112B.toInt()
    );

    companion object {
        fun fromRaw(raw: String?): AppThemeId =
            entries.firstOrNull { it.name == raw } ?: MIDNIGHT
    }
}

enum class AppFontStyle(val displayName: String, val subtitle: String) {
    SYNE("Festivo", "Syne"),
    JAKARTA("Minimal", "Plus Jakarta"),
    MONO("Retro", "Space Mono");

    companion object {
        fun fromRaw(raw: String?): AppFontStyle =
            entries.firstOrNull { it.name == raw } ?: SYNE
    }
}

enum class CardStyle(val displayName: String) {
    EDITORIAL("Editorial"),
    COMPACT("Compacta"),
    POLAROID("Polaroid");

    companion object {
        fun fromRaw(raw: String?): CardStyle =
            entries.firstOrNull { it.name == raw } ?: EDITORIAL
    }
}

enum class CornerStyle(val displayName: String, val scale: Float) {
    ROUNDED("Suaves", 1.2f),
    MEDIUM("Clásicas", 0.9f),
    SHARP("Rectas", 0.35f);

    companion object {
        fun fromRaw(raw: String?): CornerStyle =
            entries.firstOrNull { it.name == raw } ?: ROUNDED
    }
}

enum class AppIconStyle(
    val displayName: String,
    val aliasClassName: String,
    val previewBg: Color,
    val previewPrimary: Color,
    val previewSecondary: Color
) {
    CLASSIC(
        displayName = "Clásico",
        aliasClassName = "com.example.MainActivityAliasDefault",
        previewBg = Color(0xFF160F1F),
        previewPrimary = Color(0xFFFF5C6C),
        previewSecondary = Color(0xFFFFD166)
    ),
    LIME(
        displayName = "Neón Lima",
        aliasClassName = "com.example.MainActivityAliasLime",
        previewBg = Color(0xFF0C1A16),
        previewPrimary = Color(0xFFC7F464),
        previewSecondary = Color(0xFF48E5C2)
    ),
    CORAL(
        displayName = "Atardecer",
        aliasClassName = "com.example.MainActivityAliasCoral",
        previewBg = Color(0xFF280D1B),
        previewPrimary = Color(0xFFFF5C6C),
        previewSecondary = Color(0xFFFF9233)
    ),
    GOLD(
        displayName = "Oro Noche",
        aliasClassName = "com.example.MainActivityAliasGold",
        previewBg = Color(0xFF1A1408),
        previewPrimary = Color(0xFFF4C95D),
        previewSecondary = Color(0xFFFFF0C2)
    );

    companion object {
        fun fromRaw(raw: String?): AppIconStyle =
            entries.firstOrNull { it.name == raw } ?: CLASSIC
    }
}

enum class StartTabChoice(val displayName: String) {
    OUTINGS("Salidas"),
    WRAPPED("Wrapped");

    companion object {
        fun fromRaw(raw: String?): StartTabChoice =
            entries.firstOrNull { it.name == raw } ?: OUTINGS
    }
}

data class AppPreferences(
    val themeId: AppThemeId = AppThemeId.MIDNIGHT,
    val fontStyle: AppFontStyle = AppFontStyle.SYNE,
    val cardStyle: CardStyle = CardStyle.EDITORIAL,
    val cornerStyle: CornerStyle = CornerStyle.ROUNDED,
    val iconStyle: AppIconStyle = AppIconStyle.CLASSIC,
    val startTab: StartTabChoice = StartTabChoice.OUTINGS,
    val customWrappedTitle: String = "",
    val annualGoal: Int = 24,
    val showKpiWidget: Boolean = true,
    val showWrappedBannerWidget: Boolean = true,
    val showGoalWidget: Boolean = true,
    val showTopDrinkWidget: Boolean = true,
    val showSquadWidget: Boolean = false,
    val showMoodEmojis: Boolean = true,
    val showLocationOnCards: Boolean = true,
    val hideExactDrinkCounts: Boolean = false
)

class AppPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_ID = stringPreferencesKey("theme_id")
        val FONT_STYLE = stringPreferencesKey("font_style")
        val CARD_STYLE = stringPreferencesKey("card_style")
        val CORNER_STYLE = stringPreferencesKey("corner_style")
        val ICON_STYLE = stringPreferencesKey("icon_style")
        val START_TAB = stringPreferencesKey("start_tab")
        val CUSTOM_WRAPPED_TITLE = stringPreferencesKey("custom_wrapped_title")
        val ANNUAL_GOAL = intPreferencesKey("annual_goal")
        val SHOW_KPI = booleanPreferencesKey("show_kpi_widget")
        val SHOW_WRAPPED_BANNER = booleanPreferencesKey("show_wrapped_banner_widget")
        val SHOW_GOAL = booleanPreferencesKey("show_goal_widget")
        val SHOW_TOP_DRINK = booleanPreferencesKey("show_top_drink_widget")
        val SHOW_SQUAD = booleanPreferencesKey("show_squad_widget")
        val SHOW_MOOD_EMOJIS = booleanPreferencesKey("show_mood_emojis")
        val SHOW_LOCATION = booleanPreferencesKey("show_location_cards")
        val HIDE_DRINK_COUNTS = booleanPreferencesKey("hide_drink_counts")
    }

    val preferencesFlow: Flow<AppPreferences> = context.brindisDataStore.data.map { prefs ->
        AppPreferences(
            themeId = AppThemeId.fromRaw(prefs[Keys.THEME_ID]),
            fontStyle = AppFontStyle.fromRaw(prefs[Keys.FONT_STYLE]),
            cardStyle = CardStyle.fromRaw(prefs[Keys.CARD_STYLE]),
            cornerStyle = CornerStyle.fromRaw(prefs[Keys.CORNER_STYLE]),
            iconStyle = AppIconStyle.fromRaw(prefs[Keys.ICON_STYLE]),
            startTab = StartTabChoice.fromRaw(prefs[Keys.START_TAB]),
            customWrappedTitle = prefs[Keys.CUSTOM_WRAPPED_TITLE] ?: "",
            annualGoal = (prefs[Keys.ANNUAL_GOAL] ?: 24).coerceIn(1, 200),
            showKpiWidget = prefs[Keys.SHOW_KPI] ?: true,
            showWrappedBannerWidget = prefs[Keys.SHOW_WRAPPED_BANNER] ?: true,
            showGoalWidget = prefs[Keys.SHOW_GOAL] ?: true,
            showTopDrinkWidget = prefs[Keys.SHOW_TOP_DRINK] ?: true,
            showSquadWidget = prefs[Keys.SHOW_SQUAD] ?: false,
            showMoodEmojis = prefs[Keys.SHOW_MOOD_EMOJIS] ?: true,
            showLocationOnCards = prefs[Keys.SHOW_LOCATION] ?: true,
            hideExactDrinkCounts = prefs[Keys.HIDE_DRINK_COUNTS] ?: false
        )
    }

    suspend fun update(transform: (AppPreferences) -> AppPreferences) {
        var updated = AppPreferences()
        context.brindisDataStore.edit { prefs ->
            val current = AppPreferences(
                themeId = AppThemeId.fromRaw(prefs[Keys.THEME_ID]),
                fontStyle = AppFontStyle.fromRaw(prefs[Keys.FONT_STYLE]),
                cardStyle = CardStyle.fromRaw(prefs[Keys.CARD_STYLE]),
                cornerStyle = CornerStyle.fromRaw(prefs[Keys.CORNER_STYLE]),
                iconStyle = AppIconStyle.fromRaw(prefs[Keys.ICON_STYLE]),
                startTab = StartTabChoice.fromRaw(prefs[Keys.START_TAB]),
                customWrappedTitle = prefs[Keys.CUSTOM_WRAPPED_TITLE] ?: "",
                annualGoal = (prefs[Keys.ANNUAL_GOAL] ?: 24).coerceIn(1, 200),
                showKpiWidget = prefs[Keys.SHOW_KPI] ?: true,
                showWrappedBannerWidget = prefs[Keys.SHOW_WRAPPED_BANNER] ?: true,
                showGoalWidget = prefs[Keys.SHOW_GOAL] ?: true,
                showTopDrinkWidget = prefs[Keys.SHOW_TOP_DRINK] ?: true,
                showSquadWidget = prefs[Keys.SHOW_SQUAD] ?: false,
                showMoodEmojis = prefs[Keys.SHOW_MOOD_EMOJIS] ?: true,
                showLocationOnCards = prefs[Keys.SHOW_LOCATION] ?: true,
                hideExactDrinkCounts = prefs[Keys.HIDE_DRINK_COUNTS] ?: false
            )
            updated = transform(current)
            prefs[Keys.THEME_ID] = updated.themeId.name
            prefs[Keys.FONT_STYLE] = updated.fontStyle.name
            prefs[Keys.CARD_STYLE] = updated.cardStyle.name
            prefs[Keys.CORNER_STYLE] = updated.cornerStyle.name
            prefs[Keys.ICON_STYLE] = updated.iconStyle.name
            prefs[Keys.START_TAB] = updated.startTab.name
            prefs[Keys.CUSTOM_WRAPPED_TITLE] = updated.customWrappedTitle.take(40)
            prefs[Keys.ANNUAL_GOAL] = updated.annualGoal.coerceIn(1, 200)
            prefs[Keys.SHOW_KPI] = updated.showKpiWidget
            prefs[Keys.SHOW_WRAPPED_BANNER] = updated.showWrappedBannerWidget
            prefs[Keys.SHOW_GOAL] = updated.showGoalWidget
            prefs[Keys.SHOW_TOP_DRINK] = updated.showTopDrinkWidget
            prefs[Keys.SHOW_SQUAD] = updated.showSquadWidget
            prefs[Keys.SHOW_MOOD_EMOJIS] = updated.showMoodEmojis
            prefs[Keys.SHOW_LOCATION] = updated.showLocationOnCards
            prefs[Keys.HIDE_DRINK_COUNTS] = updated.hideExactDrinkCounts
        }
        WidgetPrefsBridge.saveThemeForWidget(context, updated)
    }

    suspend fun resetAll() {
        context.brindisDataStore.edit { it.clear() }
        WidgetPrefsBridge.saveThemeForWidget(context, AppPreferences())
    }
}

object WidgetPrefsBridge {
    private const val PREFS_NAME = "brindis_widget_prefs"
    private const val KEY_BG = "bg_hex"
    private const val KEY_PRIMARY = "primary_hex"
    private const val KEY_SECONDARY = "secondary_hex"
    private const val KEY_TEXT = "text_hex"
    private const val KEY_TITLE = "widget_title"
    private const val KEY_OUTINGS = "outings_count"
    private const val KEY_DRINKS = "drinks_count"
    private const val KEY_TOP_DRINK = "top_drink"
    private const val KEY_HIDE_DRINKS = "hide_drinks"
    private const val KEY_GOAL = "annual_goal"

    fun saveThemeForWidget(context: Context, prefs: AppPreferences) {
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        sp.edit()
            .putInt(KEY_BG, prefs.themeId.bgHex)
            .putInt(KEY_PRIMARY, prefs.themeId.primaryHex)
            .putInt(KEY_SECONDARY, prefs.themeId.secondaryHex)
            .putInt(KEY_TEXT, prefs.themeId.textHex)
            .putString(KEY_TITLE, prefs.customWrappedTitle.ifBlank { "Brindis Wrapped" })
            .putBoolean(KEY_HIDE_DRINKS, prefs.hideExactDrinkCounts)
            .putInt(KEY_GOAL, prefs.annualGoal)
            .apply()
    }

    fun saveStatsForWidget(
        context: Context,
        outings: Int,
        drinks: Int,
        topDrink: String
    ) {
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        sp.edit()
            .putInt(KEY_OUTINGS, outings)
            .putInt(KEY_DRINKS, drinks)
            .putString(KEY_TOP_DRINK, topDrink)
            .apply()
    }

    data class WidgetSnapshot(
        val bgColor: Int,
        val primaryColor: Int,
        val secondaryColor: Int,
        val textColor: Int,
        val title: String,
        val outings: Int,
        val drinks: Int,
        val topDrink: String,
        val hideDrinks: Boolean,
        val goal: Int
    )

    fun read(context: Context): WidgetSnapshot {
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val def = AppThemeId.MIDNIGHT
        return WidgetSnapshot(
            bgColor = sp.getInt(KEY_BG, def.bgHex),
            primaryColor = sp.getInt(KEY_PRIMARY, def.primaryHex),
            secondaryColor = sp.getInt(KEY_SECONDARY, def.secondaryHex),
            textColor = sp.getInt(KEY_TEXT, def.textHex),
            title = sp.getString(KEY_TITLE, "Brindis Wrapped") ?: "Brindis Wrapped",
            outings = sp.getInt(KEY_OUTINGS, 0),
            drinks = sp.getInt(KEY_DRINKS, 0),
            topDrink = sp.getString(KEY_TOP_DRINK, "Sin registros") ?: "Sin registros",
            hideDrinks = sp.getBoolean(KEY_HIDE_DRINKS, false),
            goal = sp.getInt(KEY_GOAL, 24)
        )
    }
}
