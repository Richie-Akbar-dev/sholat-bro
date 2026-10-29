package com.sholatapp.calculation

import com.sholatapp.model.PrayerInfo
import com.sholatapp.model.PrayerSchedule
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.*

/**
 * Prayer time calculator using the KEMENAG RI method.
 *
 * The solar-altitude convention used by [getHourAngle] is astronomical:
 * positive values are above the horizon and negative values are below it.
 * Consequently, Fajr, sunrise/sunset, and Isha are supplied as negative
 * altitudes.
 */
object PrayerCalculator {

    // KEMENAG RI parameters. Altitudes are degrees relative to the horizon.
    private const val FAJR_ALTITUDE = -20.0
    private const val ISHA_ALTITUDE = -18.0
    private const val SUNRISE_SUNSET_ALTITUDE = -0.8333
    private const val ASR_FACTOR = 1.0 // Syafi'i: shadow = object + noon shadow

    /**
     * A two-minute ihtiyat is applied to the beginning of each prayer time.
     * Sunrise is moved two minutes earlier because it is the end of the Subuh
     * window, not the beginning of a prayer time.
     */
    private const val IKHTIYAT_MINUTES = 2.0

    // Mecca coordinates for Qibla
    const val KAABA_LAT = 21.4225
    const val KAABA_LNG = 39.8262

    /**
     * Calculate the full daily prayer schedule for a given instant and location.
     *
     * [calendar] represents an instant. Its date is converted into [timeZone]
     * before the schedule is calculated, so an Indonesian location remains on
     * the correct local date even when the device timezone is configured
     * differently.
     */
    fun calculatePrayerTimes(
        calendar: Calendar,
        latitude: Double,
        longitude: Double,
        locationName: String = "",
        timeZone: TimeZone = calendar.timeZone
    ): PrayerSchedule {
        require(latitude in -90.0..90.0) { "Latitude harus berada di antara -90 dan 90" }
        require(longitude in -180.0..180.0) { "Longitude harus berada di antara -180 dan 180" }

        val localCalendar = Calendar.getInstance(timeZone).apply {
            timeInMillis = calendar.timeInMillis
        }
        val julianDay = getJulianDayAtUtcNoon(localCalendar)
        val solar = getSolarParameters(julianDay)

        val latRad = Math.toRadians(latitude)
        val decRad = Math.toRadians(solar.declinationDegrees)
        val timezoneOffsetHours = timeZone.getOffset(localCalendar.timeInMillis) / MILLIS_PER_HOUR

        // Solar noon in local civil time.
        val dhuhrRaw = 12.0 - (longitude / 15.0) - (solar.equationOfTimeMinutes / 60.0) + timezoneOffsetHours

        val sunriseHourAngle = getHourAngle(latRad, decRad, SUNRISE_SUNSET_ALTITUDE)
        val fajrHourAngle = getHourAngle(latRad, decRad, FAJR_ALTITUDE)
        val ishaHourAngle = getHourAngle(latRad, decRad, ISHA_ALTITUDE)
        val asrHourAngle = getAsrHourAngle(latRad, decRad, ASR_FACTOR)

        // Apply ihtiyat after astronomical times are calculated. Sunrise marks
        // the end of Subuh, therefore it is shifted in the opposite direction.
        val fajrTime = dhuhrRaw - fajrHourAngle + IKHTIYAT_MINUTES / 60.0
        val sunriseTime = dhuhrRaw - sunriseHourAngle - IKHTIYAT_MINUTES / 60.0
        val dhuhrTime = dhuhrRaw + IKHTIYAT_MINUTES / 60.0
        val asrTime = dhuhrRaw + asrHourAngle + IKHTIYAT_MINUTES / 60.0
        val maghribTime = dhuhrRaw + sunriseHourAngle + IKHTIYAT_MINUTES / 60.0
        val ishaTime = dhuhrRaw + ishaHourAngle + IKHTIYAT_MINUTES / 60.0

        val dateStr = "${localCalendar.get(Calendar.DAY_OF_MONTH)}/${localCalendar.get(Calendar.MONTH) + 1}/${localCalendar.get(Calendar.YEAR)}"
        val schedule = PrayerSchedule(
            date = dateStr,
            locationName = locationName,
            latitude = latitude,
            longitude = longitude,
            timeZoneId = timeZone.id,
            fajr = decimalToPrayerInfo("Subuh", PrayerInfo.FAJR, fajrTime),
            sunrise = decimalToPrayerInfo("Syuruq", PrayerInfo.SUNRISE, sunriseTime),
            dhuhr = decimalToPrayerInfo("Dzuhur", PrayerInfo.DHUHR, dhuhrTime),
            asr = decimalToPrayerInfo("Ashar", PrayerInfo.ASR, asrTime),
            maghrib = decimalToPrayerInfo("Maghrib", PrayerInfo.MAGHRIB, maghribTime),
            isha = decimalToPrayerInfo("Isya", PrayerInfo.ISHA, ishaTime)
        )

        validateChronologicalOrder(schedule)
        return schedule
    }

    /**
     * Calculate prayer times for consecutive local dates in [timeZone].
     */
    fun calculateMonthlySchedule(
        latitude: Double,
        longitude: Double,
        locationName: String = "",
        days: Int = 30,
        timeZone: TimeZone = TimeZone.getDefault()
    ): List<PrayerSchedule> {
        require(days > 0) { "Jumlah hari harus lebih dari 0" }

        val schedules = mutableListOf<PrayerSchedule>()
        val firstDay = Calendar.getInstance(timeZone)
        for (i in 0 until days) {
            val dayCalendar = (firstDay.clone() as Calendar).apply {
                add(Calendar.DAY_OF_MONTH, i)
            }
            schedules += calculatePrayerTimes(
                calendar = dayCalendar,
                latitude = latitude,
                longitude = longitude,
                locationName = locationName,
                timeZone = timeZone
            )
        }
        return schedules
    }

    /**
     * Calculate the Qibla direction (bearing from location to Mecca) in degrees.
     * Returns 0-360 where 0/360 is North.
     */
    fun calculateQiblaDirection(latitude: Double, longitude: Double): Double {
        val lat1 = Math.toRadians(latitude)
        val lng1 = Math.toRadians(longitude)
        val lat2 = Math.toRadians(KAABA_LAT)
        val lng2 = Math.toRadians(KAABA_LNG)

        val dLng = lng2 - lng1
        val x = sin(dLng) * cos(lat2)
        val y = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLng)

        return (Math.toDegrees(atan2(x, y)) + 360.0) % 360.0
    }

    /**
     * Julian day for the supplied Gregorian local date at 12:00 UTC.
     *
     * Using a fixed instant keeps a day's timetable deterministic and includes
     * the Gregorian-calendar correction that was missing from the old formula.
     */
    private fun getJulianDayAtUtcNoon(calendar: Calendar): Double {
        var year = calendar.get(Calendar.YEAR)
        var month = calendar.get(Calendar.MONTH) + 1
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        if (month <= 2) {
            year -= 1
            month += 12
        }

        val century = floor(year / 100.0)
        val gregorianCorrection = 2.0 - century + floor(century / 4.0)
        return floor(365.25 * (year + 4716)) +
            floor(30.6001 * (month + 1)) +
            day + gregorianCorrection - 1524.0
    }

    private data class SolarParameters(
        val declinationDegrees: Double,
        val equationOfTimeMinutes: Double
    )

    /**
     * Apparent solar parameters calculated from a Julian day using Meeus terms.
     */
    private fun getSolarParameters(julianDay: Double): SolarParameters {
        val centuries = (julianDay - 2451545.0) / 36525.0
        val geometricMeanLongitude = normalizeDegrees(
            280.46646 + centuries * (36000.76983 + 0.0003032 * centuries)
        )
        val geometricMeanAnomaly = 357.52911 + centuries * (35999.05029 - 0.0001537 * centuries)
        val anomalyRad = Math.toRadians(geometricMeanAnomaly)
        val equationOfCenter = sin(anomalyRad) * (1.914602 - centuries * (0.004817 + 0.000014 * centuries)) +
            sin(2.0 * anomalyRad) * (0.019993 - 0.000101 * centuries) +
            sin(3.0 * anomalyRad) * 0.000289
        val sunTrueLongitude = geometricMeanLongitude + equationOfCenter
        val omega = 125.04 - 1934.136 * centuries
        val apparentLongitude = sunTrueLongitude - 0.00569 - 0.00478 * sin(Math.toRadians(omega))

        val meanObliquity = 23.0 + (26.0 + (
            21.448 - centuries * (46.815 + centuries * (0.00059 - centuries * 0.001813))
            ) / 60.0) / 60.0
        val obliquityCorrection = meanObliquity + 0.00256 * cos(Math.toRadians(omega))
        val obliquityRad = Math.toRadians(obliquityCorrection)
        val apparentLongitudeRad = Math.toRadians(apparentLongitude)
        val declination = Math.toDegrees(
            asin(sin(obliquityRad) * sin(apparentLongitudeRad))
        )

        // Deriving the equation of time from apparent right ascension avoids
        // the one-to-two-minute drift produced by the earlier compact form in
        // Indonesian locations. The extra nutation term follows the Meeus
        // solar-transit calculation used by established prayer-time engines.
        val rightAscension = normalizeDegrees(Math.toDegrees(
            atan2(
                cos(obliquityRad) * sin(apparentLongitudeRad),
                cos(apparentLongitudeRad)
            )
        ))
        val lunarMeanLongitude = normalizeDegrees(218.3165 + 481267.8813 * centuries)
        val ascendingNode = normalizeDegrees(
            125.04452 - 1934.136261 * centuries +
                0.0020708 * centuries * centuries +
                centuries * centuries * centuries / 450000.0
        )
        val nutationLongitude =
            -17.2 / 3600.0 * sin(Math.toRadians(ascendingNode)) -
                1.32 / 3600.0 * sin(Math.toRadians(2.0 * geometricMeanLongitude)) -
                0.23 / 3600.0 * sin(Math.toRadians(2.0 * lunarMeanLongitude)) +
                0.21 / 3600.0 * sin(Math.toRadians(2.0 * ascendingNode))
        val equationOfTimeDegrees = signedDegrees(
            geometricMeanLongitude - 0.0057183 - rightAscension +
                nutationLongitude * cos(obliquityRad)
        )

        return SolarParameters(
            declinationDegrees = declination,
            equationOfTimeMinutes = 4.0 * equationOfTimeDegrees
        )
    }

    /**
     * Returns the hour angle in decimal hours for a solar altitude.
     */
    private fun getHourAngle(
        latRad: Double,
        decRad: Double,
        altitudeDegrees: Double
    ): Double {
        val altitudeRad = Math.toRadians(altitudeDegrees)
        val cosHourAngle =
            (sin(altitudeRad) - sin(latRad) * sin(decRad)) / (cos(latRad) * cos(decRad))

        require(cosHourAngle in -1.0..1.0) {
            "Matahari tidak mencapai ketinggian yang diperlukan di lokasi dan tanggal ini"
        }
        return Math.toDegrees(acos(cosHourAngle)) / 15.0
    }

    /**
     * Calculate Ashar's hour angle for the Syafi'i shadow factor.
     */
    private fun getAsrHourAngle(
        latRad: Double,
        decRad: Double,
        factor: Double
    ): Double {
        // At solar noon, the zenith angle is |latitude - declination|.
        val zenithAngle = abs(latRad - decRad)
        // Shadow length = tan(zenith), equivalently cot(altitude).
        val noonShadow = tan(zenithAngle)
        val asrShadow = noonShadow + factor
        val asrAltitude = Math.toDegrees(atan(1.0 / asrShadow))
        return getHourAngle(latRad, decRad, asrAltitude)
    }

    private fun validateChronologicalOrder(schedule: PrayerSchedule) {
        val times = schedule.allTimes.map { it.totalSeconds }
        require(times.zipWithNext().all { (earlier, later) -> earlier < later }) {
            "Urutan waktu salat tidak valid untuk ${schedule.locationName.ifBlank { "lokasi ini" }}"
        }
    }

    /**
     * The app presents and schedules prayer times at minute resolution. Snap
     * once here so the visible time, Widget countdown boundary, and alarm all
     * agree; retaining seconds while AlarmManager discarded them could trigger
     * a prayer notification nearly one minute too early.
     */
    private fun decimalToPrayerInfo(
        displayName: String,
        nameKey: String,
        decimalHours: Double
    ): PrayerInfo {
        val normalized = ((decimalHours % 24.0) + 24.0) % 24.0
        val totalMinutes = (normalized * 60.0).roundToInt() % MINUTES_PER_DAY
        return PrayerInfo(
            name = displayName,
            nameKey = nameKey,
            hour = totalMinutes / 60,
            minute = totalMinutes % 60,
            second = 0.0
        )
    }

    private fun normalizeDegrees(value: Double): Double = ((value % 360.0) + 360.0) % 360.0

    /** Normalizes an angle around zero for an equation-of-time correction. */
    private fun signedDegrees(value: Double): Double {
        val normalized = normalizeDegrees(value)
        return if (normalized > 180.0) normalized - 360.0 else normalized
    }

    private const val MILLIS_PER_HOUR = 3_600_000.0
    private const val MINUTES_PER_DAY = 1_440
}
