package com.faltenreich.camaps.service.camaps.notification

import android.app.Notification
import android.content.Context
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.Icon
import android.service.notification.StatusBarNotification
import android.util.Log
import android.widget.RemoteViews
import com.faltenreich.camaps.service.camaps.CamApsFxAutoMode
import com.faltenreich.camaps.service.camaps.CamApsFxEvent
import com.faltenreich.camaps.service.camaps.CamApsFxPackageLocator
import com.faltenreich.camaps.service.camaps.CamApsFxTrend
import org.xmlpull.v1.XmlPullParser
import kotlin.reflect.full.memberProperties
import kotlin.reflect.jvm.isAccessible

class CamApsFxNotificationMapper(private val context: Context) {

    private var lastDiagnosticImageLabels: List<String>? = null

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
                val resources = getResources(packageName)
                val trendResult = getTrend(resources, remoteViewActions)
                CamApsFxEvent.BloodSugar(
                    value = value,
                    unitOfMeasurement = unitOfMeasurement,
                    trend = trendResult?.first,
                    trendSource = trendResult?.second,
                    autoMode = getAutoMode(setTextActions, remoteViewActions),
                    diagnostics = if (trendResult == null) getChangedDiagnostics(resources, remoteViewActions) else null,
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
     * The notification shows the status of the auto mode as text (e.g. "An", "Aus", "Stoppen", "Starten")
     * next to an icon whose content description mentions "Auto mode".
     */
    private fun getAutoMode(
        setTextActions: List<RemoteViewAction>,
        actions: List<RemoteViewAction>,
    ): CamApsFxEvent.AutoModeStatus? {
        val description = actions
            .filter { it.methodName == "setContentDescription" }
            .mapNotNull { it.value?.toString() }
            .firstOrNull { it.contains(AUTO_MODE_KEYWORD, ignoreCase = true) }
        val candidates = setTextActions
            .mapNotNull { it.value?.toString()?.trim() }
            .filter { text ->
                text.isNotEmpty() &&
                    text.replace(',', '.').toFloatOrNull() == null &&
                    !text.equals(CAM_APS_FX_UNIT_MOLAR, ignoreCase = true) &&
                    !text.equals(CAM_APS_FX_UNIT_MASS, ignoreCase = true) &&
                    CamApsFxTrend.fromArrowText(text) == null
            }
        candidates
            .firstNotNullOfOrNull { text -> CamApsFxAutoMode.fromText(text)?.let { it to text } }
            ?.let { (mode, text) -> return CamApsFxEvent.AutoModeStatus(mode, text, description) }
        // Unknown status text: only trust it if the notification mentions the auto mode
        val text = candidates.firstOrNull()?.takeIf { description != null } ?: return null
        return CamApsFxEvent.AutoModeStatus(mode = null, text = text, description = description)
    }

    private fun getResources(packageName: String): Resources? {
        return try {
            context.packageManager.getResourcesForApplication(packageName)
        } catch (exception: Exception) {
            Log.w(TAG, "Could not access resources of $packageName", exception)
            null
        }
    }

    /**
     * Derives the trend arrow from the notification. CamAPS FX may expose it as
     * arrow text (e.g. "↗"), as accessibility description (e.g. "rising") or
     * as image resource with a meaningful name (e.g. "ic_arrow_up_45"), so all of them are checked.
     *
     * @return the trend and the raw source it was derived from, or null if not recognized
     */
    private fun getTrend(
        resources: Resources?,
        actions: List<RemoteViewAction>,
    ): Pair<CamApsFxTrend, String>? {
        actions.filter { it.methodName == "setText" }
            .mapNotNull { it.value?.toString() }
            .firstNotNullOfOrNull { text -> CamApsFxTrend.fromArrowText(text)?.let { it to text } }
            ?.let { return it }

        actions.filter { it.methodName == "setContentDescription" }
            .mapNotNull { it.value?.toString() }
            .firstNotNullOfOrNull { text -> CamApsFxTrend.fromDescription(text)?.let { it to text } }
            ?.let { return it }

        val imageResourceIds = actions
            .filter { it.methodName in IMAGE_RESOURCE_METHOD_NAMES }
            .mapNotNull { it.value as? Int }
        resources ?: return null

        imageResourceIds
            .firstNotNullOfOrNull { resourceId ->
                val paths = resources.getVectorPathData(resourceId) ?: return@firstNotNullOfOrNull null
                CamApsFxTrend.fromVectorPaths(paths)?.let { it to "icon 0x${Integer.toHexString(resourceId)}" }
            }
            ?.let { return it }

        return imageResourceIds
            .mapNotNull { resources.getEntryNameOrNull(it) }
            .firstNotNullOfOrNull { name -> CamApsFxTrend.fromResourceName(name)?.let { it to name } }
    }

    /** Reads the path data of a vector drawable, or null if the resource is no vector drawable. */
    private fun Resources.getVectorPathData(resourceId: Int): List<String>? {
        return try {
            if (getResourceTypeName(resourceId) != "drawable") return null
            val parser = getXml(resourceId)
            try {
                val paths = mutableListOf<String>()
                var event = parser.eventType
                while (event != XmlPullParser.END_DOCUMENT) {
                    if (event == XmlPullParser.START_TAG && parser.name == "path") {
                        val pathData = parser.getAttributeValue(ANDROID_NAMESPACE, "pathData")
                            ?: (0 until parser.attributeCount)
                                .firstOrNull { parser.getAttributeNameResource(it) == android.R.attr.pathData }
                                ?.let(parser::getAttributeValue)
                        pathData?.let(paths::add)
                    }
                    event = parser.next()
                }
                paths
            } finally {
                parser.close()
            }
        } catch (_: Exception) {
            // Not an XML resource, e.g. a PNG
            null
        }
    }

    /** Returns diagnostics only if the images differ from the last time, to keep the log readable. */
    private fun getChangedDiagnostics(
        resources: Resources?,
        actions: List<RemoteViewAction>,
    ): CamApsFxEvent.Diagnostics? {
        val diagnostics = getDiagnostics(resources, actions)
        val imageLabels = diagnostics.images.map { it.label }
        if (imageLabels == lastDiagnosticImageLabels) return null
        lastDiagnosticImageLabels = imageLabels
        return diagnostics
    }

    private fun getDiagnostics(
        resources: Resources?,
        actions: List<RemoteViewAction>,
    ): CamApsFxEvent.Diagnostics {
        val images = actions.mapNotNull { action ->
            when (val value = action.value) {
                is Int -> if (action.methodName in IMAGE_RESOURCE_METHOD_NAMES) {
                    CamApsFxEvent.Diagnostics.Image(
                        label = "${action.methodName} ${describeResource(resources, value)}",
                        bitmap = resources?.loadDrawableOrNull(value)?.toBitmapOrNull(),
                    )
                } else null
                is Icon -> CamApsFxEvent.Diagnostics.Image(
                    label = "${action.methodName} Icon",
                    bitmap = try { value.loadDrawable(context)?.toBitmapOrNull() } catch (_: Exception) { null },
                )
                is Bitmap -> CamApsFxEvent.Diagnostics.Image(
                    label = "${action.methodName} Bitmap",
                    bitmap = value,
                )
                else -> null
            }
        }
        return CamApsFxEvent.Diagnostics(
            actions = actions.map { action ->
                val value = action.value
                val description = if (value is Int && action.methodName in IMAGE_RESOURCE_METHOD_NAMES) {
                    describeResource(resources, value)
                } else {
                    value.toString()
                }
                "${action.methodName}: $description"
            },
            images = images,
        )
    }

    private fun describeResource(resources: Resources?, resourceId: Int): String {
        val hex = "0x${Integer.toHexString(resourceId)}"
        val name = try {
            resources?.let { "${it.getResourceTypeName(resourceId)}/${it.getResourceEntryName(resourceId)}" }
        } catch (_: Resources.NotFoundException) {
            null
        }
        return if (name != null) "$name ($hex)" else hex
    }

    private fun Resources.getEntryNameOrNull(resourceId: Int): String? {
        return try {
            getResourceEntryName(resourceId)
        } catch (_: Resources.NotFoundException) {
            null
        }
    }

    private fun Resources.loadDrawableOrNull(resourceId: Int): Drawable? {
        return try {
            getDrawable(resourceId, null)
        } catch (exception: Exception) {
            Log.w(TAG, "Could not load drawable 0x${Integer.toHexString(resourceId)}", exception)
            null
        }
    }

    private fun Drawable.toBitmapOrNull(): Bitmap? {
        if (this is BitmapDrawable && bitmap != null) return bitmap
        return try {
            val width = intrinsicWidth.takeIf { it > 0 } ?: DIAGNOSTIC_IMAGE_SIZE
            val height = intrinsicHeight.takeIf { it > 0 } ?: DIAGNOSTIC_IMAGE_SIZE
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            setBounds(0, 0, width, height)
            draw(canvas)
            bitmap
        } catch (exception: Exception) {
            Log.w(TAG, "Could not render drawable", exception)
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
        return try {
            getReflectionAction(from) ?: describeOtherAction(from)
        } catch (exception: Exception) {
            Log.w(TAG, "Could not read action ${from::class.java.simpleName}", exception)
            null
        }
    }

    private fun getReflectionAction(from: Any): RemoteViewAction? {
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

    /** Other action types (e.g. bitmaps, tints) are kept with their fields for diagnostics only. */
    private fun describeOtherAction(from: Any): RemoteViewAction {
        val fields = from.javaClass.declaredFields
            .filterNot { java.lang.reflect.Modifier.isStatic(it.modifiers) }
            .joinToString { field ->
                val value = try {
                    field.isAccessible = true
                    field.get(from)
                } catch (_: Exception) {
                    "?"
                }
                "${field.name}=$value"
            }
        return RemoteViewAction(methodName = "<${from.javaClass.simpleName}>", value = fields)
    }

    companion object {

        private val TAG = CamApsFxNotificationMapper::class.java.simpleName
        private val IMAGE_RESOURCE_METHOD_NAMES = setOf("setImageResource", "setBackgroundResource")
        private const val DIAGNOSTIC_IMAGE_SIZE = 96
        private const val ANDROID_NAMESPACE = "http://schemas.android.com/apk/res/android"
        private const val AUTO_MODE_KEYWORD = "auto mode"
        private const val CAM_APS_FX_UNIT_MOLAR = "mmol/L"
        private const val CAM_APS_FX_UNIT_MASS = "mg/dL"
    }
}
