package com.sholatapp.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TasbihCounterTest {

    @Test
    fun `counter advances through 999 then automatically restarts at one`() {
        assertEquals(2, nextTasbihCount(1))
        assertEquals(999, nextTasbihCount(998))
        assertEquals(1, nextTasbihCount(999))
        assertEquals(1, nextTasbihCount(0))
        assertEquals(1, nextTasbihCount(1_000))
    }

    @Test
    fun `segments rotate every 33 counts and repeat after three rounds`() {
        assertEquals(0, tasbihSegmentIndexForCount(1))
        assertEquals(0, tasbihSegmentIndexForCount(33))
        assertEquals(1, tasbihSegmentIndexForCount(34))
        assertEquals(1, tasbihSegmentIndexForCount(66))
        assertEquals(2, tasbihSegmentIndexForCount(67))
        assertEquals(2, tasbihSegmentIndexForCount(99))
        assertEquals(0, tasbihSegmentIndexForCount(100))
        assertEquals(0, tasbihSegmentIndexForCount(999))
        assertEquals("Allāhu akbar", tasbihSegmentForCount(67).label)
    }

    @Test
    fun `segment selection and tab storage are normalized locally`() {
        assertEquals(1, tasbihSegmentStartCount(0))
        assertEquals(34, tasbihSegmentStartCount(1))
        assertEquals(67, tasbihSegmentStartCount(2))
        assertEquals(1, tasbihSegmentStartCount(3))
        assertEquals(TasbihTab.ARAB, TasbihTab.fromStorageValue("arab"))
        assertEquals(TasbihTab.TRANSLITERASI, TasbihTab.fromStorageValue("unknown"))
        assertEquals(1, normalizeTasbihCount(-1))
        assertEquals(999, normalizeTasbihCount(999))
    }

    @Test
    fun `round completion follows each 33 count boundary`() {
        assertTrue(isTasbihRoundComplete(33))
        assertTrue(isTasbihRoundComplete(990))
        // 999 is the counter cap, while the independent 33-count rhythm
        // completes at 990 before its final partial cycle restarts at 1.
        assertFalse(isTasbihRoundComplete(999))
        assertFalse(isTasbihRoundComplete(32))
        assertFalse(isTasbihRoundComplete(1))
        assertFalse(isTasbihRoundComplete(1_000))
    }
}
