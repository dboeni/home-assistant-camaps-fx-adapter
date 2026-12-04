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
import com.faltenreich.camaps.MainActivity
import com.faltenreich.camaps.R
import com.faltenreich.camaps.service.camaps.CamApsFxEvent
import com.faltenreich.camaps.service.camaps.CamApsFxPackageLocator
import com.faltenreich.camaps.service.camaps.CamApsFxTrend
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Home screen (and, where supported, lock screen) widget showing the latest blood sugar.
 * The latest reading is persisted, so the widget can be rendered at any time, e.g. after a reboot.
 */
class GlucoseWidget(context: Context) {

    private val context = context.applicationContext
    private val preferences = this.context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun save(event: CamApsFxEvent.BloodSugar) {
        val now = System.currentTimeMillis()
        val hasChanged = !preferences.contains(KEY_VALUE) ||
            preferences.getFloat(KEY_VALUE, 0f) != event.value ||
            preferences.getString(KEY_UNIT, null) != event.unitOfMeasurement
        val editor = preferences.edit()
        if (hasChanged) {
            editor.putLong(KEY_CHANGED_TIME, now)
        }
        editor
            .putFloat(KEY_VALUE, event.value)
            .putString(KEY_UNIT, event.unitOfMeasurement)
            .putString(KEY_TREND, event.trend?.name)
            .putLong(KEY_TIME, now)
            .apply()
        updateAll()
    }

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
        views.setOnClickPendingIntent(R.id.widget_root, createOpenIntent())

        if (!preferences.contains(KEY_VALUE)) {
            views.setTextViewText(R.id.widget_value, context.getString(R.string.widget_no_data))
            views.setViewVisibility(R.id.widget_trend, View.GONE)
            views.setTextViewText(R.id.widget_unit, "")
            views.setTextViewText(R.id.widget_time, context.getString(R.string.cam_aps_fx))
            return views
        }

        val value = preferences.getFloat(KEY_VALUE, 0f)
        val unit = preferences.getString(KEY_UNIT, null).orEmpty()
        val trend = preferences.getString(KEY_TREND, null)?.let { stored ->
            // Older versions stored the arrow character instead of the name
            CamApsFxTrend.entries.firstOrNull { it.name == stored || it.arrow == stored }
        }
        val changedTime = preferences.getLong(KEY_CHANGED_TIME, preferences.getLong(KEY_TIME, 0L))
        val elapsed = formatElapsedTime(changedTime)

        views.setTextViewText(R.id.widget_value, formatValue(value, unit))
        if (trend != null) {
            val bitmap = renderWithShadow(getTrendDrawable(trend))
            if (bitmap != null) {
                views.setImageViewBitmap(R.id.widget_trend, bitmap)
            } else {
                views.setImageViewResource(R.id.widget_trend, getTrendDrawable(trend))
            }
            views.setContentDescription(R.id.widget_trend, trend.arrow)
            views.setViewVisibility(R.id.widget_trend, View.VISIBLE)
        } else {
            views.setViewVisibility(R.id.widget_trend, View.GONE)
        }
        views.setTextViewText(R.id.widget_unit, unit)
        views.setTextViewText(R.id.widget_time, elapsed)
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

    /** Drawn as vector, since arrow characters may be rendered as emoji depending on the system font */
    private fun getTrendDrawable(trend: CamApsFxTrend): Int {
        return when (trend) {
            CamApsFxTrend.RISING_QUICKLY -> R.drawable.widget_trend_rising_quickly
            CamApsFxTrend.RISING -> R.drawable.widget_trend_rising
            CamApsFxTrend.RISING_SLIGHTLY -> R.drawable.widget_trend_rising_slightly
            CamApsFxTrend.STEADY -> R.drawable.widget_trend_steady
            CamApsFxTrend.FALLING_SLIGHTLY -> R.drawable.widget_trend_falling_slightly
            CamApsFxTrend.FALLING -> R.drawable.widget_trend_falling
            CamApsFxTrend.FALLING_QUICKLY -> R.drawable.widget_trend_falling_quickly
        }
    }

    /**
     * Time since the value changed, e.g. "vor 52 Minuten" or "vor 10 Stunden", localized by the system.
     * Below one minute "gerade eben" is shown, since the widget is only refreshed once a minute.
     */
    private fun formatElapsedTime(timeMillis: Long): String {
        val now = System.currentTimeMillis()
        if (now - timeMillis < DateUtils.MINUTE_IN_MILLIS) {
            return context.getString(R.string.widget_just_now)
        }
        return DateUtils.getRelativeTimeSpanString(timeMillis, now, DateUtils.MINUTE_IN_MILLIS).toString()
    }

    /** mg/dL is shown without decimals, mmol/L with one */
    private fun formatValue(value: Float, unit: String): String {
        return if (unit.equals("mg/dL", ignoreCase = true)) {
            value.toInt().toString()
        } else {
            String.format(Locale.getDefault(), "%.1f", value)
        }
    }

    /** Opens CamAPS FX, or this app if CamAPS FX is not installed */
    private fun createOpenIntent(): PendingIntent {
        val intent = CamApsFxPackageLocator.CAM_APS_FX_PACKAGE_NAMES
            .firstNotNullOfOrNull { context.packageManager.getLaunchIntentForPackage(it) }
            ?: Intent(context, MainActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {

        private val TAG = GlucoseWidget::class.java.simpleName
        private const val TREND_SIZE_DP = 36
        private const val SHADOW_RADIUS_PX = 4f
        private const val SHADOW_DY_PX = 1f
        private const val SHADOW_COLOR = 0x99000000.toInt()
        private const val PREFERENCES_NAME = "glucose_widget"
        private const val KEY_VALUE = "value"
        private const val KEY_UNIT = "unit"
        private const val KEY_TREND = "trend"
        private const val KEY_TIME = "time"
        private const val KEY_CHANGED_TIME = "changed_time"
    }
}
