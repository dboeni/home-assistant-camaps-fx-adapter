package com.faltenreich.camaps.core.data

import android.content.Context
import com.faltenreich.camaps.service.camaps.CamApsFxEvent
import com.faltenreich.camaps.service.camaps.CamApsFxTrend

/**
 * Persists the latest reading, so widget and live update can be rendered at any time, e.g. after a reboot.
 * Uses the preferences file of the widget from earlier versions to keep the stored reading.
 */
class LatestReadingStore(context: Context) {

    private val preferences = context.applicationContext
        .getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun save(event: CamApsFxEvent.BloodSugar): LatestReading {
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
            .putString(KEY_AUTO_MODE, event.autoMode?.state)
            .putLong(KEY_TIME, now)
            .commit()
        return requireNotNull(get())
    }

    fun get(): LatestReading? {
        if (!preferences.contains(KEY_VALUE)) return null
        val time = preferences.getLong(KEY_TIME, 0L)
        return LatestReading(
            value = preferences.getFloat(KEY_VALUE, 0f),
            unitOfMeasurement = preferences.getString(KEY_UNIT, null).orEmpty(),
            trend = preferences.getString(KEY_TREND, null)?.let { stored ->
                // Older versions stored the arrow character instead of the name
                CamApsFxTrend.entries.firstOrNull { it.name == stored || it.arrow == stored }
            },
            autoMode = preferences.getString(KEY_AUTO_MODE, null),
            time = time,
            changedTime = preferences.getLong(KEY_CHANGED_TIME, time),
        )
    }

    companion object {

        private const val PREFERENCES_NAME = "glucose_widget"
        private const val KEY_VALUE = "value"
        private const val KEY_UNIT = "unit"
        private const val KEY_TREND = "trend"
        private const val KEY_AUTO_MODE = "auto_mode"
        private const val KEY_TIME = "time"
        private const val KEY_CHANGED_TIME = "changed_time"
    }
}
