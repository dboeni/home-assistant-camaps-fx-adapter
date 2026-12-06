package com.faltenreich.camaps.screen.settings

data class SettingsState(
    val isLiveUpdateEnabled: Boolean,
    val liveUpdateStatus: LiveUpdateStatus,
) {

    data class LiveUpdateStatus(
        /** Live Updates require Android 16 */
        val isSupported: Boolean = true,
        val hasNotificationPermission: Boolean = true,
        /** Whether the user allows Live Updates for this app, null if unsupported */
        val canPostPromoted: Boolean? = null,
        /** Whether the shown notification is promoted, null if none is shown */
        val isPromoted: Boolean? = null,
    )
}
