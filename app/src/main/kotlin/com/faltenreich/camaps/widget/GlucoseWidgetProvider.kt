package com.faltenreich.camaps.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent

class GlucoseWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_REFRESH) {
            GlucoseWidget(context).updateAll()
        } else {
            super.onReceive(context, intent)
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        GlucoseWidget(context).update(appWidgetManager, appWidgetIds)
    }

    override fun onDisabled(context: Context) {
        GlucoseWidget(context).cancelRefresh()
    }

    companion object {

        const val ACTION_REFRESH = "com.faltenreich.camaps.widget.REFRESH"
    }
}
