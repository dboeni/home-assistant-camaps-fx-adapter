package com.faltenreich.camaps.service.camaps

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager

class CamApsFxPackageLocator(context: Context) {

    private val packageManager = context.packageManager

    fun isCamApsFxAppInstalled(): Boolean {
        return CAM_APS_FX_PACKAGE_NAMES.any(::isAppInstalled)
    }

    private fun isAppInstalled(packageName: String): Boolean {
        return try {
            packageManager.getPackageInfo(packageName, 0)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }

    companion object {

        /** Opens CamAPS FX, or this app if CamAPS FX is not installed */
        fun createOpenIntent(context: Context): PendingIntent {
            val intent = CAM_APS_FX_PACKAGE_NAMES
                .firstNotNullOfOrNull { context.packageManager.getLaunchIntentForPackage(it) }
                ?: Intent(context, com.faltenreich.camaps.MainActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return PendingIntent.getActivity(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        const val CAM_APS_FX_PACKAGE_NAME_PREFIX = "com.camdiab.fx_alert"
        val CAM_APS_FX_PACKAGE_NAMES = listOf(
            "$CAM_APS_FX_PACKAGE_NAME_PREFIX.mgdl",
            "$CAM_APS_FX_PACKAGE_NAME_PREFIX.mmoll",
        )
    }
}