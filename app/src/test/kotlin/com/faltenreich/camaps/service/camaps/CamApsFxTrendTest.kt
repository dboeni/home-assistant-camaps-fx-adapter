package com.faltenreich.camaps.service.camaps

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CamApsFxTrendTest {

    @Test
    fun parsesArrowText() {
        assertEquals(CamApsFxTrend.RISING_QUICKLY, CamApsFxTrend.fromArrowText("⇈"))
        assertEquals(CamApsFxTrend.RISING, CamApsFxTrend.fromArrowText("↑"))
        assertEquals(CamApsFxTrend.RISING_SLIGHTLY, CamApsFxTrend.fromArrowText(" ↗ "))
        assertEquals(CamApsFxTrend.STEADY, CamApsFxTrend.fromArrowText("→"))
        assertEquals(CamApsFxTrend.FALLING_SLIGHTLY, CamApsFxTrend.fromArrowText("↘"))
        assertEquals(CamApsFxTrend.FALLING, CamApsFxTrend.fromArrowText("⬇️"))
        assertEquals(CamApsFxTrend.FALLING_QUICKLY, CamApsFxTrend.fromArrowText("⇊"))
        assertNull(CamApsFxTrend.fromArrowText("97"))
        assertNull(CamApsFxTrend.fromArrowText("mg/dL"))
    }

    @Test
    fun parsesResourceNames() {
        assertEquals(CamApsFxTrend.RISING_QUICKLY, CamApsFxTrend.fromResourceName("ic_arrow_double_up"))
        assertEquals(CamApsFxTrend.RISING_QUICKLY, CamApsFxTrend.fromResourceName("trend_up_fast"))
        assertEquals(CamApsFxTrend.RISING, CamApsFxTrend.fromResourceName("ic_arrow_up"))
        assertEquals(CamApsFxTrend.RISING, CamApsFxTrend.fromResourceName("ic_arrow_up_24dp"))
        assertEquals(CamApsFxTrend.RISING_SLIGHTLY, CamApsFxTrend.fromResourceName("arrow_up_45"))
        assertEquals(CamApsFxTrend.RISING_SLIGHTLY, CamApsFxTrend.fromResourceName("arrow_up_right"))
        assertEquals(CamApsFxTrend.STEADY, CamApsFxTrend.fromResourceName("ic_trend_flat"))
        assertEquals(CamApsFxTrend.STEADY, CamApsFxTrend.fromResourceName("arrow_right"))
        assertEquals(CamApsFxTrend.FALLING_SLIGHTLY, CamApsFxTrend.fromResourceName("arrow_down_slight"))
        assertEquals(CamApsFxTrend.FALLING, CamApsFxTrend.fromResourceName("ic_arrow_down"))
        assertEquals(CamApsFxTrend.FALLING_QUICKLY, CamApsFxTrend.fromResourceName("arrow_double_down"))
        assertNull(CamApsFxTrend.fromResourceName("ic_notification"))
    }

    @Test
    fun parsesDescriptions() {
        assertEquals(CamApsFxTrend.RISING_QUICKLY, CamApsFxTrend.fromDescription("Glukose steigt schnell"))
        assertEquals(CamApsFxTrend.RISING_SLIGHTLY, CamApsFxTrend.fromDescription("Glucose rising slowly"))
        assertEquals(CamApsFxTrend.STEADY, CamApsFxTrend.fromDescription("Stabil"))
        assertEquals(CamApsFxTrend.FALLING_SLIGHTLY, CamApsFxTrend.fromDescription("leicht fallend"))
        assertEquals(CamApsFxTrend.FALLING, CamApsFxTrend.fromDescription("Glukose sinkt"))
        assertEquals(CamApsFxTrend.FALLING_QUICKLY, CamApsFxTrend.fromDescription("Falling quickly"))
        assertEquals(CamApsFxTrend.RISING, CamApsFxTrend.fromDescription("↑"))
        assertNull(CamApsFxTrend.fromDescription("CamAPS FX"))
        assertNull(CamApsFxTrend.fromDescription("Sensor glucose"))
    }
}
