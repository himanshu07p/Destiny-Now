package com.destiny.now.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.destiny.now.MainActivity
import com.destiny.now.R
import com.destiny.now.data.prefs.AppPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class DestinyVoiceWidgetProvider : AppWidgetProvider(), KoinComponent {
    private val appPreferences: AppPreferences by inject()

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val nickname = appPreferences.getSettings().aiNickname.ifBlank { AppPreferences.DEFAULT_AI_NICKNAME }
                val voiceIntent = Intent(context, MainActivity::class.java).apply {
                    action = ACTION_VOICE_ASSISTANT
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val pendingIntent = PendingIntent.getActivity(
                    context,
                    9050,
                    voiceIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                appWidgetIds.forEach { widgetId ->
                    val views = RemoteViews(context.packageName, R.layout.widget_voice)
                    views.setContentDescription(R.id.voice_widget_circle, nickname)
                    views.setOnClickPendingIntent(R.id.voice_widget_root, pendingIntent)
                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_VOICE_ASSISTANT = "com.destiny.now.ACTION_VOICE_ASSISTANT"

        fun requestUpdate(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, DestinyVoiceWidgetProvider::class.java))
            if (ids.isEmpty()) return
            val intent = Intent(context, DestinyVoiceWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            }
            context.sendBroadcast(intent)
        }
    }
}
