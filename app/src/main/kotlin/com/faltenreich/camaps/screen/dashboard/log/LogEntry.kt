package com.faltenreich.camaps.screen.dashboard.log

import android.graphics.Bitmap

data class LogEntry(
    val dateTime: String,
    val source: String,
    val message: String,
    val issue: Issue? = null,
    val details: List<String> = emptyList(),
    val images: List<Image> = emptyList(),
) {

    enum class Issue {

        MISSING_APP,
        MISSING_PERMISSION,
    }

    data class Image(
        val label: String,
        val bitmap: Bitmap?,
    )
}
