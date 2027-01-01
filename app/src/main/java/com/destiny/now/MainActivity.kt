package com.destiny.now

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.destiny.now.alarm.NotificationHelper
import com.destiny.now.data.local.dao.TaskDao
import com.destiny.now.data.prefs.AppPreferences
import com.destiny.now.data.prefs.SettingsState
import com.destiny.now.ui.navigation.DestinyNavHost
import com.destiny.now.ui.theme.DestinyNowTheme
import com.destiny.now.worker.RolloverWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    private val taskDao: TaskDao by inject()
    private val appPreferences: AppPreferences by inject()

    private var deepLinkTaskId by mutableStateOf<String?>(null)
    private var quickAddDraftTitle by mutableStateOf<String?>(null)
    private var openAiVoiceMode by mutableStateOf(false)

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Permission handled gracefully in UI if denied */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableHighRefreshRate()
        enableEdgeToEdge()
        handleIncomingIntent(intent)
        requestNotificationsIfNeeded()

        setContent {
            val settings by appPreferences.settingsState.collectAsStateWithLifecycle()
            DestinyNowTheme(settings = settings) {
                DestinyNavHost(
                    initialFocusTaskId = deepLinkTaskId,
                    onConsumeInitialTask = { deepLinkTaskId = null },
                    quickAddDraftTitle = quickAddDraftTitle,
                    onConsumeQuickAdd = { quickAddDraftTitle = null },
                    openAiVoiceMode = openAiVoiceMode,
                    onConsumeAiVoiceMode = { openAiVoiceMode = false }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        intent.getStringExtra(NotificationHelper.EXTRA_TASK_ID)?.let { taskId ->
            deepLinkTaskId = taskId
        }
        when (intent.action) {
            Intent.ACTION_SEND -> {
                val text = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim()
                if (!text.isNullOrEmpty()) quickAddDraftTitle = text.take(160)
            }
            Intent.ACTION_PROCESS_TEXT -> {
                val text = intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString()?.trim()
                if (!text.isNullOrEmpty()) quickAddDraftTitle = text.take(160)
            }
            ACTION_QUICK_ADD -> {
                quickAddDraftTitle = ""
            }
            com.destiny.now.widget.DestinyVoiceWidgetProvider.ACTION_VOICE_ASSISTANT -> {
                openAiVoiceMode = true
            }
        }
    }

    private fun enableHighRefreshRate() {
        runCatching {
            val currentDisplay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) display else @Suppress("DEPRECATION") windowManager.defaultDisplay
            val currentMode = currentDisplay?.mode ?: return
            val bestMode = currentDisplay.supportedModes
                .filter { it.physicalWidth == currentMode.physicalWidth && it.physicalHeight == currentMode.physicalHeight }
                .maxByOrNull { it.refreshRate }
            if (bestMode != null && bestMode.refreshRate > currentMode.refreshRate) {
                window.attributes = window.attributes.apply {
                    preferredDisplayModeId = bestMode.modeId
                }
            }
        }
    }

    companion object {
        const val ACTION_QUICK_ADD = "com.destiny.now.ACTION_QUICK_ADD"
    }

    override fun onPause() {
        super.onPause()
        com.destiny.now.widget.DestinyWidgetProvider.requestUpdate(this)
    }

    override fun onResume() {
        super.onResume()
        lifecycleScope.launch(Dispatchers.IO) {
            val today = LocalDate.now().toString()
            val settings = appPreferences.getSettings()
            if (settings.lastRolloverDate < today) {
                RolloverWorker.runRolloverIfNeeded(taskDao, appPreferences, todayIso = today)
            }
        }
    }

    private fun requestNotificationsIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}
