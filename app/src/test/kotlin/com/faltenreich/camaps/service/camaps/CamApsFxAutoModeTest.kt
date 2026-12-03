package com.faltenreich.camaps.service.camaps

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CamApsFxAutoModeTest {

    @Test
    fun parsesStatusTexts() {
        assertEquals(CamApsFxAutoMode.ON, CamApsFxAutoMode.fromText("An"))
        assertEquals(CamApsFxAutoMode.OFF, CamApsFxAutoMode.fromText("Aus"))
        assertEquals(CamApsFxAutoMode.STOPPING, CamApsFxAutoMode.fromText("Stoppen"))
        assertEquals(CamApsFxAutoMode.STARTING, CamApsFxAutoMode.fromText(" Starten "))
        assertEquals(CamApsFxAutoMode.ON, CamApsFxAutoMode.fromText("On"))
        assertNull(CamApsFxAutoMode.fromText("mg/dL"))
        assertNull(CamApsFxAutoMode.fromText("Ansicht"))
    }

    @Test
    fun usesGermanStates() {
        assertEquals(
            listOf("an", "aus", "stoppen", "starten"),
            CamApsFxAutoMode.entries.map { it.state },
        )
    }
}
