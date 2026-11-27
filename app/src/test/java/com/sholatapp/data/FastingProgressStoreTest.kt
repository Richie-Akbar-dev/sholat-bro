package com.sholatapp.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FastingProgressStoreTest {

    @Test
    fun `explicit fasting toggle adds only the chosen local date`() {
        val original = setOf("20261005")

        val updated = FastingProgressStore.updatedDates(
            dates = original,
            dateKey = "20261006",
            isFasting = true
        )

        assertEquals(setOf("20261005", "20261006"), updated)
        assertTrue("20261005" in updated)
        assertTrue("20261006" in updated)
    }

    @Test
    fun `explicit uncheck removes only the chosen date and preserves history`() {
        val original = setOf("20261005", "20261006", "20261007")

        val updated = FastingProgressStore.updatedDates(
            dates = original,
            dateKey = "20261006",
            isFasting = false
        )

        assertFalse("20261006" in updated)
        assertEquals(setOf("20261005", "20261007"), updated)
    }
}
