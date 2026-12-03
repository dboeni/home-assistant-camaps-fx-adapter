package com.faltenreich.camaps.service.camaps

/**
 * Status of the closed loop ("Auto mode") as shown in the CamAPS FX notification.
 *
 * [state] is sent to Home Assistant as sensor state.
 */
enum class CamApsFxAutoMode(val state: String) {
    ON("an"),
    OFF("aus"),
    STOPPING("stoppen"),
    STARTING("starten"),
    ;

    companion object {

        private val TEXTS = mapOf(
            ON to setOf("an", "ein", "on", "aktiv", "active"),
            OFF to setOf("aus", "off", "inaktiv", "inactive"),
            STOPPING to setOf("stoppen", "stop", "stopping", "wird gestoppt"),
            STARTING to setOf("starten", "start", "starting", "wird gestartet"),
        )

        /** Parses the status text of the notification, e.g. "An" or "Stoppen". */
        fun fromText(text: String): CamApsFxAutoMode? {
            val normalized = text.trim().lowercase()
            return TEXTS.entries.firstOrNull { normalized in it.value }?.key
        }
    }
}
