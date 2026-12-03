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

        /**
         * Path data of the white arrows in the trend icons of CamAPS FX (version 1.4(189)).
         * Each direction exists in three colors (yellow, grey, red) that share the same arrow paths,
         * double arrows consist of two paths. Resource ids differ between app variants (mg/dL, mmol/L),
         * so icons are recognized by their shape instead.
         */
        private val VECTOR_PATHS = mapOf(
            // ⇈
            "M153.5,293l18,18 71.3,-71.2V395h25.5V239.8L339.5,311l18,-18 -102,-102Z" to RISING_QUICKLY,
            "M153.5,219l18,18 84,-83.9L339.5,237l18,-18 -102,-102Z" to RISING_QUICKLY,
            // ↑
            "M154.5,257.5l18,18l71.3,-71.1v155.2h25.5V204.3l71.3,71.1l18,-18l-102,-102L154.5,257.5z" to RISING,
            // ↗
            "M183.4,185.8v25.4l100.7,0.1L174.4,321l18,18l109.7,-109.7l0.1,100.7h25.4V185.8H183.4z" to RISING_SLIGHTLY,
            // →
            "M254.5,155.5l-18,18l71.1,71.3H152.5v25.5h155.2l-71.1,71.3l18,18l102,-102L254.5,155.5z" to STEADY,
            // ↘
            "M326.2,184.4h-25.4l-0.1,100.7L191,175.4l-18,18l109.7,109.7L182,303.2v25.4h144.2V184.4z" to FALLING_SLIGHTLY,
            // ↓
            "M356.5,255.5l-18,-18l-71.3,71.1V153.5h-25.5v155.2l-71.3,-71.1l-18,18l102,102L356.5,255.5z" to FALLING,
            // ⇊
            "M355.5,219l-18,-18 -71.3,71.2V117h-25.5V272.2L169.5,201l-18,18 102,102Z" to FALLING_QUICKLY,
            "M355.5,293l-18,-18 -84,83.9L169.5,275l-18,18 102,102Z" to FALLING_QUICKLY,
        ).mapKeys { normalizePathData(it.key) }

        private fun normalizePathData(pathData: String): String {
            return pathData.replace(Regex("\\s+"), " ").trim()
        }

        /**
         * Recognizes the trend from the path data of a vector drawable.
         * Paths that are unknown (e.g. the colored circle) are ignored,
         * but all known ones must point into the same direction.
         */
        fun fromVectorPaths(paths: List<String>): CamApsFxTrend? {
            return paths
                .mapNotNull { VECTOR_PATHS[normalizePathData(it)] }
                .distinct()
                .singleOrNull()
        }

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
