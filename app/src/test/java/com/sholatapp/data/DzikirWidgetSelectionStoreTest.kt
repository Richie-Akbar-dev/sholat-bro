package com.sholatapp.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DzikirWidgetSelectionStoreTest {

    @Test
    fun `widget selection drops unknown ids without touching valid local dzikir`() {
        val allItems = DzikirData.getAllDzikir()
        val first = allItems.first().id
        val last = allItems.last().id

        val normalized = DzikirWidgetSelectionStore.normalizeIds(
            ids = linkedSetOf("remote-id", last, first),
            allItems = allItems
        )

        assertEquals(linkedSetOf(last, first), normalized)
        assertFalse("remote-id" in normalized)
    }

    @Test
    fun `all bundled dzikir are eligible for multi select widget`() {
        val allItems = DzikirData.getAllDzikir()
        val normalized = DzikirWidgetSelectionStore.normalizeIds(
            ids = allItems.mapTo(linkedSetOf()) { it.id },
            allItems = allItems
        )

        assertEquals(allItems.size, normalized.size)
        assertTrue(normalized.containsAll(allItems.map { it.id }))
    }
}
