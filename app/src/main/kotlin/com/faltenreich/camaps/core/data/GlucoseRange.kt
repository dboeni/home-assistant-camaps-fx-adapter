package com.faltenreich.camaps.core.data

import java.util.Locale
import kotlin.math.pow
import kotlin.math.roundToInt

/** Position of a blood sugar value relative to the target range */
enum class GlucoseRange {
    BELOW,
    IN_RANGE,
    ABOVE,
}

/** Unit of blood sugar, with the precision CamAPS FX shows its values in */
enum class GlucoseUnit(val label: String, private val decimals: Int) {

    MG_DL("mg/dL", decimals = 0),
    MMOL_L("mmol/L", decimals = 1),
    ;

    fun fromMgDl(mgDl: Float): Float = if (this == MMOL_L) mgDl / MG_DL_PER_MMOL_L else mgDl

    fun toMgDl(value: Float): Float = if (this == MMOL_L) value * MG_DL_PER_MMOL_L else value

    /** Value in steps of the shown precision, e.g. 39 for 3.9 mmol/L, to compare values without rounding errors */
    fun toSteps(value: Float): Int = (value * 10f.pow(decimals)).roundToInt()

    fun format(value: Float, locale: Locale = Locale.getDefault()): String {
        return String.format(locale, "%.${decimals}f", value)
    }

    /** Parses user input, accepting comma and dot as decimal separator */
    fun parse(text: String): Float? {
        return text.trim().replace(',', '.').toFloatOrNull()?.takeIf { it > 0f && it.isFinite() }
    }

    companion object {

        const val MG_DL_PER_MMOL_L = 18.0182f

        fun fromLabel(label: String?): GlucoseUnit {
            return if (label?.contains("mmol", ignoreCase = true) == true) MMOL_L else MG_DL
        }
    }
}

/** Target range with inclusive limits, stored in mg/dL and compared in the precision of the value's unit */
data class TargetRange(
    val lowMgDl: Float,
    val highMgDl: Float,
) {

    fun low(unit: GlucoseUnit): Float = unit.fromMgDl(lowMgDl)

    fun high(unit: GlucoseUnit): Float = unit.fromMgDl(highMgDl)

    fun classify(value: Float, unit: GlucoseUnit): GlucoseRange {
        val steps = unit.toSteps(value)
        return when {
            steps < unit.toSteps(low(unit)) -> GlucoseRange.BELOW
            steps > unit.toSteps(high(unit)) -> GlucoseRange.ABOVE
            else -> GlucoseRange.IN_RANGE
        }
    }

    companion object {

        /** International consensus on time in range: 70–180 mg/dL (3.9–10.0 mmol/L) */
        val DEFAULT = TargetRange(lowMgDl = 70f, highMgDl = 180f)

        /** Creates a target range from limits in the given unit, or null if the lower limit is not below the upper one */
        fun of(low: Float, high: Float, unit: GlucoseUnit): TargetRange? {
            if (unit.toSteps(low) <= 0 || unit.toSteps(low) >= unit.toSteps(high)) return null
            return TargetRange(lowMgDl = unit.toMgDl(low), highMgDl = unit.toMgDl(high))
        }
    }
}
