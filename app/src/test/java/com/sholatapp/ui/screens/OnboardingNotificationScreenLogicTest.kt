package com.sholatapp.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OnboardingNotificationScreenLogicTest {

    @Test
    fun `welcome requires a meaningful local display name`() {
        assertFalse(canCompleteWelcome(""))
        assertFalse(canCompleteWelcome("   "))
        assertTrue(canCompleteWelcome("Aisyah"))
        assertTrue(canCompleteWelcome("  Aisyah  "))
    }

    @Test
    fun `notification history labels are neutral and derived from stored types`() {
        assertEquals("Belum ada catatan", notificationHistoryCountLabel(0))
        assertEquals("1 catatan lokal", notificationHistoryCountLabel(1))
        assertEquals("8 catatan lokal", notificationHistoryCountLabel(8))
        assertEquals("Belum ada catatan", notificationHistoryCountLabel(-2))
        assertEquals("Waktu salat", notificationHistoryTypeLabel("prayer"))
        assertEquals("Persiapan", notificationHistoryTypeLabel("prep"))
    }
}
