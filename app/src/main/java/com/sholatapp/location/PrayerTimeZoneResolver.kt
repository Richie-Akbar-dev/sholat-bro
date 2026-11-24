package com.sholatapp.location

import java.util.Locale
import java.util.TimeZone

/**
 * Resolves an Indonesian prayer location to a civil timezone.
 *
 * Android does not expose a public offline API that maps arbitrary coordinates
 * to an IANA timezone. For this Indonesia-focused app we first use the
 * reverse-geocoded province, then use a geographic fallback. Users can always
 * override the resolved value from Settings.
 */
object PrayerTimeZoneResolver {
    const val WIB = "Asia/Jakarta"
    const val WITA = "Asia/Makassar"
    const val WIT = "Asia/Jayapura"

    val supportedTimeZoneIds: Set<String> = setOf(WIB, WITA, WIT)

    fun resolve(
        latitude: Double,
        longitude: Double,
        countryCode: String? = null,
        adminArea: String? = null,
        fallback: TimeZone = TimeZone.getDefault()
    ): TimeZone {
        val province = adminArea.orEmpty().lowercase(Locale.ROOT)
        // A country returned by Geocoder is more precise than the deliberately
        // broad coordinate box, which otherwise includes neighbouring countries.
        val isIndonesia = if (countryCode.isNullOrBlank()) {
            latitude in -12.0..8.5 && longitude in 94.0..142.5
        } else {
            countryCode.equals("ID", ignoreCase = true)
        }

        if (!isIndonesia) return fallback

        val timeZoneId = when {
            province.containsAny(WIT_PROVINCE_TERMS) -> WIT
            province.containsAny(WITA_PROVINCE_TERMS) -> WITA
            province.containsAny(WIB_PROVINCE_TERMS) -> WIB
            // Fallback used only when a province is unavailable from Geocoder.
            longitude >= 129.0 -> WIT
            longitude >= 115.0 -> WITA
            else -> WIB
        }
        return TimeZone.getTimeZone(timeZoneId)
    }

    fun isSupported(timeZoneId: String?): Boolean =
        timeZoneId != null && timeZoneId in supportedTimeZoneIds

    fun label(timeZoneId: String): String = when (timeZoneId) {
        WIB -> "WIB (Asia/Jakarta)"
        WITA -> "WITA (Asia/Makassar)"
        WIT -> "WIT (Asia/Jayapura)"
        else -> timeZoneId
    }

    private fun String.containsAny(terms: List<String>): Boolean = terms.any(::contains)

    private val WIB_PROVINCE_TERMS = listOf(
        "aceh",
        "sumatera",
        "sumatra",
        "riau",
        "jambi",
        "bengkulu",
        "lampung",
        "bangka",
        "belitung",
        "kepulauan riau",
        "jakarta",
        "banten",
        "jawa barat",
        "west java",
        "jawa tengah",
        "central java",
        "jawa timur",
        "east java",
        "yogyakarta",
        "kalimantan barat",
        "west kalimantan",
        "kalimantan tengah",
        "central kalimantan"
    )

    private val WITA_PROVINCE_TERMS = listOf(
        "bali",
        "nusa tenggara",
        "kalimantan selatan",
        "south kalimantan",
        "kalimantan timur",
        "east kalimantan",
        "kalimantan utara",
        "north kalimantan",
        "sulawesi",
        "gorontalo"
    )

    private val WIT_PROVINCE_TERMS = listOf(
        "maluku",
        "moluccas",
        "papua"
    )
}
