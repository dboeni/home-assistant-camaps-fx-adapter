package com.faltenreich.camaps.core.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Locale

class GlucoseRangeTest {

    private val range = TargetRange.DEFAULT

    @Test
    fun `classifies mg per dL with inclusive limits`() {
        val unit = GlucoseUnit.MG_DL
        assertEquals(GlucoseRange.BELOW, range.classify(69f, unit))
        assertEquals(GlucoseRange.IN_RANGE, range.classify(70f, unit))
        assertEquals(GlucoseRange.IN_RANGE, range.classify(120f, unit))
        assertEquals(GlucoseRange.IN_RANGE, range.classify(180f, unit))
        assertEquals(GlucoseRange.ABOVE, range.classify(181f, unit))
    }

    @Test
    fun `classifies mmol per L with limits converted from mg per dL`() {
        val unit = GlucoseUnit.MMOL_L
        assertEquals(3.9f, range.low(unit), 0.05f)
        assertEquals(10.0f, range.high(unit), 0.05f)
        assertEquals(GlucoseRange.BELOW, range.classify(3.8f, unit))
        assertEquals(GlucoseRange.IN_RANGE, range.classify(3.9f, unit))
        assertEquals(GlucoseRange.IN_RANGE, range.classify(10.0f, unit))
        assertEquals(GlucoseRange.ABOVE, range.classify(10.1f, unit))
    }

    @Test
    fun `keeps limits entered in mmol per L`() {
        val unit = GlucoseUnit.MMOL_L
        val custom = requireNotNull(TargetRange.of(4.4f, 7.8f, unit))
        assertEquals("4.4", unit.format(custom.low(unit), Locale.US))
        assertEquals("7.8", unit.format(custom.high(unit), Locale.US))
        assertEquals(GlucoseRange.BELOW, custom.classify(4.3f, unit))
        assertEquals(GlucoseRange.IN_RANGE, custom.classify(4.4f, unit))
        assertEquals(GlucoseRange.IN_RANGE, custom.classify(7.8f, unit))
        assertEquals(GlucoseRange.ABOVE, custom.classify(7.9f, unit))
        // Same limits for readings in mg/dL
        assertEquals(GlucoseRange.IN_RANGE, custom.classify(79f, GlucoseUnit.MG_DL))
        assertEquals(GlucoseRange.BELOW, custom.classify(78f, GlucoseUnit.MG_DL))
    }

    @Test
    fun `rejects invalid limits`() {
        assertNull(TargetRange.of(180f, 70f, GlucoseUnit.MG_DL))
        assertNull(TargetRange.of(100f, 100f, GlucoseUnit.MG_DL))
        assertNull(TargetRange.of(0f, 100f, GlucoseUnit.MG_DL))
    }

    @Test
    fun `parses and formats user input`() {
        assertEquals(3.9f, GlucoseUnit.MMOL_L.parse("3,9")!!, 0.001f)
        assertEquals(3.9f, GlucoseUnit.MMOL_L.parse(" 3.9 ")!!, 0.001f)
        assertNull(GlucoseUnit.MG_DL.parse(""))
        assertNull(GlucoseUnit.MG_DL.parse("abc"))
        assertNull(GlucoseUnit.MG_DL.parse("-5"))
        assertEquals("3,9", GlucoseUnit.MMOL_L.format(3.885f, Locale.GERMANY))
        assertEquals("70", GlucoseUnit.MG_DL.format(70f, Locale.GERMANY))
    }

    @Test
    fun `detects unit from label`() {
        assertEquals(GlucoseUnit.MMOL_L, GlucoseUnit.fromLabel("mmol/L"))
        assertEquals(GlucoseUnit.MG_DL, GlucoseUnit.fromLabel("mg/dL"))
        assertEquals(GlucoseUnit.MG_DL, GlucoseUnit.fromLabel(null))
    }
}
