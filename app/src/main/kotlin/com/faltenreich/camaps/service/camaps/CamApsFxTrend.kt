package com.faltenreich.camaps.service.camaps

/**
 * Direction of the blood sugar trend as shown by the arrow in the CamAPS FX notification.
 *
 * [key] is sent to Home Assistant as machine-readable attribute,
 * [arrow] as human-readable one.
 */
enum class CamApsFxTrend(val key: String, val arrow: String) {
    RISING_QUICKLY("rising_quickly", "⇈"),
    RISING("rising", "↑"),
    RISING_SLIGHTLY("rising_slightly", "↗"),
    STEADY("steady", "→"),
    FALLING_SLIGHTLY("falling_slightly", "↘"),
    FALLING("falling", "↓"),
    FALLING_QUICKLY("falling_quickly", "⇊"),
    ;

    companion object {

        private val ARROWS = mapOf(
            "⇈" to RISING_QUICKLY, "⇑" to RISING_QUICKLY,
            "↑" to RISING, "⬆" to RISING,
            "↗" to RISING_SLIGHTLY, "⬈" to RISING_SLIGHTLY,
            "→" to STEADY, "➡" to STEADY,
            "↘" to FALLING_SLIGHTLY, "⬊" to FALLING_SLIGHTLY,
            "↓" to FALLING, "⬇" to FALLING,
            "⇊" to FALLING_QUICKLY, "⇓" to FALLING_QUICKLY,
        )

        /** Parses a text consisting of a single arrow character, e.g. "↗". */
        fun fromArrowText(text: String): CamApsFxTrend? {
            return ARROWS[text.trim().removeSuffix("️")]
        }

        /**
         * Guesses the trend from the entry name of a drawable resource, e.g. "ic_trend_up_45".
         * More specific patterns are checked first.
         */
        fun fromResourceName(name: String): CamApsFxTrend? {
            val tokens = name.lowercase().split('_', '-', '.')
                .filter(String::isNotBlank)
                .toSet()
            val joined = tokens.joinToString("_")
            // Short patterns must match a whole token to avoid false positives like "24dp"
            fun has(vararg any: String) = any.any { it in tokens || (it.length >= 4 && joined.contains(it)) }

            val up = has("up", "rise", "rising", "increase", "increasing")
            val down = has("down", "fall", "falling", "decrease", "decreasing", "drop", "dropping")
            val fast = has("double", "doubleup", "doubledown", "fast", "rapid", "rapidly", "quick", "quickly", "strong", "2")
            val slight = has("45", "slight", "slightly", "slow", "slowly", "diagonal", "fortyfive", "forty_five", "upright", "downright", "half")
            val right = has("right")
            val flat = has("flat", "steady", "stable", "level", "constant", "horizontal", "0") || right

            return when {
                up && !down && fast -> RISING_QUICKLY
                down && !up && fast -> FALLING_QUICKLY
                up && !down && (slight || right) -> RISING_SLIGHTLY
                down && !up && (slight || right) -> FALLING_SLIGHTLY
                up && !down -> RISING
                down && !up -> FALLING
                flat -> STEADY
                else -> null
            }
        }
    }
}
