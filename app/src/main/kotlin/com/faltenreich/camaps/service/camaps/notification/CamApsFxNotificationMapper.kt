package com.faltenreich.camaps.service.camaps.notification

import android.app.Notification
import android.content.Context
import android.content.res.Resources
import android.service.notification.StatusBarNotification
import android.util.Log
import android.widget.RemoteViews
import com.faltenreich.camaps.service.camaps.CamApsFxEvent
import com.faltenreich.camaps.service.camaps.CamApsFxPackageLocator
import com.faltenreich.camaps.service.camaps.CamApsFxTrend
import kotlin.reflect.full.memberProperties
import kotlin.reflect.jvm.isAccessible

class CamApsFxNotificationMapper(private val context: Context) {

    @Suppress("Deprecation")
    private val Notification.remoteViews: RemoteViews?
        get() = contentView ?: bigContentView

    operator fun invoke(statusBarNotification: StatusBarNotification): CamApsFxEvent? {
        val packageName = statusBarNotification.packageName
        val camApsFxNotification = statusBarNotification
            .takeIf { packageName.startsWith(CamApsFxPackageLocator.CAM_APS_FX_PACKAGE_NAME_PREFIX) }
            ?.notification
            ?: return null
        val remoteViews = camApsFxNotification.remoteViews ?: run {
            return CamApsFxEvent.Unknown("Missing contentView")
        }
        val remoteViewActions = getRemoteViewActions(remoteViews).takeIf(List<*>::isNotEmpty) ?: run {
            return CamApsFxEvent.Unknown("Missing actions")
        }
        Log.d(TAG, "RemoteViews actions: " + remoteViewActions.joinToString { "${it.methodName}: ${it.value}" })
        val setTextActions = remoteViewActions.filter { it.methodName == "setText" }

        val value = setTextActions.firstNotNullOfOrNull { (it.value as? String)?.toFloatOrNull() }
        val unitOfMeasurement = setTextActions.mapNotNull {
            val text = it.value as? String ?: return@mapNotNull null
            val isUnit = text.equals(CAM_APS_FX_UNIT_MOLAR, ignoreCase = true) ||
                text.equals(CAM_APS_FX_UNIT_MASS, ignoreCase = true)
            if (isUnit) text else null
        }.firstOrNull()

        return when {
            value != null && unitOfMeasurement != null -> {
                val (trend, trendSource) = getTrend(packageName, remoteViewActions)
                CamApsFxEvent.BloodSugar(
                    value = value,
                    unitOfMeasurement = unitOfMeasurement,
                    trend = trend,
                    trendSource = trendSource,
                )
            }
            else -> {
                val actionsJoined = remoteViewActions.joinToString { action ->
                    "${action.methodName}: ${action.value}"
                }
                CamApsFxEvent.Unknown(message = actionsJoined)
            }
        }
    }

    /**
     * Derives the trend arrow from the notification.
     * CamAPS FX may render it either as text (e.g. "↗") or as image resource (e.g. "ic_arrow_up_45"),
     * so both are checked. Returns the trend (if recognized) and the raw source it was derived from.
     */
    private fun getTrend(
        packageName: String,
        actions: List<RemoteViewAction>,
    ): Pair<CamApsFxTrend?, String?> {
        actions.filter { it.methodName == "setText" }
            .mapNotNull { it.value?.toString() }
            .firstNotNullOfOrNull { text -> CamApsFxTrend.fromArrowText(text)?.let { it to text } }
            ?.let { return it }

        val resources = try {
            context.packageManager.getResourcesForApplication(packageName)
        } catch (exception: Exception) {
            Log.w(TAG, "Could not access resources of $packageName", exception)
            null
        }
        val imageResourceNames = actions
            .filter { it.methodName in IMAGE_RESOURCE_METHOD_NAMES }
            .mapNotNull { action ->
                val resourceId = action.value as? Int ?: return@mapNotNull null
                resources?.getEntryNameOrNull(resourceId) ?: "0x${Integer.toHexString(resourceId)}"
            }
        imageResourceNames
            .firstNotNullOfOrNull { name -> CamApsFxTrend.fromResourceName(name)?.let { it to name } }
            ?.let { return it }

        // Unrecognized: keep the raw image names so the mapping can be extended later
        return null to imageResourceNames.joinToString().takeIf(String::isNotBlank)
    }

    private fun Resources.getEntryNameOrNull(resourceId: Int): String? {
        return try {
            getResourceEntryName(resourceId)
        } catch (_: Resources.NotFoundException) {
            null
        }
    }

    private fun getRemoteViewActions(from: RemoteViews): List<RemoteViewAction> {
        val actionsProperty = RemoteViews::class.memberProperties
            .firstOrNull { it.name == "mActions" }
            ?: return emptyList()
        actionsProperty.isAccessible = true
        val actions = actionsProperty.get(from) as? ArrayList<*> ?: return emptyList()
        return actions.mapNotNull(::getRemoteViewAction)
    }

    private fun getRemoteViewAction(from: Any): RemoteViewAction? {
        val memberProperties = from::class.memberProperties

        val methodNameProperty = memberProperties
            .firstOrNull { it.name == "mMethodName" || it.name == "methodName" }
            ?: return null
        methodNameProperty.isAccessible = true
        val methodName = methodNameProperty.getter.call(from) as? String ?: return null

        val valueProperty = memberProperties
            .firstOrNull { it.name == "mValue" || it.name == "value" }
            ?: return null
        valueProperty.isAccessible = true
        val value = valueProperty.getter.call(from)

        return RemoteViewAction(methodName, value)
    }

    companion object {

        private val TAG = CamApsFxNotificationMapper::class.java.simpleName
        private val IMAGE_RESOURCE_METHOD_NAMES = setOf("setImageResource", "setBackgroundResource")
        private const val CAM_APS_FX_UNIT_MOLAR = "mmol/L"
        private const val CAM_APS_FX_UNIT_MASS = "mg/dL"
    }
}