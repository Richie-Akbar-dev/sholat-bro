package com.sholatapp.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sholatapp.alarm.AlarmScheduler
import com.sholatapp.azan.AzanPlayer
import com.sholatapp.calculation.PrayerCalculator
import com.sholatapp.location.LocationHelper
import com.sholatapp.location.LocationResult
import com.sholatapp.location.PrayerLocation
import com.sholatapp.location.PrayerLocationStore
import com.sholatapp.model.PrayerSchedule
import com.sholatapp.notification.NotificationHelper
import com.sholatapp.widget.PrayerWidgetReceiver
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

data class UiState(
    val isLoading: Boolean = true,
    val locationAddress: String = "Mendeteksi lokasi...",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val prayerSchedule: PrayerSchedule? = null,
    val monthlySchedule: List<PrayerSchedule> = emptyList(),
    val countdownSeconds: Int = 0,
    val isAlarmEnabled: Boolean = true,
    val isPrepAlarmEnabled: Boolean = true,
    val showMonthlyView: Boolean = false,
    val errorMessage: String? = null,
    val isAzanDownloaded: Boolean = false,
    val isDownloadingAzan: Boolean = false,
    val checkedPrayers: Set<String> = emptySet(),
    val currentTimeStr: String = "",
    val isDndEnabled: Boolean = false,
    val timeZoneId: String = TimeZone.getDefault().id,
    val detectedTimeZoneId: String = TimeZone.getDefault().id,
    val isTimeZoneOverridden: Boolean = false,
    val locationUpdatedAtMillis: Long = 0L,
    val locationAccuracyMeters: Float? = null
)

class PrayerViewModel(application: Application) : AndroidViewModel(application) {

    private val locationHelper = LocationHelper(application)
    private val alarmScheduler = AlarmScheduler(application)
    private val prefs = PrayerLocationStore.preferences(application)
    private val checklistPrefs = application.getSharedPreferences("sholat_checklist", Context.MODE_PRIVATE)

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private var currentLocation: PrayerLocation? = null

    init {
        NotificationHelper(application).createNotificationChannel()

        val alarmEnabled = prefs.getBoolean("alarm_enabled", true)
        val prepAlarmEnabled = prefs.getBoolean("prep_alarm_enabled", true)
        val dndEnabled = prefs.getBoolean("dnd_enabled", false)
        _uiState.update {
            it.copy(
                isAlarmEnabled = alarmEnabled,
                isPrepAlarmEnabled = prepAlarmEnabled,
                isDndEnabled = dndEnabled
            )
        }

        currentLocation = PrayerLocationStore.loadLocation(application)
        currentLocation?.let { location -> calculateAndUpdate(location) }
        loadCheckedPrayers()

        // A cached location gives an immediate timetable, then GPS refreshes it.
        detectLocation()

        val azanPlayer = AzanPlayer(application)
        _uiState.update { it.copy(isAzanDownloaded = azanPlayer.isAzanAvailable()) }
        startClock()
    }

    /** Load checked prayers using the prayer location's local calendar date. */
    private fun loadCheckedPrayers() {
        val today = currentDateKey()
        val checked = checklistPrefs.getStringSet("${today}_checked", emptySet()) ?: emptySet()
        _uiState.update { it.copy(checkedPrayers = checked.toSet()) }
    }

    /** Mark a prayer as checked for the current date at the prayer location. */
    fun checkPrayer(nameKey: String) {
        val today = currentDateKey()
        val current = checklistPrefs.getStringSet("${today}_checked", emptySet())
            ?.toMutableSet() ?: mutableSetOf()
        current.add(nameKey)
        checklistPrefs.edit().putStringSet("${today}_checked", current).apply()
        _uiState.update { it.copy(checkedPrayers = current.toSet()) }
    }

    /** Refreshes GPS/network location and recalculates schedules, alarms and widget. */
    fun detectLocation() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            when (val result = locationHelper.getCurrentLocation()) {
                is LocationResult.Success -> {
                    PrayerLocationStore.saveLocation(
                        context = getApplication(),
                        latitude = result.latitude,
                        longitude = result.longitude,
                        address = result.address,
                        detectedTimeZoneId = result.timeZoneId
                    )
                    val location = PrayerLocationStore.loadLocation(getApplication())
                    if (location == null) {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                errorMessage = "Lokasi yang diterima tidak valid"
                            )
                        }
                        return@launch
                    }
                    currentLocation = location
                    calculateAndUpdate(
                        location = location,
                        accuracyMeters = result.accuracyMeters,
                        isLastKnownLocation = result.isLastKnown
                    )
                    loadCheckedPrayers()
                }

                is LocationResult.Error -> {
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = result.message)
                    }
                }
            }
        }
    }

    /**
     * Applies or clears a manual WIB/WITA/WIT selection. Automatic mode remains
     * the default and uses the timezone detected from the saved location.
     */
    fun setTimeZoneOverride(timeZoneId: String?) {
        PrayerLocationStore.setTimeZoneOverride(getApplication(), timeZoneId)
        val location = PrayerLocationStore.loadLocation(getApplication())
        currentLocation = location
        if (location != null) {
            calculateAndUpdate(location)
            loadCheckedPrayers()
        } else {
            _uiState.update {
                it.copy(
                    timeZoneId = timeZoneId ?: TimeZone.getDefault().id,
                    isTimeZoneOverridden = timeZoneId != null
                )
            }
            PrayerWidgetReceiver.updateAllWidgets(getApplication())
        }
    }

    /** Calculates schedules from one shared location source. */
    private fun calculateAndUpdate(
        location: PrayerLocation,
        accuracyMeters: Float? = null,
        isLastKnownLocation: Boolean = false
    ) {
        try {
            val now = Calendar.getInstance()
            val schedule = PrayerCalculator.calculatePrayerTimes(
                calendar = now,
                latitude = location.latitude,
                longitude = location.longitude,
                locationName = location.address,
                timeZone = location.timeZone
            )
            val monthly = PrayerCalculator.calculateMonthlySchedule(
                latitude = location.latitude,
                longitude = location.longitude,
                locationName = location.address,
                days = 30,
                timeZone = location.timeZone
            )

            _uiState.update {
                it.copy(
                    prayerSchedule = schedule,
                    monthlySchedule = monthly,
                    locationAddress = location.address.ifBlank {
                        String.format(Locale.US, "%.4f, %.4f", location.latitude, location.longitude)
                    },
                    latitude = location.latitude,
                    longitude = location.longitude,
                    timeZoneId = location.timeZoneId,
                    detectedTimeZoneId = location.detectedTimeZoneId,
                    isTimeZoneOverridden = location.isTimeZoneOverridden,
                    locationUpdatedAtMillis = location.updatedAtMillis,
                    locationAccuracyMeters = accuracyMeters,
                    isLoading = false,
                    errorMessage = if (isLastKnownLocation) {
                        "Menggunakan lokasi terakhir yang masih baru. Perbarui GPS bila Anda berpindah wilayah."
                    } else {
                        null
                    }
                )
            }

            if (_uiState.value.isAlarmEnabled) {
                alarmScheduler.schedulePrayerAlarms(schedule)
            }
            PrayerWidgetReceiver.updateAllWidgets(getApplication())
        } catch (exception: IllegalArgumentException) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    errorMessage = exception.message ?: "Jadwal salat tidak dapat dihitung untuk lokasi ini"
                )
            }
        }
    }

    /** Updates the clock and countdown in the timezone of the prayer schedule. */
    private fun startClock() {
        viewModelScope.launch {
            while (true) {
                val schedule = _uiState.value.prayerSchedule
                val calendar = schedule?.currentCalendar() ?: Calendar.getInstance()
                val timeStr = String.format(
                    Locale.getDefault(),
                    "%02d:%02d",
                    calendar.get(Calendar.HOUR_OF_DAY),
                    calendar.get(Calendar.MINUTE)
                )
                val seconds = schedule?.getSecondsToNextPrayer() ?: 0
                _uiState.update { it.copy(currentTimeStr = timeStr, countdownSeconds = seconds) }
                delay(1000)
            }
        }
    }

    fun toggleAlarm(enabled: Boolean) {
        _uiState.update { it.copy(isAlarmEnabled = enabled) }
        prefs.edit().putBoolean("alarm_enabled", enabled).apply()

        if (enabled) {
            _uiState.value.prayerSchedule?.let(alarmScheduler::schedulePrayerAlarms)
        } else {
            alarmScheduler.cancelAllAlarms()
        }
    }

    fun togglePrepAlarm(enabled: Boolean) {
        _uiState.update { it.copy(isPrepAlarmEnabled = enabled) }
        prefs.edit().putBoolean("prep_alarm_enabled", enabled).apply()

        if (_uiState.value.isAlarmEnabled) {
            _uiState.value.prayerSchedule?.let(alarmScheduler::schedulePrayerAlarms)
        }
    }

    fun toggleDnd(enabled: Boolean) {
        _uiState.update { it.copy(isDndEnabled = enabled) }
        prefs.edit().putBoolean("dnd_enabled", enabled).apply()
    }

    fun toggleMonthlyView(show: Boolean) {
        _uiState.update { it.copy(showMonthlyView = show) }
    }

    fun checkAzanAvailability() {
        val azanPlayer = AzanPlayer(getApplication())
        _uiState.update { it.copy(isAzanDownloaded = azanPlayer.isAzanAvailable()) }
    }

    private fun currentDateKey(): String {
        return _uiState.value.prayerSchedule?.currentDateKey()
            ?: currentLocation?.let { location ->
                val calendar = Calendar.getInstance(location.timeZone)
                String.format(
                    Locale.US,
                    "%04d%02d%02d",
                    calendar.get(Calendar.YEAR),
                    calendar.get(Calendar.MONTH) + 1,
                    calendar.get(Calendar.DAY_OF_MONTH)
                )
            }
            ?: run {
                val calendar = Calendar.getInstance()
                String.format(
                    Locale.US,
                    "%04d%02d%02d",
                    calendar.get(Calendar.YEAR),
                    calendar.get(Calendar.MONTH) + 1,
                    calendar.get(Calendar.DAY_OF_MONTH)
                )
            }
    }
}
