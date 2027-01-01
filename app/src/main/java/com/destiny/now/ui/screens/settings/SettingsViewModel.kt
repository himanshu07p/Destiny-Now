package com.destiny.now.ui.screens.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.destiny.now.ai.AiClient
import com.destiny.now.alarm.DeadlineAlarmScheduler
import com.destiny.now.data.backup.BackupManager
import com.destiny.now.data.local.dao.TaskDao
import com.destiny.now.data.prefs.AccentPalette
import com.destiny.now.data.prefs.AppFont
import com.destiny.now.data.prefs.AppIconStyle
import com.destiny.now.data.prefs.AppPreferences
import com.destiny.now.data.prefs.CardDensity
import com.destiny.now.data.prefs.MotionMode
import com.destiny.now.data.prefs.SettingsState
import com.destiny.now.data.prefs.SortBias
import com.destiny.now.data.prefs.ThemeMode
import com.destiny.now.data.prefs.WidgetBgScale
import com.destiny.now.data.prefs.WidgetMode
import com.destiny.now.data.prefs.WidgetSize
import java.io.File
import com.destiny.now.data.security.ApiKeyStore
import com.destiny.now.worker.RolloverWorker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val settings: SettingsState = SettingsState(),
    val hasApiKey: Boolean = false,
    val maskedKey: String = "",
    val canScheduleExactAlarms: Boolean = true,
    val testingKey: Boolean = false,
    val statusMessage: String? = null
)

class SettingsViewModel(
    private val context: Context,
    private val appPreferences: AppPreferences,
    private val apiKeyStore: ApiKeyStore,
    private val aiClient: AiClient,
    private val backupManager: BackupManager,
    private val taskDao: TaskDao,
    private val alarmScheduler: DeadlineAlarmScheduler
) : ViewModel() {

    private val localState = MutableStateFlow(
        SettingsUiState(
            settings = appPreferences.settingsState.value,
            hasApiKey = apiKeyStore.hasApiKey(),
            maskedKey = apiKeyStore.maskedPreview(),
            canScheduleExactAlarms = alarmScheduler.canScheduleExactAlarms()
        )
    )

    val uiState: StateFlow<SettingsUiState> = combine(
        appPreferences.settingsState,
        localState
    ) { prefs, local ->
        local.copy(settings = prefs)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = localState.value.copy(settings = appPreferences.settingsState.value)
    )

    fun refreshPermissions() {
        localState.value = localState.value.copy(
            canScheduleExactAlarms = alarmScheduler.canScheduleExactAlarms()
        )
    }

    fun clearStatus() {
        localState.value = localState.value.copy(statusMessage = null)
    }

    // Appearance
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { appPreferences.setThemeMode(mode) }
    fun setAmoledBlack(enabled: Boolean) = viewModelScope.launch { appPreferences.setAmoledBlack(enabled) }
    fun setDynamicColor(enabled: Boolean) = viewModelScope.launch { appPreferences.setDynamicColor(enabled) }
    fun setAccentPalette(palette: AccentPalette) = viewModelScope.launch { appPreferences.setAccentPalette(palette) }
    fun setCustomSeedColor(hex: String) = viewModelScope.launch {
        appPreferences.setCustomSeedColor(hex)
        localState.value = localState.value.copy(statusMessage = "Applied custom color $hex.")
    }
    fun setCardDensity(density: CardDensity) = viewModelScope.launch { appPreferences.setCardDensity(density) }
    fun setMotionMode(mode: MotionMode) = viewModelScope.launch { appPreferences.setMotionMode(mode) }
    fun setAppFont(font: AppFont) = viewModelScope.launch { appPreferences.setAppFont(font) }
    fun setAppIconStyle(style: AppIconStyle) = viewModelScope.launch {
        appPreferences.setAppIconStyle(style)
        AppIconHelper.applyIcon(context, style)
        localState.value = localState.value.copy(
            statusMessage = "App icon updated to ${style.label}."
        )
    }

    // Widget
    fun setWidgetBgHex(hex: String) = viewModelScope.launch {
        appPreferences.setWidgetBgHex(hex)
        com.destiny.now.widget.DestinyWidgetProvider.requestUpdate(context)
    }

    fun setWidgetOpacityPercent(percent: Int) = viewModelScope.launch {
        appPreferences.setWidgetOpacityPercent(percent)
        com.destiny.now.widget.DestinyWidgetProvider.requestUpdate(context)
    }

    fun setWidgetTextHex(hex: String) = viewModelScope.launch {
        appPreferences.setWidgetTextHex(hex)
        com.destiny.now.widget.DestinyWidgetProvider.requestUpdate(context)
    }

    fun setWidgetSize(size: WidgetSize) = viewModelScope.launch {
        appPreferences.setWidgetSize(size)
        com.destiny.now.widget.DestinyWidgetProvider.requestUpdate(context)
    }

    fun setWidgetFont(font: AppFont) = viewModelScope.launch {
        appPreferences.setWidgetFont(font)
        com.destiny.now.widget.DestinyWidgetProvider.requestUpdate(context)
    }

    fun setWidgetMode(mode: WidgetMode) = viewModelScope.launch {
        appPreferences.setWidgetMode(mode)
        com.destiny.now.widget.DestinyWidgetProvider.requestUpdate(context)
    }

    fun setWidgetShowHeader(show: Boolean) = viewModelScope.launch {
        appPreferences.setWidgetShowHeader(show)
        com.destiny.now.widget.DestinyWidgetProvider.requestUpdate(context)
    }

    fun setWidgetShowControls(show: Boolean) = viewModelScope.launch {
        appPreferences.setWidgetShowControls(show)
        com.destiny.now.widget.DestinyWidgetProvider.requestUpdate(context)
    }

    fun setWidgetShowVoiceButton(show: Boolean) = viewModelScope.launch {
        appPreferences.setWidgetShowVoiceButton(show)
        com.destiny.now.widget.DestinyWidgetProvider.requestUpdate(context)
    }

    fun setWidgetQuote(quote: String) = viewModelScope.launch {
        appPreferences.setWidgetQuote(quote)
        com.destiny.now.widget.DestinyWidgetProvider.requestUpdate(context)
    }

    fun setWidgetBgImageFromUri(uri: Uri) = viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
        val result = runCatching {
            val dest = File(context.filesDir, "widget_bg.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                val bmp = android.graphics.BitmapFactory.decodeStream(input)
                    ?: error("Could not decode image")
                val maxDim = 1080f
                val scale = minOf(maxDim / bmp.width.coerceAtLeast(1), maxDim / bmp.height.coerceAtLeast(1), 1f)
                val outW = (bmp.width * scale).toInt().coerceAtLeast(1)
                val outH = (bmp.height * scale).toInt().coerceAtLeast(1)
                val scaled = if (scale < 1f) {
                    android.graphics.Bitmap.createScaledBitmap(bmp, outW, outH, true).also {
                        if (it != bmp) bmp.recycle()
                    }
                } else {
                    bmp
                }
                dest.outputStream().use { out ->
                    scaled.compress(android.graphics.Bitmap.CompressFormat.JPEG, 88, out)
                }
                scaled.recycle()
                dest.absolutePath
            } ?: error("Could not open image")
        }
        result.onSuccess { path ->
            appPreferences.setWidgetBgImage(path, enabled = true)
            com.destiny.now.widget.DestinyWidgetProvider.requestUpdate(context)
            localState.value = localState.value.copy(statusMessage = "Widget background image updated.")
        }.onFailure { err ->
            localState.value = localState.value.copy(statusMessage = err.message ?: "Failed to load image.")
        }
    }

    fun setWidgetBgImageEnabled(enabled: Boolean) = viewModelScope.launch {
        appPreferences.setWidgetBgImageEnabled(enabled)
        com.destiny.now.widget.DestinyWidgetProvider.requestUpdate(context)
    }

    fun clearWidgetBgImage() = viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
        runCatching { File(context.filesDir, "widget_bg.jpg").delete() }
        appPreferences.setWidgetBgImage("", enabled = false)
        com.destiny.now.widget.DestinyWidgetProvider.requestUpdate(context)
        localState.value = localState.value.copy(statusMessage = "Widget background image removed.")
    }

    fun setWidgetBgImageDimPercent(percent: Int) = viewModelScope.launch {
        appPreferences.setWidgetBgImageDimPercent(percent)
        com.destiny.now.widget.DestinyWidgetProvider.requestUpdate(context)
    }

    fun setWidgetBgImageScale(scale: WidgetBgScale) = viewModelScope.launch {
        appPreferences.setWidgetBgImageScale(scale)
        com.destiny.now.widget.DestinyWidgetProvider.requestUpdate(context)
    }

    fun setWidgetChipMode(enabled: Boolean) = viewModelScope.launch {
        appPreferences.setWidgetChipMode(enabled)
        com.destiny.now.widget.DestinyWidgetProvider.requestUpdate(context)
    }

    fun setWidgetChipBgHex(hex: String) = viewModelScope.launch {
        appPreferences.setWidgetChipBgHex(hex)
        com.destiny.now.widget.DestinyWidgetProvider.requestUpdate(context)
    }

    fun setWidgetChipOpacityPercent(percent: Int) = viewModelScope.launch {
        appPreferences.setWidgetChipOpacityPercent(percent)
        com.destiny.now.widget.DestinyWidgetProvider.requestUpdate(context)
    }

    // Reminders & Focus
    fun setUserName(name: String) = viewModelScope.launch {
        appPreferences.setUserName(name)
        localState.value = localState.value.copy(
            statusMessage = if (name.trim().isNotEmpty()) {
                "Reminders will greet you as ${name.trim()}."
            } else {
                "Personalized greeting cleared."
            }
        )
    }
    fun setAutoSnoozeMinutes(minutes: Int) = viewModelScope.launch { appPreferences.setAutoSnoozeMinutes(minutes) }
    fun setAdhdMode(enabled: Boolean) = viewModelScope.launch { appPreferences.setAdhdMode(enabled) }
    fun setDefaultFocusMinutes(minutes: Int) = viewModelScope.launch { appPreferences.setDefaultFocusMinutes(minutes) }
    fun setHapticsEnabled(enabled: Boolean) = viewModelScope.launch { appPreferences.setHapticsEnabled(enabled) }

    // Carry-Over & Sort
    fun setSortBias(bias: SortBias) = viewModelScope.launch { appPreferences.setSortBias(bias) }
    fun setRolloverTime(hour: Int, minute: Int) = viewModelScope.launch {
        appPreferences.setRolloverTime(hour, minute)
        RolloverWorker.scheduleNightly(context, hour, minute)
        localState.value = localState.value.copy(
            statusMessage = "Nightly carry-over updated to %02d:%02d.".format(hour, minute)
        )
    }

    // AI
    fun setModel(model: String) = viewModelScope.launch { appPreferences.setAiModel(model) }
    fun setAiNickname(nickname: String) = viewModelScope.launch {
        appPreferences.setAiNickname(nickname)
        com.destiny.now.widget.DestinyVoiceWidgetProvider.requestUpdate(context)
        localState.value = localState.value.copy(
            statusMessage = "AI nickname updated to ${nickname.trim().ifEmpty { AppPreferences.DEFAULT_AI_NICKNAME }}."
        )
    }

    fun saveApiKey(rawKey: String) {
        apiKeyStore.saveApiKey(rawKey)
        localState.value = localState.value.copy(
            hasApiKey = apiKeyStore.hasApiKey(),
            maskedKey = apiKeyStore.maskedPreview(),
            statusMessage = "API key saved encrypted with Android Keystore."
        )
    }

    fun clearApiKey() {
        apiKeyStore.clearApiKey()
        localState.value = localState.value.copy(
            hasApiKey = false,
            maskedKey = "",
            statusMessage = "API key removed from device."
        )
    }

    fun testApiKey() {
        val key = apiKeyStore.getApiKey()
        if (key.isNullOrBlank()) {
            localState.value = localState.value.copy(statusMessage = "Save an API key first.")
            return
        }
        viewModelScope.launch {
            localState.value = localState.value.copy(testingKey = true, statusMessage = null)
            val model = uiState.value.settings.aiModel
            val res = aiClient.testConnection(key, model)
            localState.value = localState.value.copy(
                testingKey = false,
                statusMessage = res.fold(
                    onSuccess = { "Connected to $model ($it)" },
                    onFailure = { it.message ?: "Connection failed" }
                )
            )
        }
    }

    // Data
    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            val res = backupManager.exportToUri(uri)
            localState.value = localState.value.copy(
                statusMessage = res.fold(
                    onSuccess = { "Exported $it task(s) to JSON backup." },
                    onFailure = { "Export failed: ${it.message}" }
                )
            )
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            val res = backupManager.importFromUri(uri)
            res.onSuccess {
                alarmScheduler.syncAll(taskDao.getAllPendingTasks())
            }
            localState.value = localState.value.copy(
                statusMessage = res.fold(
                    onSuccess = { "Imported $it task(s) & synced alarms." },
                    onFailure = { "Import failed: ${it.message}" }
                )
            )
        }
    }

    fun clearCompleted() {
        viewModelScope.launch {
            val removed = taskDao.clearCompletedTasks()
            localState.value = localState.value.copy(
                statusMessage = "Cleared $removed completed task(s)."
            )
        }
    }

    fun resetAllData() {
        viewModelScope.launch {
            val pending = taskDao.getAllPendingTasks()
            pending.forEach { alarmScheduler.cancel(it.id) }
            taskDao.clearSubTasks()
            taskDao.clearTasks()
            localState.value = localState.value.copy(
                statusMessage = "All tasks deleted from device."
            )
        }
    }
}
