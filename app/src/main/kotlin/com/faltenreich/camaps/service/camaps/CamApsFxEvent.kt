package com.faltenreich.camaps.service.camaps

import android.graphics.Bitmap

sealed interface CamApsFxEvent {

    data class BloodSugar(
        val value: Float,
        val unitOfMeasurement: String,
        val trend: CamApsFxTrend? = null,
        /** Raw source the trend was derived from (resource name or text), for debugging. */
        val trendSource: String? = null,
        /** Details of the notification, attached if the trend could not be recognized. */
        val diagnostics: Diagnostics? = null,
    ) : CamApsFxEvent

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
