package com.faltenreich.camaps.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.text.format.DateFormat
import android.view.View
import android.widget.RemoteViews
import com.faltenreich.camaps.MainActivity
import com.faltenreich.camaps.R
import com.faltenreich.camaps.service.camaps.CamApsFxEvent
import com.faltenreich.camaps.service.camaps.CamApsFxPackageLocator
import java.util.Date
import java.util.Locale

/**
 * Home screen (and, where supported, lock screen) widget showing the latest blood sugar.
 * The latest reading is persisted, so the widget can be rendered at any time, e.g. after a reboot.
 */
class GlucoseWidget(context: Context) {

    private val context = context.applicationContext
    private val preferences = this.context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun save(event: CamApsFxEvent.BloodSugar) {
        preferences.edit()
            .putFloat(KEY_VALUE, event.value)
            .putString(KEY_UNIT, event.unitOfMeasurement)
            .putString(KEY_TREND, event.trend?.arrow)
            .putString(KEY_AUTO_MODE, event.autoMode?.state)
            .putLong(KEY_TIME, System.currentTimeMillis())
            .apply()
        updateAll()
    }

    fun updateAll() {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, GlucoseWidgetProvider::class.java))
        if (ids.isNotEmpty()) {
            update(manager, ids)
        }
    }

    fun update(manager: AppWidgetManager, ids: IntArray) {
        manager.updateAppWidget(ids, render())
    }

    private fun render(): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_glucose)
        views.setOnClickPendingIntent(R.id.widget_root, createOpenIntent())

        if (!preferences.contains(KEY_VALUE)) {
            views.setTextViewText(R.id.widget_value, context.getString(R.string.widget_no_data))
            views.setViewVisibility(R.id.widget_trend, View.GONE)
            views.setTextViewText(R.id.widget_unit, "")
            views.setTextViewText(R.id.widget_details, context.getString(R.string.cam_aps_fx))
            return views
        }

        val value = preferences.getFloat(KEY_VALUE, 0f)
        val unit = preferences.getString(KEY_UNIT, null).orEmpty()
        val trend = preferences.getString(KEY_TREND, null)
        val autoMode = preferences.getString(KEY_AUTO_MODE, null)
        val time = DateFormat.getTimeFormat(context).format(Date(preferences.getLong(KEY_TIME, 0L)))

        views.setTextViewText(R.id.widget_value, formatValue(value, unit))
        if (trend != null) {
            // Variation selector forces text presentation, otherwise ↗ and ↘ are drawn as emoji
            views.setTextViewText(R.id.widget_trend, trend + TEXT_PRESENTATION_SELECTOR)
            views.setViewVisibility(R.id.widget_trend, View.VISIBLE)
        } else {
            views.setViewVisibility(R.id.widget_trend, View.GONE)
        }
        views.setTextViewText(R.id.widget_unit, unit)
        val details = listOfNotNull(
            autoMode?.let { context.getString(R.string.widget_auto_mode, it) },
            time,
        ).joinToString(" · ")
        views.setTextViewText(R.id.widget_details, details)
        return views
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

        private const val TEXT_PRESENTATION_SELECTOR = "\uFE0E"
        private const val PREFERENCES_NAME = "glucose_widget"
        private const val KEY_VALUE = "value"
        private const val KEY_UNIT = "unit"
        private const val KEY_TREND = "trend"
        private const val KEY_AUTO_MODE = "auto_mode"
        private const val KEY_TIME = "time"
    }
}
