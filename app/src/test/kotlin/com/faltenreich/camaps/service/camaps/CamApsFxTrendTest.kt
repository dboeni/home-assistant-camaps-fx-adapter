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

    @Test
    fun parsesVectorPathsOfCamApsFxIcons() {
        val circle = "M255.5,256.5m-236,0a236,236 0,1 1,472 0a236,236 0,1 1,-472 0"
        assertEquals(
            CamApsFxTrend.STEADY,
            CamApsFxTrend.fromVectorPaths(
                listOf(circle, "M254.5,155.5l-18,18l71.1,71.3H152.5v25.5h155.2l-71.1,71.3l18,18l102,-102L254.5,155.5z"),
            ),
        )
        assertEquals(
            CamApsFxTrend.RISING_QUICKLY,
            CamApsFxTrend.fromVectorPaths(
                listOf(
                    circle,
                    "M153.5,293l18,18 71.3,-71.2V395h25.5V239.8L339.5,311l18,-18 -102,-102Z",
                    "M153.5,219l18,18 84,-83.9L339.5,237l18,-18 -102,-102Z",
                ),
            ),
        )
        assertEquals(
            CamApsFxTrend.FALLING_SLIGHTLY,
            CamApsFxTrend.fromVectorPaths(
                listOf(circle, "M326.2,184.4h-25.4l-0.1,100.7L191,175.4l-18,18l109.7,109.7L182,303.2v25.4h144.2V184.4z"),
            ),
        )
        // Unknown shapes and contradicting arrows are not recognized
        assertNull(CamApsFxTrend.fromVectorPaths(listOf(circle)))
        assertNull(CamApsFxTrend.fromVectorPaths(emptyList()))
        assertNull(
            CamApsFxTrend.fromVectorPaths(
                listOf(
                    "M154.5,257.5l18,18l71.3,-71.1v155.2h25.5V204.3l71.3,71.1l18,-18l-102,-102L154.5,257.5z",
                    "M356.5,255.5l-18,-18l-71.3,71.1V153.5h-25.5v155.2l-71.3,-71.1l-18,18l102,102L356.5,255.5z",
                ),
            ),
        )
    }
}
