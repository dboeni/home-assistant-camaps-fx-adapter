package com.faltenreich.camaps.service.camaps

sealed interface CamApsFxEvent {

    data class BloodSugar(
        val value: Float,
        val unitOfMeasurement: String,
        val trend: CamApsFxTrend? = null,
        /** Raw source the trend was derived from (resource name or text), for debugging. */
        val trendSource: String? = null,
    ) : CamApsFxEvent

    data class Unknown(
        val message: String,
    ) : CamApsFxEvent
}
