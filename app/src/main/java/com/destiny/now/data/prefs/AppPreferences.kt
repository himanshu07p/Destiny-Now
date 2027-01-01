package com.destiny.now.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.serialization.Serializable

private val Context.dataStore by preferencesDataStore(name = "destiny_prefs")

@Serializable
enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

@Serializable
enum class AccentPalette(val label: String) {
    INDIGO("Indigo"),
    SAGE("Sage"),
    AMBER("Amber"),
    LAVENDER("Lavender"),
    OCEAN("Ocean")
}

@Serializable
enum class CardDensity(val label: String) {
    COZY("Cozy"),
    COMPACT("Compact")
}

@Serializable
enum class MotionMode(val label: String) {
    EXPRESSIVE("Expressive"),
    CALM("Calm")
}

@Serializable
enum class SortBias(val label: String) {
    BALANCED("Balanced"),
    PRIORITY_FIRST("Priority"),
    DEADLINE_FIRST("Deadline")
}

@Serializable
enum class AppFont(val label: String) {
    SYSTEM("Default"),
    ROBOTO_FLEX("Roboto Flex"),
    SANS("Roboto"),
    ROBOTO_THIN("Roboto Thin"),
    LIGHT("Roboto Light"),
    MEDIUM("Roboto Medium"),
    ROBOTO_BLACK("Roboto Black"),
    CONDENSED("Condensed"),
    SERIF("Editorial"),
    CASUAL("Casual"),
    MONO("Mono"),
    CURSIVE("Script")
}

@Serializable
enum class WidgetSize(val label: String, val titleSp: Float, val bodySp: Float) {
    COMPACT("Small", 13f, 11f),
    NORMAL("Normal", 16f, 13f),
    LARGE("Large", 19f, 15f)
}

@Serializable
enum class WidgetMode(val label: String) {
    TASKS("Tasks"),
    QUOTE("Quote"),
    CAROUSEL("Carousel")
}

@Serializable
enum class WidgetBgScale(val label: String) {
    CROP("Crop"),
    FIT("Fit")
}

@Serializable
enum class AppIconStyle(val label: String) {
    STATIC_SOLID("Mono Solid"),
    STATIC_GRADIENT("Obsidian"),
    EXPRESSIVE("Expressive")
}

@Serializable
data class SettingsState(
    val aiModel: String = AppPreferences.DEFAULT_AI_MODEL,
    val aiNickname: String = AppPreferences.DEFAULT_AI_NICKNAME,
    val autoSnoozeMinutes: Int = AppPreferences.DEFAULT_AUTO_SNOOZE_MIN,
    val defaultPreDeadlineMinutes: Int = 0,
    val startTimeRemindersEnabled: Boolean = true,
    val rolloverHour: Int = 0,
    val rolloverMinute: Int = 5,
    val lastRolloverDate: String = "",
    // Appearance
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val amoledBlack: Boolean = false,
    val dynamicColor: Boolean = true,
    val accentPalette: AccentPalette = AccentPalette.INDIGO,
    val useCustomColor: Boolean = false,
    val customSeedHex: String = "#4E5B92",
    val cardDensity: CardDensity = CardDensity.COZY,
    val motionMode: MotionMode = MotionMode.EXPRESSIVE,
    val appFont: AppFont = AppFont.SYSTEM,
    // Focus & UX
    val userName: String = "",
    val adhdMode: Boolean = true,
    val defaultFocusMinutes: Int = 25,
    val hapticsEnabled: Boolean = true,
    val sortBias: SortBias = SortBias.BALANCED,
    // Widget
    val widgetBgHex: String = "#1B1E2E",
    val widgetOpacityPercent: Int = 92,
    val widgetTextHex: String = "AUTO",
    val widgetSize: WidgetSize = WidgetSize.NORMAL,
    val widgetFont: AppFont = AppFont.SYSTEM,
    val widgetMode: WidgetMode = WidgetMode.TASKS,
    val widgetShowHeader: Boolean = true,
    val widgetShowControls: Boolean = true,
    val widgetShowVoiceButton: Boolean = true,
    val widgetQuote: String = "One tiny step beats zero.",
    val widgetCarouselIndex: Int = 0,
    val widgetBgImageEnabled: Boolean = false,
    val widgetBgImagePath: String = "",
    val widgetBgImageDimPercent: Int = 35,
    val widgetBgImageScale: WidgetBgScale = WidgetBgScale.CROP,
    val widgetChipMode: Boolean = false,
    val widgetChipBgHex: String = "AUTO",
    val widgetChipOpacityPercent: Int = 82,
    val appIconStyle: AppIconStyle = AppIconStyle.STATIC_SOLID
)

class AppPreferences(private val context: Context) {
    companion object {
        const val DEFAULT_AI_MODEL = "gemini-3.8-flash"
        const val DEFAULT_AI_NICKNAME = "Destiny"
        const val DEFAULT_AUTO_SNOOZE_MIN = 5
        val SUPPORTED_MODELS = listOf(
            "gemini-3.8-flash",
            "gemini-3.5-flash-lite",
            "gemini-flash-latest"
        )

        private val KEY_AI_MODEL = stringPreferencesKey("ai_model")
        private val KEY_AI_NICKNAME = stringPreferencesKey("ai_nickname")
        private val KEY_AUTO_SNOOZE_MIN = intPreferencesKey("auto_snooze_min")
        private val KEY_DEFAULT_PRE_DEADLINE_MIN = intPreferencesKey("default_pre_deadline_min")
        private val KEY_START_TIME_REMINDERS = booleanPreferencesKey("start_time_reminders")
        private val KEY_ROLLOVER_HOUR = intPreferencesKey("rollover_hour")
        private val KEY_ROLLOVER_MINUTE = intPreferencesKey("rollover_minute")
        private val KEY_LAST_ROLLOVER_DATE = stringPreferencesKey("last_rollover_date")

        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_AMOLED_BLACK = booleanPreferencesKey("amoled_black")
        private val KEY_DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        private val KEY_ACCENT_PALETTE = stringPreferencesKey("accent_palette")
        private val KEY_USE_CUSTOM_COLOR = booleanPreferencesKey("use_custom_color")
        private val KEY_CUSTOM_SEED_HEX = stringPreferencesKey("custom_seed_hex")
        private val KEY_CARD_DENSITY = stringPreferencesKey("card_density")
        private val KEY_MOTION_MODE = stringPreferencesKey("motion_mode")
        private val KEY_APP_FONT = stringPreferencesKey("app_font")

        private val KEY_USER_NAME = stringPreferencesKey("user_name")
        private val KEY_ADHD_MODE = booleanPreferencesKey("adhd_mode")
        private val KEY_DEFAULT_FOCUS_MIN = intPreferencesKey("default_focus_min")
        private val KEY_HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        private val KEY_SORT_BIAS = stringPreferencesKey("sort_bias")
        private val KEY_WIDGET_BG_HEX = stringPreferencesKey("widget_bg_hex")
        private val KEY_WIDGET_OPACITY = intPreferencesKey("widget_opacity")
        private val KEY_WIDGET_TEXT_HEX = stringPreferencesKey("widget_text_hex")
        private val KEY_WIDGET_SIZE = stringPreferencesKey("widget_size")
        private val KEY_WIDGET_FONT = stringPreferencesKey("widget_font")
        private val KEY_WIDGET_MODE = stringPreferencesKey("widget_mode")
        private val KEY_WIDGET_SHOW_HEADER = booleanPreferencesKey("widget_show_header")
        private val KEY_WIDGET_SHOW_CONTROLS = booleanPreferencesKey("widget_show_controls")
        private val KEY_WIDGET_SHOW_VOICE_BTN = booleanPreferencesKey("widget_show_voice_btn")
        private val KEY_WIDGET_QUOTE = stringPreferencesKey("widget_quote")
        private val KEY_WIDGET_CAROUSEL_IDX = intPreferencesKey("widget_carousel_idx")
        private val KEY_WIDGET_BG_IMG_ENABLED = booleanPreferencesKey("widget_bg_img_enabled")
        private val KEY_WIDGET_BG_IMG_PATH = stringPreferencesKey("widget_bg_img_path")
        private val KEY_WIDGET_BG_IMG_DIM = intPreferencesKey("widget_bg_img_dim")
        private val KEY_WIDGET_BG_IMG_SCALE = stringPreferencesKey("widget_bg_img_scale")
        private val KEY_WIDGET_CHIP_MODE = booleanPreferencesKey("widget_chip_mode")
        private val KEY_WIDGET_CHIP_BG_HEX = stringPreferencesKey("widget_chip_bg_hex")
        private val KEY_WIDGET_CHIP_OPACITY = intPreferencesKey("widget_chip_opacity")
        private val KEY_APP_ICON_STYLE = stringPreferencesKey("app_icon_style")
    }

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var loadedFromDisk = false

    val settingsState: StateFlow<SettingsState> = context.dataStore.data
        .map { prefs ->
            loadedFromDisk = true
            prefs.toSettings()
        }
        .stateIn(
            scope = appScope,
            started = SharingStarted.Eagerly,
            initialValue = SettingsState()
        )

    val settingsFlow: Flow<SettingsState> = settingsState

    suspend fun getSettings(): SettingsState =
        if (loadedFromDisk) settingsState.value else context.dataStore.data.first().toSettings()

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, fallback: T): T =
        raw?.let { name -> runCatching { enumValueOf<T>(name) }.getOrNull() } ?: fallback

    private fun Preferences.toSettings(): SettingsState = SettingsState(
        aiModel = this[KEY_AI_MODEL] ?: DEFAULT_AI_MODEL,
        aiNickname = this[KEY_AI_NICKNAME] ?: DEFAULT_AI_NICKNAME,
        autoSnoozeMinutes = (this[KEY_AUTO_SNOOZE_MIN] ?: DEFAULT_AUTO_SNOOZE_MIN).coerceIn(5, 10),
        defaultPreDeadlineMinutes = (this[KEY_DEFAULT_PRE_DEADLINE_MIN] ?: 0).coerceIn(0, 1440),
        startTimeRemindersEnabled = this[KEY_START_TIME_REMINDERS] ?: true,
        rolloverHour = (this[KEY_ROLLOVER_HOUR] ?: 0).coerceIn(0, 23),
        rolloverMinute = (this[KEY_ROLLOVER_MINUTE] ?: 5).coerceIn(0, 59),
        lastRolloverDate = this[KEY_LAST_ROLLOVER_DATE] ?: "",
        themeMode = enumOrDefault(this[KEY_THEME_MODE], ThemeMode.SYSTEM),
        amoledBlack = this[KEY_AMOLED_BLACK] ?: false,
        dynamicColor = this[KEY_DYNAMIC_COLOR] ?: true,
        accentPalette = enumOrDefault(this[KEY_ACCENT_PALETTE], AccentPalette.INDIGO),
        useCustomColor = this[KEY_USE_CUSTOM_COLOR] ?: false,
        customSeedHex = this[KEY_CUSTOM_SEED_HEX] ?: "#4E5B92",
        cardDensity = enumOrDefault(this[KEY_CARD_DENSITY], CardDensity.COZY),
        motionMode = enumOrDefault(this[KEY_MOTION_MODE], MotionMode.EXPRESSIVE),
        appFont = enumOrDefault(this[KEY_APP_FONT], AppFont.SYSTEM),
        userName = this[KEY_USER_NAME] ?: "",
        adhdMode = this[KEY_ADHD_MODE] ?: true,
        defaultFocusMinutes = (this[KEY_DEFAULT_FOCUS_MIN] ?: 25).coerceIn(5, 120),
        hapticsEnabled = this[KEY_HAPTICS_ENABLED] ?: true,
        sortBias = enumOrDefault(this[KEY_SORT_BIAS], SortBias.BALANCED),
        widgetBgHex = this[KEY_WIDGET_BG_HEX] ?: "#1B1E2E",
        widgetOpacityPercent = (this[KEY_WIDGET_OPACITY] ?: 92).coerceIn(0, 100),
        widgetTextHex = this[KEY_WIDGET_TEXT_HEX] ?: "AUTO",
        widgetSize = enumOrDefault(this[KEY_WIDGET_SIZE], WidgetSize.NORMAL),
        widgetFont = enumOrDefault(this[KEY_WIDGET_FONT], AppFont.SYSTEM),
        widgetMode = enumOrDefault(this[KEY_WIDGET_MODE], WidgetMode.TASKS),
        widgetShowHeader = this[KEY_WIDGET_SHOW_HEADER] ?: true,
        widgetShowControls = this[KEY_WIDGET_SHOW_CONTROLS] ?: true,
        widgetShowVoiceButton = this[KEY_WIDGET_SHOW_VOICE_BTN] ?: true,
        widgetQuote = this[KEY_WIDGET_QUOTE] ?: "One tiny step beats zero.",
        widgetCarouselIndex = (this[KEY_WIDGET_CAROUSEL_IDX] ?: 0).coerceIn(0, 1),
        widgetBgImageEnabled = this[KEY_WIDGET_BG_IMG_ENABLED] ?: false,
        widgetBgImagePath = this[KEY_WIDGET_BG_IMG_PATH] ?: "",
        widgetBgImageDimPercent = (this[KEY_WIDGET_BG_IMG_DIM] ?: 35).coerceIn(0, 85),
        widgetBgImageScale = enumOrDefault(this[KEY_WIDGET_BG_IMG_SCALE], WidgetBgScale.CROP),
        widgetChipMode = this[KEY_WIDGET_CHIP_MODE] ?: false,
        widgetChipBgHex = this[KEY_WIDGET_CHIP_BG_HEX] ?: "AUTO",
        widgetChipOpacityPercent = (this[KEY_WIDGET_CHIP_OPACITY] ?: 82).coerceIn(10, 100),
        appIconStyle = enumOrDefault(this[KEY_APP_ICON_STYLE], AppIconStyle.STATIC_SOLID)
    )

    suspend fun setAiModel(model: String) {
        context.dataStore.edit { it[KEY_AI_MODEL] = model.trim().ifEmpty { DEFAULT_AI_MODEL } }
    }

    suspend fun setAiNickname(nickname: String) {
        context.dataStore.edit { it[KEY_AI_NICKNAME] = nickname.trim().ifEmpty { DEFAULT_AI_NICKNAME } }
    }

    suspend fun setAutoSnoozeMinutes(minutes: Int) {
        context.dataStore.edit { it[KEY_AUTO_SNOOZE_MIN] = minutes.coerceIn(5, 10) }
    }

    suspend fun setDefaultPreDeadlineMinutes(minutes: Int) {
        context.dataStore.edit { it[KEY_DEFAULT_PRE_DEADLINE_MIN] = minutes.coerceIn(0, 1440) }
    }

    suspend fun setStartTimeRemindersEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_START_TIME_REMINDERS] = enabled }
    }

    suspend fun setRolloverTime(hour: Int, minute: Int) {
        context.dataStore.edit {
            it[KEY_ROLLOVER_HOUR] = hour.coerceIn(0, 23)
            it[KEY_ROLLOVER_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setLastRolloverDate(dateIso: String) {
        context.dataStore.edit { it[KEY_LAST_ROLLOVER_DATE] = dateIso }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[KEY_THEME_MODE] = mode.name }
    }

    suspend fun setAmoledBlack(enabled: Boolean) {
        context.dataStore.edit { it[KEY_AMOLED_BLACK] = enabled }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.dataStore.edit { it[KEY_DYNAMIC_COLOR] = enabled }
    }

    suspend fun setAccentPalette(palette: AccentPalette) {
        context.dataStore.edit {
            it[KEY_ACCENT_PALETTE] = palette.name
            it[KEY_USE_CUSTOM_COLOR] = false
            it[KEY_DYNAMIC_COLOR] = false
        }
    }

    suspend fun setCustomSeedColor(hex: String) {
        val normalized = normalizeHex(hex)
        context.dataStore.edit {
            it[KEY_CUSTOM_SEED_HEX] = normalized
            it[KEY_USE_CUSTOM_COLOR] = true
            it[KEY_DYNAMIC_COLOR] = false
        }
    }

    private fun normalizeHex(raw: String): String {
        val clean = raw.trim().removePrefix("#").uppercase().filter { it in "0123456789ABCDEF" }
        return if (clean.length == 6) "#$clean" else "#4E5B92"
    }

    suspend fun setCardDensity(density: CardDensity) {
        context.dataStore.edit { it[KEY_CARD_DENSITY] = density.name }
    }

    suspend fun setMotionMode(mode: MotionMode) {
        context.dataStore.edit { it[KEY_MOTION_MODE] = mode.name }
    }

    suspend fun setAppFont(font: AppFont) {
        context.dataStore.edit { it[KEY_APP_FONT] = font.name }
    }

    suspend fun setUserName(name: String) {
        context.dataStore.edit { it[KEY_USER_NAME] = name.trim() }
    }

    suspend fun setAdhdMode(enabled: Boolean) {
        context.dataStore.edit { it[KEY_ADHD_MODE] = enabled }
    }

    suspend fun setDefaultFocusMinutes(minutes: Int) {
        context.dataStore.edit { it[KEY_DEFAULT_FOCUS_MIN] = minutes.coerceIn(5, 120) }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_HAPTICS_ENABLED] = enabled }
    }

    suspend fun setSortBias(bias: SortBias) {
        context.dataStore.edit { it[KEY_SORT_BIAS] = bias.name }
    }

    suspend fun setWidgetBgHex(hex: String) {
        context.dataStore.edit { it[KEY_WIDGET_BG_HEX] = normalizeHex(hex) }
    }

    suspend fun setWidgetOpacityPercent(percent: Int) {
        context.dataStore.edit { it[KEY_WIDGET_OPACITY] = percent.coerceIn(0, 100) }
    }

    suspend fun setWidgetTextHex(hex: String) {
        context.dataStore.edit {
            it[KEY_WIDGET_TEXT_HEX] = if (hex.equals("AUTO", ignoreCase = true)) "AUTO" else normalizeHex(hex)
        }
    }

    suspend fun setWidgetSize(size: WidgetSize) {
        context.dataStore.edit { it[KEY_WIDGET_SIZE] = size.name }
    }

    suspend fun setWidgetFont(font: AppFont) {
        context.dataStore.edit { it[KEY_WIDGET_FONT] = font.name }
    }

    suspend fun setWidgetMode(mode: WidgetMode) {
        context.dataStore.edit { it[KEY_WIDGET_MODE] = mode.name }
    }

    suspend fun setWidgetShowHeader(show: Boolean) {
        context.dataStore.edit { it[KEY_WIDGET_SHOW_HEADER] = show }
    }

    suspend fun setWidgetShowControls(show: Boolean) {
        context.dataStore.edit { it[KEY_WIDGET_SHOW_CONTROLS] = show }
    }

    suspend fun setWidgetShowVoiceButton(show: Boolean) {
        context.dataStore.edit { it[KEY_WIDGET_SHOW_VOICE_BTN] = show }
    }

    suspend fun setAppIconStyle(style: AppIconStyle) {
        context.dataStore.edit { it[KEY_APP_ICON_STYLE] = style.name }
    }

    suspend fun setWidgetQuote(quote: String) {
        context.dataStore.edit { it[KEY_WIDGET_QUOTE] = quote.trim().ifEmpty { "One tiny step beats zero." } }
    }

    suspend fun setWidgetBgImage(path: String, enabled: Boolean) {
        context.dataStore.edit {
            it[KEY_WIDGET_BG_IMG_PATH] = path
            it[KEY_WIDGET_BG_IMG_ENABLED] = enabled && path.isNotBlank()
        }
    }

    suspend fun setWidgetBgImageEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_WIDGET_BG_IMG_ENABLED] = enabled }
    }

    suspend fun setWidgetBgImageDimPercent(percent: Int) {
        context.dataStore.edit { it[KEY_WIDGET_BG_IMG_DIM] = percent.coerceIn(0, 85) }
    }

    suspend fun setWidgetBgImageScale(scale: WidgetBgScale) {
        context.dataStore.edit { it[KEY_WIDGET_BG_IMG_SCALE] = scale.name }
    }

    suspend fun setWidgetChipMode(enabled: Boolean) {
        context.dataStore.edit { it[KEY_WIDGET_CHIP_MODE] = enabled }
    }

    suspend fun setWidgetChipBgHex(hex: String) {
        context.dataStore.edit {
            it[KEY_WIDGET_CHIP_BG_HEX] = if (hex.equals("AUTO", ignoreCase = true)) "AUTO" else normalizeHex(hex)
        }
    }

    suspend fun setWidgetChipOpacityPercent(percent: Int) {
        context.dataStore.edit { it[KEY_WIDGET_CHIP_OPACITY] = percent.coerceIn(10, 100) }
    }

    suspend fun toggleWidgetCarouselPage() {
        context.dataStore.edit { prefs ->
            val current = prefs[KEY_WIDGET_CAROUSEL_IDX] ?: 0
            prefs[KEY_WIDGET_CAROUSEL_IDX] = if (current == 0) 1 else 0
        }
    }

    suspend fun restoreFromBackup(state: SettingsState) {
        context.dataStore.edit {
            it[KEY_AI_MODEL] = state.aiModel.ifBlank { DEFAULT_AI_MODEL }
            it[KEY_AUTO_SNOOZE_MIN] = state.autoSnoozeMinutes.coerceIn(5, 10)
            it[KEY_ROLLOVER_HOUR] = state.rolloverHour.coerceIn(0, 23)
            it[KEY_ROLLOVER_MINUTE] = state.rolloverMinute.coerceIn(0, 59)
            it[KEY_LAST_ROLLOVER_DATE] = state.lastRolloverDate
            it[KEY_THEME_MODE] = state.themeMode.name
            it[KEY_AMOLED_BLACK] = state.amoledBlack
            it[KEY_DYNAMIC_COLOR] = state.dynamicColor
            it[KEY_ACCENT_PALETTE] = state.accentPalette.name
            it[KEY_USE_CUSTOM_COLOR] = state.useCustomColor
            it[KEY_CUSTOM_SEED_HEX] = normalizeHex(state.customSeedHex)
            it[KEY_CARD_DENSITY] = state.cardDensity.name
            it[KEY_MOTION_MODE] = state.motionMode.name
            it[KEY_APP_FONT] = state.appFont.name
            it[KEY_USER_NAME] = state.userName.trim()
            it[KEY_ADHD_MODE] = state.adhdMode
            it[KEY_DEFAULT_FOCUS_MIN] = state.defaultFocusMinutes.coerceIn(5, 120)
            it[KEY_HAPTICS_ENABLED] = state.hapticsEnabled
            it[KEY_SORT_BIAS] = state.sortBias.name
            it[KEY_WIDGET_BG_HEX] = normalizeHex(state.widgetBgHex)
            it[KEY_WIDGET_OPACITY] = state.widgetOpacityPercent.coerceIn(0, 100)
            it[KEY_WIDGET_TEXT_HEX] = state.widgetTextHex
            it[KEY_WIDGET_SIZE] = state.widgetSize.name
            it[KEY_WIDGET_FONT] = state.widgetFont.name
            it[KEY_WIDGET_MODE] = state.widgetMode.name
            it[KEY_WIDGET_SHOW_HEADER] = state.widgetShowHeader
            it[KEY_WIDGET_SHOW_CONTROLS] = state.widgetShowControls
            it[KEY_WIDGET_QUOTE] = state.widgetQuote
            it[KEY_WIDGET_CAROUSEL_IDX] = state.widgetCarouselIndex.coerceIn(0, 1)
            it[KEY_WIDGET_CHIP_MODE] = state.widgetChipMode
            it[KEY_WIDGET_CHIP_BG_HEX] = state.widgetChipBgHex
            it[KEY_WIDGET_CHIP_OPACITY] = state.widgetChipOpacityPercent.coerceIn(10, 100)
        }
    }
}
