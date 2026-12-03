package com.faltenreich.camaps.service.camaps

import android.service.notification.StatusBarNotification
import com.faltenreich.camaps.AppStateProvider
import com.faltenreich.camaps.service.camaps.notification.CamApsFxNotificationMapper
import com.faltenreich.camaps.widget.GlucoseWidget

class CamApsFxController (
    private val appStateProvider: AppStateProvider,
    private val mapNotification: CamApsFxNotificationMapper,
    private val glucoseWidget: GlucoseWidget,
){

    suspend fun handleNotification(statusBarNotification: StatusBarNotification?): CamApsFxEvent? {
        val state = statusBarNotification?.let { mapNotification(statusBarNotification) } ?: return null
        if (state is CamApsFxEvent.BloodSugar) {
            glucoseWidget.save(state)
        }
        appStateProvider.postEvent(state)
        return state
    }
}
