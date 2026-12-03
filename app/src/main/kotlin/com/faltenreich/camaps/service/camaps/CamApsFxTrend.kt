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

        private val UP = setOf(
            "up", "rise", "rises", "rising", "increase", "increasing",
            "steigend", "steigt", "ansteigend", "aufwärts", "aufwaerts",
        )
        private val DOWN = setOf(
            "down", "fall", "falls", "falling", "decrease", "decreasing", "drop", "dropping",
            "fallend", "fällt", "faellt", "sinkend", "sinkt", "abfallend", "abwärts", "abwaerts",
        )
        private val FAST = setOf(
            "double", "doubleup", "doubledown", "fast", "rapid", "rapidly", "quick", "quickly", "strong", "strongly", "2",
            "schnell", "rasch", "stark",
        )
        private val SLIGHT = setOf(
            "45", "slight", "slightly", "slow", "slowly", "diagonal", "fortyfive", "upright", "downright", "half",
            "leicht", "langsam", "etwas",
        )
        private val FLAT = setOf(
            "flat", "steady", "stable", "constant", "horizontal", "0",
            "stabil", "gleichbleibend", "konstant", "gleich", "unverändert", "unveraendert",
        )
        private val RIGHT = setOf("right", "rechts")

        /** Parses a text consisting of a single arrow character, e.g. "↗". */
        fun fromArrowText(text: String): CamApsFxTrend? {
            return ARROWS[text.trim().removeSuffix("️")]
        }

        /** Guesses the trend from the entry name of a drawable resource, e.g. "ic_trend_up_45". */
        fun fromResourceName(name: String): CamApsFxTrend? = fromWords(name)

        /** Guesses the trend from an accessibility description, e.g. "Glukose steigt leicht". */
        fun fromDescription(description: String): CamApsFxTrend? {
            return fromArrowText(description) ?: fromWords(description)
        }

        /** More specific patterns are checked first. */
        private fun fromWords(text: String): CamApsFxTrend? {
            val tokens = text.lowercase()
                .split(Regex("[^\\p{L}\\p{N}]+"))
                .filter(String::isNotBlank)
                .toSet()
            val joined = tokens.joinToString("_")
            // Short patterns must match a whole token to avoid false positives like "24dp"
            fun has(words: Set<String>) = words.any { it in tokens || (it.length >= 4 && joined.contains(it)) }

            val up = has(UP)
            val down = has(DOWN)
            val fast = has(FAST)
            val slight = has(SLIGHT)
            val right = has(RIGHT)
            val flat = has(FLAT) || right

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
