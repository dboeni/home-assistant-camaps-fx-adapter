package com.faltenreich.camaps.service.homeassistant.sensor

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Sensor with a textual state, e.g. the status of the auto mode. */
@Serializable
data class HomeAssistantRegisterTextSensorRequestBody(
    @SerialName("type")
    val type: String = "register_sensor",
    @SerialName("data")
    val data: Data,
) {

    @Serializable
    data class Data(
        @SerialName("icon")
        val icon: String,
        @SerialName("name")
        val name: String,
        @SerialName("state")
        val state: String,
        @SerialName("type")
        val type: String = "sensor",
        @SerialName("unique_id")
        val uniqueId: String,
        @SerialName("attributes")
        val attributes: Map<String, String?> = emptyMap(),
        @SerialName("disabled")
        val disabled: Boolean = false,
    )
}
