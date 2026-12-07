package com.faltenreich.camaps.screen.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.faltenreich.camaps.core.data.GlucoseRange
import com.faltenreich.camaps.core.data.GlucoseUnit
import com.faltenreich.camaps.core.data.LatestReadingStore
import com.faltenreich.camaps.core.data.TargetRange
import com.faltenreich.camaps.locate
import com.faltenreich.camaps.service.liveupdate.LiveUpdateController
import com.faltenreich.camaps.widget.GlucoseWidget
import com.faltenreich.camaps.widget.WidgetColor
import com.faltenreich.camaps.widget.WidgetSettings
import com.faltenreich.camaps.widget.WidgetSettingsStore
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val liveUpdateController: LiveUpdateController = locate(),
    private val widgetSettingsStore: WidgetSettingsStore = locate(),
    private val glucoseWidget: GlucoseWidget = locate(),
    latestReadingStore: LatestReadingStore = locate(),
) : ViewModel() {

    private val liveUpdateStatus = MutableStateFlow(SettingsState.LiveUpdateStatus())
    private val widgetSettings = MutableStateFlow(widgetSettingsStore.get())
    private val glucoseUnit = GlucoseUnit.fromLabel(latestReadingStore.get()?.unitOfMeasurement)

    val state = combine(
        liveUpdateController.isEnabled(),
        liveUpdateStatus,
        widgetSettings,
    ) { isLiveUpdateEnabled, liveUpdateStatus, widgetSettings ->
        SettingsState(isLiveUpdateEnabled, liveUpdateStatus, widgetSettings, glucoseUnit)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Lazily,
        initialValue = SettingsState(
            isLiveUpdateEnabled = false,
            liveUpdateStatus = liveUpdateStatus.value,
            widgetSettings = widgetSettings.value,
            glucoseUnit = glucoseUnit,
        ),
    )

    fun setLiveUpdateEnabled(isEnabled: Boolean) = viewModelScope.launch {
        liveUpdateController.setEnabled(isEnabled)
        // Posting a notification is asynchronous, so the system decides about the promotion with a short delay
        delay(STATUS_DELAY_MILLIS)
        refreshStatus()
    }

    fun onNotificationPermissionResult(isGranted: Boolean) = viewModelScope.launch {
        if (isGranted && state.value.isLiveUpdateEnabled) {
            setLiveUpdateEnabled(true)
        } else {
            refreshStatus()
        }
    }

    fun refreshStatus() {
        val notification = liveUpdateController.notification
        liveUpdateStatus.value = SettingsState.LiveUpdateStatus(
            isSupported = notification.isSupported,
            hasNotificationPermission = notification.hasNotificationPermission(),
            canPostPromoted = notification.canPostPromoted(),
            isPromoted = notification.isPromoted(),
        )
    }

    fun openNotificationSettings(context: Context) {
        context.startActivity(liveUpdateController.notification.createNotificationSettingsIntent())
    }

    fun openLiveUpdateSettings(context: Context) {
        context.startActivity(liveUpdateController.notification.createManageSettingsIntent())
    }

    fun setRangeColorEnabled(isEnabled: Boolean) {
        updateWidgetSettings(widgetSettings.value.copy(isRangeColorEnabled = isEnabled))
    }

    fun setTargetRange(targetRange: TargetRange) {
        updateWidgetSettings(widgetSettings.value.copy(targetRange = targetRange))
    }

    fun setRangeColor(range: GlucoseRange, color: WidgetColor) {
        updateWidgetSettings(widgetSettings.value.withColor(range, color))
    }

    private fun updateWidgetSettings(settings: WidgetSettings) {
        if (settings == widgetSettings.value) return
        widgetSettings.value = settings
        widgetSettingsStore.save(settings)
        glucoseWidget.updateAll()
    }

    companion object {

        private const val STATUS_DELAY_MILLIS = 500L
    }
}
