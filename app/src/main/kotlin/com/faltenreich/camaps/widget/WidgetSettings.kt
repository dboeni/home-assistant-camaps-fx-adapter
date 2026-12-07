package com.faltenreich.camaps.widget

import android.content.Context
import androidx.annotation.StringRes
import com.faltenreich.camaps.R
import com.faltenreich.camaps.core.data.GlucoseRange
import com.faltenreich.camaps.core.data.GlucoseUnit
import com.faltenreich.camaps.core.data.LatestReading
import com.faltenreich.camaps.core.data.TargetRange

/** Colors for the value of the widget, bright to stay readable with the dark text shadow on any wallpaper */
enum class WidgetColor(val argb: Int, @param:StringRes val labelRes: Int) {

    WHITE(0xFFFFFFFF.toInt(), R.string.color_white),
    GREEN(0xFF69F0AE.toInt(), R.string.color_green),
    BLUE(0xFF40C4FF.toInt(), R.string.color_blue),
    PURPLE(0xFFE040FB.toInt(), R.string.color_purple),
    YELLOW(0xFFFFEB3B.toInt(), R.string.color_yellow),
    ORANGE(0xFFFFAB40.toInt(), R.string.color_orange),
    RED(0xFFFF5252.toInt(), R.string.color_red),
}

data class WidgetSettings(
    val isRangeColorEnabled: Boolean = true,
    val targetRange: TargetRange = TargetRange.DEFAULT,
    val belowRangeColor: WidgetColor = WidgetColor.RED,
    val inRangeColor: WidgetColor = WidgetColor.WHITE,
    val aboveRangeColor: WidgetColor = WidgetColor.YELLOW,
) {

    fun getColor(range: GlucoseRange): WidgetColor = when (range) {
        GlucoseRange.BELOW -> belowRangeColor
        GlucoseRange.IN_RANGE -> inRangeColor
        GlucoseRange.ABOVE -> aboveRangeColor
    }

    fun withColor(range: GlucoseRange, color: WidgetColor): WidgetSettings = when (range) {
        GlucoseRange.BELOW -> copy(belowRangeColor = color)
        GlucoseRange.IN_RANGE -> copy(inRangeColor = color)
        GlucoseRange.ABOVE -> copy(aboveRangeColor = color)
    }

    fun getValueColor(reading: LatestReading): WidgetColor {
        if (!isRangeColorEnabled) return DEFAULT_COLOR
        val unit = GlucoseUnit.fromLabel(reading.unitOfMeasurement)
        return getColor(targetRange.classify(reading.value, unit))
    }

    companion object {

        val DEFAULT_COLOR = WidgetColor.WHITE
    }
}

/** Persists the settings of the widget synchronously, since the widget is rendered in a broadcast receiver */
class WidgetSettingsStore(context: Context) {

    private val preferences = context.applicationContext
        .getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun get(): WidgetSettings {
        val default = WidgetSettings()
        return WidgetSettings(
            isRangeColorEnabled = preferences.getBoolean(KEY_RANGE_COLOR_ENABLED, default.isRangeColorEnabled),
            targetRange = TargetRange(
                lowMgDl = preferences.getFloat(KEY_TARGET_RANGE_LOW, default.targetRange.lowMgDl),
                highMgDl = preferences.getFloat(KEY_TARGET_RANGE_HIGH, default.targetRange.highMgDl),
            ),
            belowRangeColor = getColor(KEY_BELOW_RANGE_COLOR, default.belowRangeColor),
            inRangeColor = getColor(KEY_IN_RANGE_COLOR, default.inRangeColor),
            aboveRangeColor = getColor(KEY_ABOVE_RANGE_COLOR, default.aboveRangeColor),
        )
    }

    fun save(settings: WidgetSettings) {
        preferences.edit()
            .putBoolean(KEY_RANGE_COLOR_ENABLED, settings.isRangeColorEnabled)
            .putFloat(KEY_TARGET_RANGE_LOW, settings.targetRange.lowMgDl)
            .putFloat(KEY_TARGET_RANGE_HIGH, settings.targetRange.highMgDl)
            .putString(KEY_BELOW_RANGE_COLOR, settings.belowRangeColor.name)
            .putString(KEY_IN_RANGE_COLOR, settings.inRangeColor.name)
            .putString(KEY_ABOVE_RANGE_COLOR, settings.aboveRangeColor.name)
            .apply()
    }

    private fun getColor(key: String, default: WidgetColor): WidgetColor {
        val name = preferences.getString(key, null) ?: return default
        return WidgetColor.entries.firstOrNull { it.name == name } ?: default
    }

    companion object {

        private const val PREFERENCES_NAME = "widget_settings"
        private const val KEY_RANGE_COLOR_ENABLED = "range_color_enabled"
        private const val KEY_TARGET_RANGE_LOW = "target_range_low_mg_dl"
        private const val KEY_TARGET_RANGE_HIGH = "target_range_high_mg_dl"
        private const val KEY_BELOW_RANGE_COLOR = "below_range_color"
        private const val KEY_IN_RANGE_COLOR = "in_range_color"
        private const val KEY_ABOVE_RANGE_COLOR = "above_range_color"
    }
}
