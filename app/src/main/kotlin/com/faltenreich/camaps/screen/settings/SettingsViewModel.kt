package com.faltenreich.camaps.screen.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.faltenreich.camaps.locate
import com.faltenreich.camaps.service.liveupdate.LiveUpdateController
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val liveUpdateController: LiveUpdateController = locate(),
) : ViewModel() {

    private val liveUpdateStatus = MutableStateFlow(SettingsState.LiveUpdateStatus())

    val state = combine(
        liveUpdateController.isEnabled(),
        liveUpdateStatus,
        ::SettingsState,
    ).stateIn(
        scope = viewModelScope,
        started = SharingStarted.Lazily,
        initialValue = SettingsState(isLiveUpdateEnabled = false, liveUpdateStatus = liveUpdateStatus.value),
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

    companion object {

        private const val STATUS_DELAY_MILLIS = 500L
    }
}
