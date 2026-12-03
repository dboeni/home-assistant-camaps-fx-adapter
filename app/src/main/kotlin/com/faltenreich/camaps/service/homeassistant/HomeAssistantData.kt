package com.faltenreich.camaps.service.homeassistant

sealed interface HomeAssistantData {

    data class BloodSugar(
        val value: Float,
        val unitOfMeasurement: String,
        val trend: String? = null,
    ) : HomeAssistantData

    data class AutoMode(
        val state: String,
    ) : HomeAssistantData
}