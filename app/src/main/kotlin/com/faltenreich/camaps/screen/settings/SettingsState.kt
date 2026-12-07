package com.faltenreich.camaps.screen.settings

import com.faltenreich.camaps.core.data.GlucoseUnit
import com.faltenreich.camaps.widget.WidgetSettings

data class SettingsState(
    val isLiveUpdateEnabled: Boolean,
    val liveUpdateStatus: LiveUpdateStatus,
    val widgetSettings: WidgetSettings,
    /** Unit of the latest reading, in which the target range is shown and entered */
    val glucoseUnit: GlucoseUnit,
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
