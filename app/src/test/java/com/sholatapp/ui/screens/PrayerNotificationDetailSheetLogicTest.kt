package com.sholatapp.ui.screens

import com.sholatapp.notification.NotificationHistoryItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PrayerNotificationDetailSheetLogicTest {

    @Test
    fun `legacy history row derives Ashar and scheduled time from local copy`() {
        val detail = prayerNotificationDetailFromHistory(
            NotificationHistoryItem(
                id = 1L,
                timestampMillis = 0L,
                title = "Waktunya Ashar!",
                message = "Sudah masuk waktu Ashar pukul 14:52. Segera laksanakan sholat.",
                type = "prayer"
            )
        )

        assertEquals("Ashar", detail.prayerName)
        assertEquals("14:52", detail.prayerTime)
        assertEquals("Waktu Salat Ashar Telah Tiba", prayerDetailTitle(detail))
    }

    @Test
    fun `Subuh and Ashar use verified two cool times reference`() {
        val fadhilah = prayerFadhilahFor("Ashar")

        assertTrue(fadhilah.reference.contains("Bukhari no. 574"))
        assertTrue(fadhilah.reference.contains("Muslim no. 635"))
        assertTrue(fadhilah.translation.contains("Subuh dan Ashar"))
    }

    @Test
    fun `other prayer times use a general congregation reference without mislabeling it`() {
        val fadhilah = prayerFadhilahFor("Maghrib")

        assertTrue(fadhilah.reference.contains("Bukhari no. 645"))
        assertTrue(fadhilah.title.contains("Berjamaah"))
        assertTrue(!fadhilah.translation.contains("Subuh dan Ashar"))
    }

    @Test
    fun `preparation detail keeps journal-safe motivation copy`() {
        val detail = PrayerNotificationDetail(
            prayerName = "Maghrib",
            prayerTime = "17:25",
            title = "Bangun! Maghrib dalam 20 menit",
            type = "prep",
            timestampMillis = 1L
        )

        assertEquals("Persiapan Salat Maghrib", prayerDetailTitle(detail))
        assertTrue(prayerMotivation(detail).contains("17:25"))
    }
}
