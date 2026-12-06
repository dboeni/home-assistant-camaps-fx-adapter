package com.faltenreich.camaps.service.liveupdate

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import com.faltenreich.camaps.R
import com.faltenreich.camaps.core.data.LatestReading
import com.faltenreich.camaps.core.ui.drawableRes
import com.faltenreich.camaps.service.camaps.CamApsFxPackageLocator
import com.faltenreich.camaps.service.camaps.CamApsFxTrend

/**
 * Ongoing notification showing the latest blood sugar.
 *
 * From Android 16 on it requests to be promoted as Live Update, which shows it pinned on the lock screen,
 * at the top of the notification drawer and as chip in the status bar (value as text, trend arrow as icon).
 * Whether it is promoted is decided by the system (and the user, who can turn it off per app),
 * see https://developer.android.com/develop/ui/views/notifications/live-update.
 * Requirements: ongoing, standard style, content title, no custom views, not colorized, channel not IMPORTANCE_MIN.
 */
class LiveUpdateNotification(context: Context) {

    private val context = context.applicationContext
    private val notificationManager = this.context.getSystemService(NotificationManager::class.java)

    val isSupported: Boolean
        get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA

    fun hasNotificationPermission(): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    }

    /** Whether the user allows Live Updates for this app, null if not supported */
    fun canPostPromoted(): Boolean? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.BAKLAVA) return null
        return notificationManager.canPostPromotedNotifications()
    }

    /** Whether the currently shown notification is promoted to a Live Update, null if none is shown or unsupported */
    fun isPromoted(): Boolean? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.BAKLAVA) return null
        val notification = notificationManager.activeNotifications
            .firstOrNull { it.id == NOTIFICATION_ID }
            ?.notification
            ?: return null
        return notification.flags and Notification.FLAG_PROMOTED_ONGOING != 0
    }

    fun createNotificationSettingsIntent(): Intent {
        return Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    /** Settings for Live Updates of this app if available (Android 16 QPR2+), otherwise its notification settings */
    fun createManageSettingsIntent(): Intent {
        val intent = Intent(ACTION_MANAGE_APP_PROMOTED_NOTIFICATIONS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val isAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA &&
            intent.resolveActivity(context.packageManager) != null
        return if (isAvailable) intent else createNotificationSettingsIntent()
    }

    fun show(reading: LatestReading) {
        if (!hasNotificationPermission()) {
            Log.w(TAG, "Missing permission to post notifications")
            return
        }
        createChannel()
        try {
            notificationManager.notify(NOTIFICATION_ID, build(reading))
        } catch (exception: SecurityException) {
            Log.w(TAG, "Could not post notification", exception)
        }
    }

    fun cancel() {
        notificationManager.cancel(NOTIFICATION_ID)
    }

    private fun build(reading: LatestReading): Notification {
        val trend = reading.trend
        val title = "${reading.formattedValue} ${reading.unitOfMeasurement}"
        val text = listOfNotNull(
            trend?.let { context.getString(it.labelRes) },
            reading.autoMode?.let { context.getString(R.string.live_update_auto_mode, it) },
        ).joinToString(" · ")

        val builder = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(trend?.drawableRes ?: R.drawable.ic_notification_glucose)
            .setContentTitle(title)
            .setContentText(text.ifEmpty { null })
            .setContentIntent(CamApsFxPackageLocator.createOpenIntent(context))
            .setCategory(Notification.CATEGORY_STATUS)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            // The system shows and updates the elapsed time itself, e.g. "vor 5 Min."
            .setWhen(reading.changedTime)
            .setShowWhen(true)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
            // Equivalent of setRequestPromotedOngoing(true), which is only available from Android 16 QPR2 (API 36.1) on
            // and sets this extra, which Android 16 already evaluates
            builder.addExtras(Bundle().apply { putBoolean(EXTRA_REQUEST_PROMOTED_ONGOING, true) })
            // Text of the status bar chip, shown completely up to 7 characters
            builder.setShortCriticalText(reading.formattedValue)
        }
        return builder.build()
    }

    private fun createChannel() {
        if (notificationManager.getNotificationChannel(CHANNEL_ID) != null) return
        // Low importance: silent, but not IMPORTANCE_MIN, which prevents the promotion
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.live_update_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        notificationManager.createNotificationChannel(channel)
    }

    private val CamApsFxTrend.labelRes: Int
        get() = when (this) {
            CamApsFxTrend.RISING_QUICKLY -> R.string.trend_rising_quickly
            CamApsFxTrend.RISING -> R.string.trend_rising
            CamApsFxTrend.RISING_SLIGHTLY -> R.string.trend_rising_slightly
            CamApsFxTrend.STEADY -> R.string.trend_steady
            CamApsFxTrend.FALLING_SLIGHTLY -> R.string.trend_falling_slightly
            CamApsFxTrend.FALLING -> R.string.trend_falling
            CamApsFxTrend.FALLING_QUICKLY -> R.string.trend_falling_quickly
        }

    companion object {

        private val TAG = LiveUpdateNotification::class.java.simpleName
        private const val CHANNEL_ID = "live_update"
        private const val NOTIFICATION_ID = 1
        // Notification.EXTRA_REQUEST_PROMOTED_ONGOING and Settings.ACTION_MANAGE_APP_PROMOTED_NOTIFICATIONS (API 36.1)
        private const val EXTRA_REQUEST_PROMOTED_ONGOING = "android.requestPromotedOngoing"
        private const val ACTION_MANAGE_APP_PROMOTED_NOTIFICATIONS = "android.settings.MANAGE_APP_PROMOTED_NOTIFICATIONS"
    }
}
