package com.faltenreich.camaps.service.homeassistant

import android.os.Build
import android.util.Log
import com.faltenreich.camaps.AppStateProvider
import com.faltenreich.camaps.BuildConfig
import com.faltenreich.camaps.core.data.SettingsRepository
import com.faltenreich.camaps.screen.dashboard.log.LogEntryFactory
import com.faltenreich.camaps.service.camaps.CamApsFxAutoMode
import com.faltenreich.camaps.service.camaps.CamApsFxEvent
import com.faltenreich.camaps.service.homeassistant.device.HomeAssistantRegisterDeviceRequestBody
import com.faltenreich.camaps.service.homeassistant.network.HomeAssistantApi
import com.faltenreich.camaps.service.homeassistant.network.HomeAssistantClient
import com.faltenreich.camaps.service.homeassistant.sensor.HomeAssistantRegisterBinarySensorRequestBody
import com.faltenreich.camaps.service.homeassistant.sensor.HomeAssistantRegisterSensorRequestBody
import com.faltenreich.camaps.service.homeassistant.sensor.HomeAssistantRegisterTextSensorRequestBody
import com.faltenreich.camaps.service.homeassistant.sensor.HomeAssistantUpdateSensorRequestBody
import io.ktor.client.plugins.ResponseException
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.serialization.json.JsonPrimitive

class HomeAssistantController(
    private val appStateProvider: AppStateProvider,
    private val settingsRepository: SettingsRepository,
) {

    private lateinit var homeAssistantClient: HomeAssistantApi

    private var webhookId: String? = null
    private val registeredSensorUniqueIds = mutableSetOf<String>()
    private var isDeviceRegistered = false
    private var lastSentState: CamApsFxEvent.BloodSugar? = null
    private var lastSentAutoMode: CamApsFxEvent.AutoModeStatus? = null
    private var lastUpdateTime = 0L
    private val deviceId = settingsRepository.getDeviceId()

    suspend fun start() {
        isDeviceRegistered = false
        Log.d(TAG, "Home Assistant registration started")
        val settings = settingsRepository.getSettings().firstOrNull()?.homeAssistant ?: return
        homeAssistantClient = HomeAssistantClient(host = settings.uri, token = settings.token)
        webhookId = settings.webhookId
        // Sensors are (re-)registered once per session on their first reading,
        // so that changes of their configuration are applied to already existing sensors as well
        registeredSensorUniqueIds.clear()
        lastSentState = null
        lastSentAutoMode = null

        if (webhookId == null) {
            registerDevice()
        } else {
            validateWebhook()
        }
    }

    private fun log(state: HomeAssistantState) {
        appStateProvider.addLog(LogEntryFactory.create(state))
    }

    private suspend fun validateWebhook() {
        val deviceId = settingsRepository.getDeviceId()
        val dummySensorId = "binary_sensor.camaps_fx_adapter_${deviceId}_dummy_sensor"
        Log.d(TAG, "Validating webhook via dummy sensor: $dummySensorId")

        try {
            homeAssistantClient.getSensorState(dummySensorId)
            isDeviceRegistered = true
            log(HomeAssistantState.DeviceConnected)
            Log.d(TAG, "Webhook is valid.")
            Log.d(TAG, "Dummy sensor already registered")
            if (registeredSensorUniqueIds.isEmpty()) {
                Log.d(TAG, "Waiting for reading to register sensor..")
            } else {
                Log.d(TAG, "Glucose sensor already registered")
            }
        } catch (e: ResponseException) {
            isDeviceRegistered = false
            val statusCode = e.response.status.value
            Log.w(TAG, "Webhook validation failed with status: $statusCode", e)
            when (statusCode) {
                404, 410 -> {
                    Log.d(TAG, "Webhook is invalid, re-registering device.")
                    registerDevice()
                }
                401, 403 -> {
                    log(HomeAssistantState.Error("Authentication error. Please check your Home Assistant token."))
                }
                else -> {
                    log(HomeAssistantState.Error("Failed to validate webhook. Status: $statusCode"))
                }
            }
        } catch (exception: Exception) {
            isDeviceRegistered = false
            Log.e(TAG, "Webhook validation failed", exception)
            log(HomeAssistantState.Error("Failed to validate webhook: ${exception.message}"))
        }
    }

    private suspend fun registerDevice() {
        isDeviceRegistered = false
        Log.d(TAG, "Device ID: $deviceId")
        val requestBody = HomeAssistantRegisterDeviceRequestBody(
            deviceId = deviceId,
            appId = BuildConfig.APPLICATION_ID,
            appName = "CamAPS FX Adapter",
            appVersion = BuildConfig.VERSION_NAME,
            deviceName = "CamAPS FX Adapter",
            manufacturer = Build.MANUFACTURER,
            model = Build.MODEL,
            osName = "Android",
            osVersion = Build.VERSION.SDK_INT.toString(),
            supportsEncryption = false,
            appData = emptyMap(),
            identifiers = listOf("device_$deviceId"),
        )
        try {
            val response = homeAssistantClient.registerDevice(requestBody)
            webhookId = response.webhookId
            settingsRepository.saveHomeAssistantWebhookId(response.webhookId)
            registeredSensorUniqueIds.clear()
            settingsRepository.clearRegisteredSensorUniqueIds()
            isDeviceRegistered = true
            log(HomeAssistantState.DeviceConnected)
            Log.d(TAG, "Device registered: $response")
        } catch (exception: Exception) {
            Log.e(TAG, "Device could not be registered: $exception")
            log(HomeAssistantState.Error("Failed to register device: ${exception.message}"))
        }
        if (isDeviceRegistered) {
            registerDummySensor()
        }
    }

    private suspend fun registerDummySensor() {
        val webhookId = webhookId ?: return
        val uniqueId = "${deviceId}_dummy_sensor"
        try {
            val requestBody = HomeAssistantRegisterBinarySensorRequestBody(
                data = HomeAssistantRegisterBinarySensorRequestBody.Data(
                    uniqueId = uniqueId,
                    name = uniqueId,
                    state = true,
                )
            )
            homeAssistantClient.registerBinarySensor(requestBody, webhookId)
        } catch (exception: Exception) {
            Log.e(TAG, "Failed to register dummy sensor", exception)
        }
    }

    private suspend fun registerSensor(unit: String, state: Float, attributes: Map<String, String?>) {
        val webhookId = webhookId ?: run {
            log(HomeAssistantState.Error("Failed to register sensor for $unit due to missing webhook"))
            return
        }

        val uniqueId = getSensorUniqueId(unit)
        val requestBody = HomeAssistantRegisterSensorRequestBody(
            data = HomeAssistantRegisterSensorRequestBody.Data(
                uniqueId = uniqueId,
                name = "Blood Sugar ($unit)",
                state = state,
                unitOfMeasurement = unit,
                attributes = attributes,
            )
        )

        try {
            val response = homeAssistantClient.registerSensor(requestBody, webhookId)
            registeredSensorUniqueIds.add(uniqueId)
            settingsRepository.saveRegisteredSensorUniqueIds(registeredSensorUniqueIds)
            log(HomeAssistantState.SensorConnected)
            Log.d(TAG, "Sensor for $unit registered. Response: $response")
        } catch (e: ResponseException) {
            val statusCode = e.response.status.value
            Log.e(TAG, "Sensor for $unit could not be registered. Status: $statusCode", e)
            log(HomeAssistantState.Error("Failed to register sensor for $unit. Status: $statusCode"))
        } catch (exception: Exception) {
            Log.e(TAG, "Sensor for $unit could not be registered: $exception")
            log(HomeAssistantState.Error("Failed to register sensor for $unit. Message: ${exception.message}"))
        }
    }

    suspend fun update(state: CamApsFxEvent) {
        when (state) {
            is CamApsFxEvent.BloodSugar -> update(state)
            is CamApsFxEvent.Unknown -> Unit // TODO
        }
    }

    private suspend fun update(state: CamApsFxEvent.BloodSugar) {
        if (!isDeviceRegistered) {
            Log.w(TAG, "Device not registered, skipping sensor update")
            return
        }
        updateBloodSugar(state)
        state.autoMode?.let { updateAutoMode(it) }
    }

    private suspend fun updateBloodSugar(state: CamApsFxEvent.BloodSugar) = with(state) {
        val currentTime = System.currentTimeMillis()
        if (currentTime - lastUpdateTime < 10000) {
            Log.d(TAG, "Update throttled, skipping sensor update")
            return
        }

        // Compared field by field, since diagnostics (bitmaps) are irrelevant for Home Assistant
        val previous = lastSentState
        if (
            previous != null &&
            previous.value == value &&
            previous.unitOfMeasurement == unitOfMeasurement &&
            previous.trend == trend &&
            previous.trendSource == trendSource
        ) {
            Log.d(TAG, "Sensor state has not changed, skipping update: $value $unitOfMeasurement")
            return
        }

        val webhookId = webhookId ?: run {
            Log.e(TAG, "Device registered but webhookId is null. This should not happen.")
            return
        }

        val sensorUniqueId = getSensorUniqueId(unitOfMeasurement)
        val attributes = getSensorAttributes(state)

        if (sensorUniqueId !in registeredSensorUniqueIds) {
            registerSensor(unitOfMeasurement, value, attributes)
            // Re-registering an existing sensor does not necessarily update its state, so update afterwards
            if (sensorUniqueId !in registeredSensorUniqueIds) return
        }

        val requestBody = HomeAssistantUpdateSensorRequestBody(
            data = listOf(
                HomeAssistantUpdateSensorRequestBody.Data(
                    uniqueId = sensorUniqueId,
                    state = JsonPrimitive(value),
                    attributes = attributes,
                )
            )
        )

        try {
            homeAssistantClient.updateSensor(
                requestBody = requestBody,
                webhookId = webhookId,
            )
            Log.d(TAG, "Sensor updated successfully: $value $unitOfMeasurement")
            lastUpdateTime = currentTime
            lastSentState = state
            log(HomeAssistantState.SensorUpdated(HomeAssistantData.BloodSugar(value, unitOfMeasurement, trend?.arrow)))
        } catch (exception: Exception) {
            Log.e(TAG, "Sensor could not be updated: $exception")
            log(HomeAssistantState.Error("Failed to update sensor: $exception"))
        }
    }

    private suspend fun updateAutoMode(status: CamApsFxEvent.AutoModeStatus) {
        if (lastSentAutoMode == status) {
            Log.d(TAG, "Auto mode has not changed, skipping update: ${status.state}")
            return
        }
        val webhookId = webhookId ?: return
        val sensorUniqueId = "${deviceId}_auto_mode"
        val icon = getAutoModeIcon(status.mode)
        val attributes = mapOf(
            ATTRIBUTE_AUTO_MODE_TEXT to status.text,
            ATTRIBUTE_AUTO_MODE_DESCRIPTION to status.description,
        )

        if (sensorUniqueId !in registeredSensorUniqueIds) {
            val requestBody = HomeAssistantRegisterTextSensorRequestBody(
                data = HomeAssistantRegisterTextSensorRequestBody.Data(
                    icon = icon,
                    name = "Auto Mode",
                    state = status.state,
                    uniqueId = sensorUniqueId,
                    attributes = attributes,
                )
            )
            try {
                homeAssistantClient.registerTextSensor(requestBody, webhookId)
                registeredSensorUniqueIds.add(sensorUniqueId)
                settingsRepository.saveRegisteredSensorUniqueIds(registeredSensorUniqueIds)
                log(HomeAssistantState.SensorConnected)
            } catch (exception: Exception) {
                Log.e(TAG, "Auto mode sensor could not be registered: $exception")
                log(HomeAssistantState.Error("Failed to register auto mode sensor: ${exception.message}"))
                return
            }
        }

        val requestBody = HomeAssistantUpdateSensorRequestBody(
            data = listOf(
                HomeAssistantUpdateSensorRequestBody.Data(
                    icon = icon,
                    uniqueId = sensorUniqueId,
                    state = JsonPrimitive(status.state),
                    attributes = attributes,
                )
            )
        )
        try {
            homeAssistantClient.updateSensor(requestBody = requestBody, webhookId = webhookId)
            lastSentAutoMode = status
            log(HomeAssistantState.SensorUpdated(HomeAssistantData.AutoMode(status.state)))
        } catch (exception: Exception) {
            Log.e(TAG, "Auto mode sensor could not be updated: $exception")
            log(HomeAssistantState.Error("Failed to update auto mode sensor: $exception"))
        }
    }

    private fun getAutoModeIcon(mode: CamApsFxAutoMode?): String {
        return when (mode) {
            CamApsFxAutoMode.ON -> "mdi:sync"
            CamApsFxAutoMode.OFF -> "mdi:sync-off"
            CamApsFxAutoMode.STOPPING, CamApsFxAutoMode.STARTING -> "mdi:sync-alert"
            null -> "mdi:help-circle-outline"
        }
    }

    private fun getSensorAttributes(state: CamApsFxEvent.BloodSugar): Map<String, String?> {
        return mapOf(
            ATTRIBUTE_TREND to state.trend?.key,
            ATTRIBUTE_TREND_ARROW to state.trend?.arrow,
            ATTRIBUTE_TREND_SOURCE to state.trendSource,
        )
    }

    private fun getSensorUniqueId(unit: String): String {
        val suffix = unit.replace("/", "_")
        return "${deviceId}_blood_sugar_$suffix".lowercase()
    }

    companion object {

        private val TAG = HomeAssistantController::class.java.simpleName
        private const val ATTRIBUTE_TREND = "trend"
        private const val ATTRIBUTE_TREND_ARROW = "trend_arrow"
        private const val ATTRIBUTE_TREND_SOURCE = "trend_source"
        private const val ATTRIBUTE_AUTO_MODE_TEXT = "text"
        private const val ATTRIBUTE_AUTO_MODE_DESCRIPTION = "description"
    }
}
