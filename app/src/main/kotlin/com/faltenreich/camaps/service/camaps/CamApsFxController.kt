package com.faltenreich.camaps.service.camaps

import android.service.notification.StatusBarNotification
import com.faltenreich.camaps.AppStateProvider
import com.faltenreich.camaps.core.data.LatestReadingStore
import com.faltenreich.camaps.service.camaps.notification.CamApsFxNotificationMapper
import com.faltenreich.camaps.service.liveupdate.LiveUpdateController
import com.faltenreich.camaps.widget.GlucoseWidget

class CamApsFxController (
    private val appStateProvider: AppStateProvider,
    private val mapNotification: CamApsFxNotificationMapper,
    private val latestReadingStore: LatestReadingStore,
    private val glucoseWidget: GlucoseWidget,
    private val liveUpdateController: LiveUpdateController,
){

    suspend fun handleNotification(statusBarNotification: StatusBarNotification?): CamApsFxEvent? {
        val state = statusBarNotification?.let { mapNotification(statusBarNotification) } ?: return null
        if (state is CamApsFxEvent.BloodSugar) {
            val reading = latestReadingStore.save(state)
            glucoseWidget.updateAll()
            liveUpdateController.update(reading)
        }
        appStateProvider.postEvent(state)
        return state
    }
}
