package com.faltenreich.camaps.service.homeassistant.sensor

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonPrimitive

@Serializable
data class HomeAssistantUpdateSensorRequestBody(
    @SerialName("type")
    val type: String = "update_sensor_states",
    @SerialName("data")
    val data: List<Data>,
) {

    @Serializable
    data class Data(
        @SerialName("icon")
        val icon: String = "mdi:water-alert",
        /** Number or text, depending on the sensor */
        @SerialName("state")
        val state: JsonPrimitive,
        @SerialName("type")
        val type: String = "sensor",
        @SerialName("unique_id")
        val uniqueId: String,
        @SerialName("attributes")
        val attributes: Map<String, String?> = emptyMap(),
    )
}