package com.faltenreich.camaps.service.camaps

import android.graphics.Bitmap

sealed interface CamApsFxEvent {

    data class BloodSugar(
        val value: Float,
        val unitOfMeasurement: String,
        val trend: CamApsFxTrend? = null,
        /** Raw source the trend was derived from (resource name or text), for debugging. */
        val trendSource: String? = null,
        val autoMode: AutoModeStatus? = null,
        /** Details of the notification, attached if the trend could not be recognized. */
        val diagnostics: Diagnostics? = null,
    ) : CamApsFxEvent

    data class AutoModeStatus(
        /** Recognized status, null if the text is unknown */
        val mode: CamApsFxAutoMode?,
        /** Text as shown in the notification, e.g. "An" */
        val text: String,
        /** Accessibility description of the status icon, e.g. "„Auto mode“ an" */
        val description: String?,
    ) {

        /** State for Home Assistant, falls back to the raw text so new states are not lost */
        val state: String get() = mode?.state ?: text.trim().lowercase()
    }

    data class Unknown(
        val message: String,
    ) : CamApsFxEvent

    data class Diagnostics(
        /** All RemoteViews actions as "method: value" */
        val actions: List<String>,
        val images: List<Image>,
    ) {

        data class Image(
            val label: String,
            val bitmap: Bitmap?,
        )
    }
}
