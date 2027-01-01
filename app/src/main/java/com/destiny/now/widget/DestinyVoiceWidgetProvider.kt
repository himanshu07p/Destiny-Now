package com.destiny.now.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Bundle
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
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
                updateAll(context, appWidgetManager, appWidgetIds, appPreferences)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateAll(context, appWidgetManager, intArrayOf(appWidgetId), appPreferences)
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

        private suspend fun updateAll(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray,
            appPreferences: AppPreferences
        ) {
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
            val circleBitmap = renderCircleLogoBitmap(context, sizePx = 192)
            appWidgetIds.forEach { widgetId ->
                val views = RemoteViews(context.packageName, R.layout.widget_voice)
                views.setImageViewBitmap(R.id.voice_widget_circle, circleBitmap)
                views.setContentDescription(R.id.voice_widget_circle, nickname)
                views.setOnClickPendingIntent(R.id.voice_widget_root, pendingIntent)
                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }

        private fun renderCircleLogoBitmap(context: Context, sizePx: Int): Bitmap {
            val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            val cx = sizePx / 2f
            val cy = sizePx / 2f
            val strokeW = sizePx * 0.025f
            val r = (sizePx / 2f) - strokeW

            // Translucent monochrome glass circle
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(105, 17, 17, 19)
                style = Paint.Style.FILL
            }
            canvas.drawCircle(cx, cy, r, fillPaint)

            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(72, 255, 255, 255)
                style = Paint.Style.STROKE
                strokeWidth = strokeW
            }
            canvas.drawCircle(cx, cy, r, strokePaint)

            // Draw monochrome shooting-star logo centered inside the circle
            ContextCompat.getDrawable(context, R.drawable.ic_launcher_monochrome)?.let { logo ->
                val pad = (sizePx * 0.14f).toInt()
                logo.setBounds(pad, pad, sizePx - pad, sizePx - pad)
                logo.draw(canvas)
            }
            return bmp
        }
    }
}
