package com.faltenreich.camaps.core.ui

import androidx.annotation.DrawableRes
import com.faltenreich.camaps.R
import com.faltenreich.camaps.service.camaps.CamApsFxTrend

/** White arrow, used instead of arrow characters since those may be rendered as emoji depending on the font */
@get:DrawableRes
val CamApsFxTrend.drawableRes: Int
    get() = when (this) {
        CamApsFxTrend.RISING_QUICKLY -> R.drawable.widget_trend_rising_quickly
        CamApsFxTrend.RISING -> R.drawable.widget_trend_rising
        CamApsFxTrend.RISING_SLIGHTLY -> R.drawable.widget_trend_rising_slightly
        CamApsFxTrend.STEADY -> R.drawable.widget_trend_steady
        CamApsFxTrend.FALLING_SLIGHTLY -> R.drawable.widget_trend_falling_slightly
        CamApsFxTrend.FALLING -> R.drawable.widget_trend_falling
        CamApsFxTrend.FALLING_QUICKLY -> R.drawable.widget_trend_falling_quickly
    }
