package com.sholatapp.data

import com.sholatapp.model.DzikirCategory
import com.sholatapp.model.DzikirItem
import org.junit.Assert.assertEquals
import org.junit.Test

class DzikirDailyProgressTest {

    @Test
    fun `one tap advances daily percentage before a dzikir card is complete`() {
        val items = listOf(item(id = "tasbih", target = 3), item(id = "tahlil", target = 5))

        val beforeTap = calculateDzikirDailyProgress(items, emptyMap())
        val afterTap = calculateDzikirDailyProgress(items, mapOf("tasbih" to 1))

        assertEquals(0, beforeTap.completedItems)
        assertEquals(0f, beforeTap.fraction, 0.0001f)
        assertEquals(0, afterTap.completedItems)
        assertEquals(1, afterTap.completedRepetitions)
        assertEquals(8, afterTap.targetRepetitions)
        assertEquals(0.125f, afterTap.fraction, 0.0001f)
        assertEquals("12,5%", dzikirDailyProgressLabel(afterTap.fraction))
        assertEquals("0,1%", dzikirDailyProgressLabel(1f / 679f))
    }

    @Test
    fun `daily summary clamps invalid stored counts to protect the progress total`() {
        val items = listOf(item(id = "tasbih", target = 3), item(id = "tahlil", target = 5))

        val progress = calculateDzikirDailyProgress(
            items = items,
            counts = mapOf("tasbih" to 99, "tahlil" to -3)
        )

        assertEquals(1, progress.completedItems)
        assertEquals(2, progress.totalItems)
        assertEquals(3, progress.completedRepetitions)
        assertEquals(8, progress.targetRepetitions)
        assertEquals(0.375f, progress.fraction, 0.0001f)
    }

    private fun item(id: String, target: Int) = DzikirItem(
        id = id,
        arabic = id,
        latin = id,
        translation = id,
        targetCount = target,
        category = DzikirCategory.PAGI
    )
}
