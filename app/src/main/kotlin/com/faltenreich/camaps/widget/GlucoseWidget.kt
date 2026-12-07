package com.faltenreich.camaps.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Paint
import android.os.SystemClock
import android.text.format.DateUtils
import android.util.Log
import android.view.View
import android.widget.RemoteViews
import com.faltenreich.camaps.R
import com.faltenreich.camaps.core.data.LatestReading
import com.faltenreich.camaps.core.data.LatestReadingStore
import com.faltenreich.camaps.core.ui.drawableRes
import com.faltenreich.camaps.service.camaps.CamApsFxPackageLocator
import kotlin.math.roundToInt

/** Home screen (and, where supported, lock screen) widget showing the latest blood sugar */
class GlucoseWidget(context: Context) {

    private val context = context.applicationContext
    private val latestReadingStore = LatestReadingStore(this.context)
    private val widgetSettingsStore = WidgetSettingsStore(this.context)

    fun updateAll() {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, GlucoseWidgetProvider::class.java))
        if (ids.isNotEmpty()) {
            update(manager, ids)
        } else {
            cancelRefresh()
        }
    }

    fun update(manager: AppWidgetManager, ids: IntArray) {
        manager.updateAppWidget(ids, render())
        scheduleRefresh()
    }

    /**
     * Refreshes the elapsed time once a minute, also if CamAPS FX stops sending readings.
     * The alarm does not wake up the device, it is delivered as soon as the device is awake again.
     */
    private fun scheduleRefresh() {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        alarmManager.set(
            AlarmManager.ELAPSED_REALTIME,
            SystemClock.elapsedRealtime() + DateUtils.MINUTE_IN_MILLIS,
            createRefreshIntent(),
        )
    }

    fun cancelRefresh() {
        context.getSystemService(AlarmManager::class.java)?.cancel(createRefreshIntent())
    }

    private fun createRefreshIntent(): PendingIntent {
        val intent = Intent(context, GlucoseWidgetProvider::class.java)
            .setAction(GlucoseWidgetProvider.ACTION_REFRESH)
        return PendingIntent.getBroadcast(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun render(): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_glucose)
        views.setOnClickPendingIntent(R.id.widget_root, CamApsFxPackageLocator.createOpenIntent(context))

        val reading = latestReadingStore.get() ?: run {
            views.setTextViewText(R.id.widget_value, context.getString(R.string.widget_no_data))
            // The launcher may reapply the update to the existing views, so a previous color has to be reset
            views.setTextColor(R.id.widget_value, WidgetSettings.DEFAULT_COLOR.argb)
            views.setViewVisibility(R.id.widget_trend, View.GONE)
            views.setTextViewText(R.id.widget_unit, "")
            views.setTextViewText(R.id.widget_time, context.getString(R.string.cam_aps_fx))
            return views
        }

        views.setTextViewText(R.id.widget_value, reading.formattedValue)
        views.setTextColor(R.id.widget_value, widgetSettingsStore.get().getValueColor(reading).argb)
        val trend = reading.trend
        if (trend != null) {
            val bitmap = renderWithShadow(trend.drawableRes)
            if (bitmap != null) {
                views.setImageViewBitmap(R.id.widget_trend, bitmap)
            } else {
                views.setImageViewResource(R.id.widget_trend, trend.drawableRes)
            }
            views.setContentDescription(R.id.widget_trend, trend.arrow)
            views.setViewVisibility(R.id.widget_trend, View.VISIBLE)
        } else {
            views.setViewVisibility(R.id.widget_trend, View.GONE)
        }
        views.setTextViewText(R.id.widget_unit, reading.unitOfMeasurement)
        views.setTextViewText(R.id.widget_time, formatElapsedTime(reading))
        return views
    }

    /**
     * Renders a drawable with the same blurred shadow as the texts of the widget
     * (see shadowRadius, shadowDy and shadowColor in the layout, given in pixels there as well).
     */
    private fun renderWithShadow(drawableRes: Int): Bitmap? {
        return try {
            val drawable = context.getDrawable(drawableRes) ?: return null
            val size = (TREND_SIZE_DP * context.resources.displayMetrics.density).roundToInt()
            val arrow = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            drawable.setBounds(0, 0, size, size)
            drawable.draw(Canvas(arrow))

            val offset = IntArray(2)
            val blurPaint = Paint().apply { maskFilter = BlurMaskFilter(SHADOW_RADIUS_PX, BlurMaskFilter.Blur.NORMAL) }
            val shadow = arrow.extractAlpha(blurPaint, offset)
            val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = SHADOW_COLOR }

            val result = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(result)
            canvas.drawBitmap(shadow, offset[0].toFloat(), offset[1] + SHADOW_DY_PX, shadowPaint)
            canvas.drawBitmap(arrow, 0f, 0f, null)
            shadow.recycle()
            arrow.recycle()
            result
        } catch (exception: Exception) {
            Log.w(TAG, "Could not render trend arrow", exception)
            null
        }
    }

    /**
     * Time since the value changed, e.g. "vor 52 Minuten" or "vor 10 Stunden", localized by the system.
     * Below one minute "gerade eben" is shown, since the widget is only refreshed once a minute.
     */
    private fun formatElapsedTime(reading: LatestReading): String {
        if (reading.isChangedWithinLastMinute()) {
            return context.getString(R.string.widget_just_now)
        }
        return DateUtils.getRelativeTimeSpanString(
            reading.changedTime,
            System.currentTimeMillis(),
            DateUtils.MINUTE_IN_MILLIS,
        ).toString()
    }

    companion object {

        private val TAG = GlucoseWidget::class.java.simpleName
        private const val TREND_SIZE_DP = 36
        private const val SHADOW_RADIUS_PX = 4f
        private const val SHADOW_DY_PX = 1f
        private const val SHADOW_COLOR = 0x99000000.toInt()
    }
}
