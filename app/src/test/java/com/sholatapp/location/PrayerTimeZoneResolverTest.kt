package com.sholatapp.location

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.TimeZone

class PrayerTimeZoneResolverTest {

    @Test
    fun `resolves east java as WIB`() {
        val zone = PrayerTimeZoneResolver.resolve(
            latitude = -8.066,
            longitude = 111.902,
            countryCode = "ID",
            adminArea = "Jawa Timur"
        )

        assertEquals(PrayerTimeZoneResolver.WIB, zone.id)
    }

    @Test
    fun `uses coordinate fallback when country is unavailable`() {
        val zone = PrayerTimeZoneResolver.resolve(
            latitude = -7.2575,
            longitude = 112.7521,
            countryCode = null,
            adminArea = null
        )

        assertEquals(PrayerTimeZoneResolver.WIB, zone.id)
    }

    @Test
    fun `resolves makassar as WITA`() {
        val zone = PrayerTimeZoneResolver.resolve(
            latitude = -5.1477,
            longitude = 119.4327,
            countryCode = "ID",
            adminArea = "Sulawesi Selatan"
        )

        assertEquals(PrayerTimeZoneResolver.WITA, zone.id)
    }

    @Test
    fun `resolves papua as WIT`() {
        val zone = PrayerTimeZoneResolver.resolve(
            latitude = -2.5337,
            longitude = 140.7181,
            countryCode = "ID",
            adminArea = "Papua"
        )

        assertEquals(PrayerTimeZoneResolver.WIT, zone.id)
    }

    @Test
    fun `keeps system fallback outside Indonesia`() {
        val fallback = TimeZone.getTimeZone("UTC")
        val zone = PrayerTimeZoneResolver.resolve(
            latitude = 1.3521,
            longitude = 103.8198,
            countryCode = "SG",
            adminArea = "Singapore",
            fallback = fallback
        )

        assertEquals("UTC", zone.id)
    }
}
