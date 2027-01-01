package com.destiny.now.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.text.SpannableString
import android.text.Spanned
import android.text.style.TypefaceSpan
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import androidx.core.graphics.ColorUtils
import com.destiny.now.MainActivity
import com.destiny.now.R
import com.destiny.now.alarm.DeadlineAlarmScheduler
import com.destiny.now.data.local.dao.TaskDao
import com.destiny.now.data.prefs.AppFont
import com.destiny.now.data.prefs.AppPreferences
import com.destiny.now.data.prefs.WidgetBgScale
import com.destiny.now.data.prefs.WidgetMode
import com.destiny.now.domain.SmartSorter
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class DestinyWidgetProvider : AppWidgetProvider(), KoinComponent {
    private val taskDao: TaskDao by inject()
    private val appPreferences: AppPreferences by inject()
    private val alarmScheduler: DeadlineAlarmScheduler by inject()

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_COMPLETE_TASK -> {
                val taskId = intent.getStringExtra(EXTRA_TASK_ID) ?: return
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        com.destiny.now.domain.RecurrenceHelper.completeAndScheduleNext(
                            taskId = taskId,
                            taskDao = taskDao,
                            alarmScheduler = alarmScheduler
                        )
                        refreshAll(context)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            ACTION_TOGGLE_CAROUSEL -> {
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        appPreferences.toggleWidgetCarouselPage()
                        refreshAll(context)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            else -> super.onReceive(context, intent)
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateWidgets(context, appWidgetManager, appWidgetIds, taskDao, appPreferences)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateWidgets(context, appWidgetManager, intArrayOf(appWidgetId), taskDao, appPreferences)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun refreshAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, DestinyWidgetProvider::class.java))
        updateWidgets(context, manager, ids, taskDao, appPreferences)
    }

    companion object {
        const val ACTION_COMPLETE_TASK = "com.destiny.now.ACTION_WIDGET_COMPLETE_TASK"
        const val ACTION_TOGGLE_CAROUSEL = "com.destiny.now.ACTION_WIDGET_TOGGLE_CAROUSEL"
        private const val EXTRA_TASK_ID = "extra_widget_task_id"
        private val timeFmt = DateTimeFormatter.ofPattern("HH:mm")

        fun requestUpdate(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, DestinyWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return
            val intent = Intent(context, DestinyWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            }
            context.sendBroadcast(intent)
        }

        private fun renderRoundedBgBitmap(
            baseColorInt: Int,
            opacityPercent: Int,
            widthPx: Int = 640,
            heightPx: Int = 320,
            imagePath: String = "",
            imageEnabled: Boolean = false,
            dimPercent: Int = 35,
            scaleMode: WidgetBgScale = WidgetBgScale.CROP
        ): Bitmap {
            val safeW = widthPx.coerceIn(110, 840)
            val safeH = heightPx.coerceIn(60, 840)
            val bmp = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            val r = (minOf(safeW, safeH) * 0.14f).coerceIn(24f, 64f)
            val rect = RectF(0f, 0f, safeW.toFloat(), safeH.toFloat())
            val clipPath = Path().apply { addRoundRect(rect, r, r, Path.Direction.CW) }

            val file = if (imageEnabled && imagePath.isNotBlank()) File(imagePath) else null
            if (file != null && file.exists()) {
                val src = decodeSampledBitmap(file, safeW, safeH)
                if (src != null) {
                    canvas.save()
                    canvas.clipPath(clipPath)
                    val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = baseColorInt }
                    canvas.drawRect(rect, basePaint)

                    val srcW = src.width.toFloat().coerceAtLeast(1f)
                    val srcH = src.height.toFloat().coerceAtLeast(1f)
                    val scale = if (scaleMode == WidgetBgScale.CROP) {
                        maxOf(safeW / srcW, safeH / srcH)
                    } else {
                        minOf(safeW / srcW, safeH / srcH)
                    }
                    val drawW = srcW * scale
                    val drawH = srcH * scale
                    val left = (safeW - drawW) / 2f
                    val top = (safeH - drawH) / 2f
                    val dst = RectF(left, top, left + drawW, top + drawH)
                    val imgAlpha = (opacityPercent.coerceIn(0, 100) / 100f * 255f).toInt()
                    val imgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                        alpha = imgAlpha
                    }
                    canvas.drawBitmap(src, null, dst, imgPaint)
                    src.recycle()

                    val dimAlpha = (dimPercent.coerceIn(0, 85) / 100f * 255f).toInt()
                    if (dimAlpha > 0) {
                        val dimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = ColorUtils.setAlphaComponent(baseColorInt, dimAlpha)
                        }
                        canvas.drawRect(rect, dimPaint)
                    }
                    canvas.restore()
                    return bmp
                }
            }

            val alpha = (opacityPercent.coerceIn(0, 100) / 100f * 255f).toInt()
            if (alpha > 0) {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = ColorUtils.setAlphaComponent(baseColorInt, alpha)
                }
                canvas.drawRoundRect(rect, r, r, paint)
            }
            return bmp
        }

        private fun decodeSampledBitmap(file: File, reqW: Int, reqH: Int): Bitmap? {
            return runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, bounds)
                var inSampleSize = 1
                if (bounds.outHeight > reqH || bounds.outWidth > reqW) {
                    val halfH = bounds.outHeight / 2
                    val halfW = bounds.outWidth / 2
                    while ((halfH / inSampleSize) >= reqH && (halfW / inSampleSize) >= reqW) {
                        inSampleSize *= 2
                    }
                }
                val opts = BitmapFactory.Options().apply { this.inSampleSize = inSampleSize }
                BitmapFactory.decodeFile(file.absolutePath, opts)
            }.getOrNull()
        }

        private fun fontFamilyString(appFont: AppFont): String = when (appFont) {
            AppFont.SYSTEM -> "sans-serif"
            AppFont.ROBOTO_FLEX -> "roboto-flex"
            AppFont.SANS -> "sans-serif"
            AppFont.ROBOTO_THIN -> "sans-serif-thin"
            AppFont.LIGHT -> "sans-serif-light"
            AppFont.MEDIUM -> "sans-serif-medium"
            AppFont.ROBOTO_BLACK -> "sans-serif-black"
            AppFont.CONDENSED -> "sans-serif-condensed"
            AppFont.SERIF -> "serif"
            AppFont.CASUAL -> "casual"
            AppFont.MONO -> "monospace"
            AppFont.CURSIVE -> "cursive"
        }

        private fun styledText(text: String, family: String): CharSequence =
            SpannableString(text).apply {
                setSpan(TypefaceSpan(family), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }

        private suspend fun updateWidgets(
            context: Context,
            manager: AppWidgetManager,
            ids: IntArray,
            taskDao: TaskDao,
            appPreferences: AppPreferences
        ) {
            val now = System.currentTimeMillis()
            val settings = appPreferences.getSettings()
            val showQuote = when (settings.widgetMode) {
                WidgetMode.TASKS -> false
                WidgetMode.QUOTE -> true
                WidgetMode.CAROUSEL -> settings.widgetCarouselIndex == 1
            }

            val pending = if (showQuote) emptyList() else SmartSorter.sort(
                taskDao.getAllPendingTasksWithSubTasks(),
                now,
                settings.sortBias
            )

            val bgInt = runCatching { Color.parseColor(settings.widgetBgHex) }
                .getOrDefault(Color.parseColor("#1B1E2E"))
            val isLightBg = settings.widgetOpacityPercent > 25 && ColorUtils.calculateLuminance(bgInt) > 0.5
            val autoTextColor = if (isLightBg) Color.parseColor("#1A1C22") else Color.WHITE
            val textColor = if (settings.widgetTextHex.equals("AUTO", ignoreCase = true)) {
                autoTextColor
            } else {
                runCatching { Color.parseColor(settings.widgetTextHex) }.getOrDefault(autoTextColor)
            }
            val bodyColor = ColorUtils.setAlphaComponent(textColor, 225)
            val chipMode = settings.widgetChipMode
            val autoChipColor = if (ColorUtils.calculateLuminance(textColor) > 0.5) {
                Color.parseColor("#181A24")
            } else {
                Color.parseColor("#FFFFFF")
            }
            val chipColorInt = if (settings.widgetChipBgHex.equals("AUTO", ignoreCase = true)) {
                autoChipColor
            } else {
                runCatching { Color.parseColor(settings.widgetChipBgHex) }.getOrDefault(autoChipColor)
            }
            val chipAlpha = (settings.widgetChipOpacityPercent.coerceIn(10, 100) / 100f * 255f).toInt()
            val padH = (12f * context.resources.displayMetrics.density).toInt()
            val padV = (7f * context.resources.displayMetrics.density).toInt()
            val padVOff = (2f * context.resources.displayMetrics.density).toInt()
            val fontName = fontFamilyString(settings.widgetFont)
            val titleSp = settings.widgetSize.titleSp
            val bodySp = settings.widgetSize.bodySp

            val wrapIds = listOf(
                R.id.widget_task_wrap_1,
                R.id.widget_task_wrap_2,
                R.id.widget_task_wrap_3,
                R.id.widget_task_wrap_4
            )
            val chipBgIds = listOf(
                R.id.widget_task_chip_bg_1,
                R.id.widget_task_chip_bg_2,
                R.id.widget_task_chip_bg_3,
                R.id.widget_task_chip_bg_4
            )
            val slotIds = listOf(
                R.id.widget_task_1,
                R.id.widget_task_2,
                R.id.widget_task_3,
                R.id.widget_task_4
            )
            val zone = ZoneId.systemDefault()

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPending = PendingIntent.getActivity(
                context,
                9001,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val voiceIntent = Intent(context, MainActivity::class.java).apply {
                action = DestinyVoiceWidgetProvider.ACTION_VOICE_ASSISTANT
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val voicePending = PendingIntent.getActivity(
                context,
                9003,
                voiceIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val carouselIntent = Intent(context, DestinyWidgetProvider::class.java).apply {
                action = ACTION_TOGGLE_CAROUSEL
            }
            val carouselPending = PendingIntent.getBroadcast(
                context,
                9002,
                carouselIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val bgCache = HashMap<Long, Bitmap>()
            ids.forEach { widgetId ->
            val options = manager.getAppWidgetOptions(widgetId)
            val isLandscape = context.resources.configuration.orientation ==
                android.content.res.Configuration.ORIENTATION_LANDSCAPE
            val optWDp = if (isLandscape) {
                options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 320)
            } else {
                options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 320)
            }.takeIf { it > 0 } ?: 320
            val optHDp = if (isLandscape) {
                options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 160)
            } else {
                options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 160)
            }.takeIf { it > 0 } ?: 160
            val density = context.resources.displayMetrics.density
            val rawW = (optWDp * density).toInt().coerceAtLeast(110)
            val rawH = (optHDp * density).toInt().coerceAtLeast(60)
            val maxEdge = maxOf(rawW, rawH).toFloat()
            val capScale = if (maxEdge > 840f) 840f / maxEdge else 1f
            val optW = (rawW * capScale).toInt().coerceAtLeast(110)
            val optH = (rawH * capScale).toInt().coerceAtLeast(60)
            val sizeKey = (optW.toLong() shl 32) or (optH.toLong() and 0xFFFFFFFFL)
            val bgBitmap = bgCache.getOrPut(sizeKey) {
                renderRoundedBgBitmap(
                    baseColorInt = bgInt,
                    opacityPercent = settings.widgetOpacityPercent,
                    widthPx = optW,
                    heightPx = optH,
                    imagePath = settings.widgetBgImagePath,
                    imageEnabled = settings.widgetBgImageEnabled,
                    dimPercent = settings.widgetBgImageDimPercent,
                    scaleMode = settings.widgetBgImageScale
                )
            }
                val views = RemoteViews(context.packageName, R.layout.widget_destiny)
                views.setOnClickPendingIntent(R.id.widget_root, openPending)
                views.setImageViewBitmap(R.id.widget_bg_image, bgBitmap)

                val showHeaderRow = settings.widgetShowHeader || settings.widgetShowControls || settings.widgetShowVoiceButton || settings.widgetMode == WidgetMode.CAROUSEL
                views.setViewVisibility(R.id.widget_header_row, if (showHeaderRow) View.VISIBLE else View.GONE)

                views.setViewVisibility(R.id.widget_title, if (settings.widgetShowHeader && !showQuote) View.VISIBLE else View.INVISIBLE)
                views.setViewVisibility(R.id.widget_count, if (settings.widgetShowHeader && !showQuote) View.VISIBLE else View.GONE)
                views.setViewVisibility(R.id.widget_voice_btn, if (settings.widgetShowVoiceButton) View.VISIBLE else View.GONE)
                views.setViewVisibility(R.id.widget_add_btn, if (settings.widgetShowControls) View.VISIBLE else View.GONE)
                val showArrows = settings.widgetMode == WidgetMode.CAROUSEL
                views.setViewVisibility(R.id.widget_prev_btn, if (showArrows) View.VISIBLE else View.GONE)
                views.setViewVisibility(R.id.widget_next_btn, if (showArrows) View.VISIBLE else View.GONE)

                views.setOnClickPendingIntent(R.id.widget_prev_btn, carouselPending)
                views.setOnClickPendingIntent(R.id.widget_next_btn, carouselPending)
                views.setOnClickPendingIntent(R.id.widget_voice_btn, voicePending)
                views.setOnClickPendingIntent(R.id.widget_add_btn, openPending)

                views.setTextViewText(R.id.widget_title, styledText("Today", fontName))
                views.setTextColor(R.id.widget_title, textColor)
                views.setTextViewTextSize(R.id.widget_title, TypedValue.COMPLEX_UNIT_SP, titleSp)

                views.setTextViewText(R.id.widget_count, styledText("${pending.size}", fontName))
                views.setTextColor(R.id.widget_count, bodyColor)
                views.setTextColor(R.id.widget_prev_btn, textColor)
                views.setTextColor(R.id.widget_next_btn, textColor)
                views.setInt(R.id.widget_voice_btn, "setColorFilter", textColor)
                views.setTextColor(R.id.widget_add_btn, textColor)

                if (showQuote) {
                    views.setViewVisibility(R.id.widget_tasks_container, View.GONE)
                    views.setViewVisibility(R.id.widget_quote_wrap, View.VISIBLE)
                    views.setViewVisibility(R.id.widget_quote_chip_bg, if (chipMode) View.VISIBLE else View.GONE)
                    if (chipMode) {
                        views.setInt(R.id.widget_quote_chip_bg, "setColorFilter", chipColorInt)
                        views.setInt(R.id.widget_quote_chip_bg, "setImageAlpha", chipAlpha)
                    }
                    views.setTextViewText(R.id.widget_quote_text, styledText(settings.widgetQuote, fontName))
                    views.setTextColor(R.id.widget_quote_text, textColor)
                    views.setTextViewTextSize(R.id.widget_quote_text, TypedValue.COMPLEX_UNIT_SP, bodySp + 2f)
                    views.setViewPadding(
                        R.id.widget_quote_text,
                        if (chipMode) padH else 0,
                        if (chipMode) padV else padVOff,
                        if (chipMode) padH else 0,
                        if (chipMode) padV else padVOff
                    )
                } else {
                    views.setViewVisibility(R.id.widget_quote_wrap, View.GONE)
                    views.setViewVisibility(R.id.widget_tasks_container, View.VISIBLE)
                    if (pending.isEmpty()) {
                        views.setViewVisibility(wrapIds[0], View.VISIBLE)
                        views.setViewVisibility(chipBgIds[0], if (chipMode) View.VISIBLE else View.GONE)
                        if (chipMode) {
                            views.setInt(chipBgIds[0], "setColorFilter", chipColorInt)
                            views.setInt(chipBgIds[0], "setImageAlpha", chipAlpha)
                        }
                        views.setTextViewText(slotIds[0], styledText("All clear", fontName))
                        views.setTextColor(slotIds[0], bodyColor)
                        views.setTextViewTextSize(slotIds[0], TypedValue.COMPLEX_UNIT_SP, bodySp)
                        views.setViewPadding(
                            slotIds[0],
                            if (chipMode) padH else 0,
                            if (chipMode) padV else padVOff,
                            if (chipMode) padH else 0,
                            if (chipMode) padV else padVOff
                        )
                        views.setOnClickPendingIntent(slotIds[0], openPending)
                        for (i in 1 until slotIds.size) {
                            views.setViewVisibility(wrapIds[i], View.GONE)
                        }
                    } else {
                        for (i in slotIds.indices) {
                            val item = pending.getOrNull(i)
                            if (item != null) {
                                val due = Instant.ofEpochMilli(item.task.deadlineEpochMs)
                                    .atZone(zone)
                                    .toLocalTime()
                                    .format(timeFmt)
                                val dot = when (item.task.priority.name) {
                                    "HIGH" -> "● "
                                    "MEDIUM" -> "◐ "
                                    else -> "○ "
                                }
                                val completeIntent = Intent(context, DestinyWidgetProvider::class.java).apply {
                                    action = ACTION_COMPLETE_TASK
                                    putExtra(EXTRA_TASK_ID, item.task.id)
                                }
                                val completePending = PendingIntent.getBroadcast(
                                    context,
                                    (item.task.id.hashCode() and 0x7FFFF) + i,
                                    completeIntent,
                                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                                )
                                views.setViewVisibility(wrapIds[i], View.VISIBLE)
                                views.setViewVisibility(chipBgIds[i], if (chipMode) View.VISIBLE else View.GONE)
                                if (chipMode) {
                                    views.setInt(chipBgIds[i], "setColorFilter", chipColorInt)
                                    views.setInt(chipBgIds[i], "setImageAlpha", chipAlpha)
                                }
                                views.setTextViewText(slotIds[i], styledText("$dot$due  ${item.task.title}", fontName))
                                views.setTextColor(slotIds[i], bodyColor)
                                views.setTextViewTextSize(slotIds[i], TypedValue.COMPLEX_UNIT_SP, bodySp)
                                views.setViewPadding(
                                    slotIds[i],
                                    if (chipMode) padH else 0,
                                    if (chipMode) padV else padVOff,
                                    if (chipMode) padH else 0,
                                    if (chipMode) padV else padVOff
                                )
                                views.setOnClickPendingIntent(slotIds[i], completePending)
                            } else {
                                views.setViewVisibility(wrapIds[i], View.GONE)
                            }
                        }
                    }
                }
                manager.updateAppWidget(widgetId, views)
            }
        }
    }
}
