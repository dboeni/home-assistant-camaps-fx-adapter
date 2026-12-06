package com.faltenreich.camaps.service.liveupdate

import com.faltenreich.camaps.core.data.LatestReading
import com.faltenreich.camaps.core.data.LatestReadingStore
import com.faltenreich.camaps.core.data.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

/** Shows or hides the live update depending on the setting of the user */
class LiveUpdateController(
    private val settingsRepository: SettingsRepository,
    private val latestReadingStore: LatestReadingStore,
    val notification: LiveUpdateNotification,
) {

    fun isEnabled(): Flow<Boolean> = settingsRepository.isLiveUpdateEnabled()

    suspend fun setEnabled(isEnabled: Boolean) {
        settingsRepository.saveLiveUpdateEnabled(isEnabled)
        if (isEnabled) {
            latestReadingStore.get()?.let(notification::show)
        } else {
            notification.cancel()
        }
    }

    suspend fun update(reading: LatestReading) {
        if (isEnabled().first()) {
            notification.show(reading)
        }
    }
}
