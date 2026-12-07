package com.faltenreich.camaps

import android.content.Context
import com.faltenreich.camaps.core.data.KeyValueStore
import com.faltenreich.camaps.core.data.LatestReadingStore
import com.faltenreich.camaps.core.data.SettingsRepository
import com.faltenreich.camaps.service.camaps.CamApsFxController
import com.faltenreich.camaps.service.camaps.CamApsFxPackageLocator
import com.faltenreich.camaps.service.camaps.notification.CamApsFxNotificationMapper
import com.faltenreich.camaps.service.homeassistant.HomeAssistantController
import com.faltenreich.camaps.service.liveupdate.LiveUpdateController
import com.faltenreich.camaps.service.liveupdate.LiveUpdateNotification
import com.faltenreich.camaps.widget.GlucoseWidget
import com.faltenreich.camaps.widget.WidgetSettingsStore

object ServiceLocator {

    lateinit var appStateProvider: AppStateProvider
    lateinit var settingsRepository: SettingsRepository
    lateinit var homeAssistantController: HomeAssistantController
    lateinit var camApsFxController: CamApsFxController
    lateinit var camApsFxPackageLocator: CamApsFxPackageLocator
    lateinit var liveUpdateController: LiveUpdateController
    lateinit var latestReadingStore: LatestReadingStore
    lateinit var glucoseWidget: GlucoseWidget
    lateinit var widgetSettingsStore: WidgetSettingsStore

    fun setup(context: Context) {
        if (::appStateProvider.isInitialized) { return }

        appStateProvider = AppStateProvider()
        settingsRepository = SettingsRepository(
            keyValueStore = KeyValueStore(context),
        )
        latestReadingStore = LatestReadingStore(context)
        glucoseWidget = GlucoseWidget(context)
        widgetSettingsStore = WidgetSettingsStore(context)
        liveUpdateController = LiveUpdateController(
            settingsRepository = settingsRepository,
            latestReadingStore = latestReadingStore,
            notification = LiveUpdateNotification(context),
        )
        homeAssistantController = HomeAssistantController(
            appStateProvider = appStateProvider,
            settingsRepository = settingsRepository,
        )
        camApsFxController = CamApsFxController(
            appStateProvider = appStateProvider,
            mapNotification = CamApsFxNotificationMapper(context.applicationContext),
            latestReadingStore = latestReadingStore,
            glucoseWidget = glucoseWidget,
            liveUpdateController = liveUpdateController,
        )
        camApsFxPackageLocator = CamApsFxPackageLocator(context)
    }
}

inline fun <reified T> locate(): T = with(ServiceLocator) {
    when (T::class) {
        AppStateProvider::class -> appStateProvider
        SettingsRepository::class -> settingsRepository
        HomeAssistantController::class -> homeAssistantController
        CamApsFxController::class -> camApsFxController
        CamApsFxPackageLocator::class -> camApsFxPackageLocator
        LiveUpdateController::class -> liveUpdateController
        LatestReadingStore::class -> latestReadingStore
        GlucoseWidget::class -> glucoseWidget
        WidgetSettingsStore::class -> widgetSettingsStore
        else -> error("")
    } as T
}