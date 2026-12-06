package com.faltenreich.camaps.core.data

import android.text.format.DateUtils
import com.faltenreich.camaps.service.camaps.CamApsFxTrend
import java.util.Locale

/** Latest blood sugar reading, as shown by the widget and the live update */
data class LatestReading(
    val value: Float,
    val unitOfMeasurement: String,
    val trend: CamApsFxTrend?,
    /** Status of the auto mode as sent to Home Assistant, e.g. "an" */
    val autoMode: String?,
    /** Time of the latest reading */
    val time: Long,
    /** Time when the value last changed */
    val changedTime: Long,
) {

    /** mg/dL is shown without decimals, mmol/L with one */
    val formattedValue: String
        get() = if (unitOfMeasurement.equals("mg/dL", ignoreCase = true)) {
            value.toInt().toString()
        } else {
            String.format(Locale.getDefault(), "%.1f", value)
        }

    fun isChangedWithinLastMinute(now: Long = System.currentTimeMillis()): Boolean {
        return now - changedTime < DateUtils.MINUTE_IN_MILLIS
    }
}
