package com.sholatapp.viewmodel

import android.app.Application
import android.content.SharedPreferences
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sholatapp.alarm.AlarmScheduler
import com.sholatapp.alarm.PrayerAlarmReceiver
import com.sholatapp.azan.AzanPlayer
import com.sholatapp.calculation.PrayerCalculationMethod
import com.sholatapp.calculation.PrayerCalculationPreferences
import com.sholatapp.calculation.PrayerCalculator
import com.sholatapp.data.LatestMutationGate
import com.sholatapp.data.PrayerChecklistStore
import com.sholatapp.data.PrayerCompletionPolicy
import com.sholatapp.dnd.DndHelper
import com.sholatapp.location.LocationHelper
import com.sholatapp.location.LocationResult
import com.sholatapp.location.PrayerLocation
import com.sholatapp.location.PrayerLocationStore
import com.sholatapp.model.PrayerSchedule
import com.sholatapp.notification.NotificationHelper
import com.sholatapp.widget.DzikirWidgetReceiver
import com.sholatapp.widget.PrayerWidgetReceiver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.atomic.AtomicLong

data class UiState(
    val isLoading: Boolean = true,
    val locationAddress: String = "Mendeteksi lokasi...",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val isLocationAvailable: Boolean = false,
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
    val calculationMethod: PrayerCalculationMethod = PrayerCalculationMethod.KEMENAG_RI,
    val timeZoneId: String = TimeZone.getDefault().id,
    val detectedTimeZoneId: String = TimeZone.getDefault().id,
    val isTimeZoneOverridden: Boolean = false,
    val locationUpdatedAtMillis: Long = 0L,
    val locationAccuracyMeters: Float? = null
)

class PrayerViewModel(application: Application) : AndroidViewModel(application) {

    private val locationHelper = LocationHelper(application)
    private val alarmScheduler = AlarmScheduler(application)
    private val prefs by lazy { PrayerLocationStore.preferences(application) }
    private var checklistPreferences: SharedPreferences? = null
    private val checklistListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        // A checklist toggle may arrive from the external Widget while the app
        // remains alive. Reflect its shared source without waiting for resume.
        loadCheckedPrayers()
    }

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()
    private val latestChecklistLoadToken = AtomicLong(0L)
    private val checklistWriteTokens = LatestMutationGate()
    private val checklistWriteMutex = Mutex()

    private var currentLocation: PrayerLocation? = null

    private data class PrayerStartupSnapshot(
        val alarmEnabled: Boolean,
        val prepAlarmEnabled: Boolean,
        val dndEnabled: Boolean,
        val calculationMethod: PrayerCalculationMethod,
        val location: PrayerLocation?,
        val isAzanAvailable: Boolean
    )

    init {
        viewModelScope.launch(Dispatchers.IO) {
            NotificationHelper(application).createNotificationChannel()
        }

        // Preference-backed startup state, cached location, and custom-azan
        // file checks are all local I/O. Build one snapshot before publishing
        // it to the UI rather than reading any of them during construction.
        viewModelScope.launch {
            val observedChecklistPreferences = withContext(Dispatchers.IO) {
                application.getSharedPreferences(
                    "sholat_checklist",
                    android.content.Context.MODE_PRIVATE
                )
            }
            checklistPreferences = observedChecklistPreferences
            observedChecklistPreferences.registerOnSharedPreferenceChangeListener(checklistListener)

            val startup = withContext(Dispatchers.IO) {
                PrayerStartupSnapshot(
                    alarmEnabled = prefs.getBoolean("alarm_enabled", true),
                    prepAlarmEnabled = prefs.getBoolean("prep_alarm_enabled", true),
                    dndEnabled = prefs.getBoolean("dnd_enabled", false),
                    calculationMethod = PrayerCalculationPreferences.get(application),
                    location = PrayerLocationStore.loadLocation(application),
                    isAzanAvailable = AzanPlayer(application).isAzanAvailable()
                )
            }
            _uiState.update {
                it.copy(
                    isAlarmEnabled = startup.alarmEnabled,
                    isPrepAlarmEnabled = startup.prepAlarmEnabled,
                    isDndEnabled = startup.dndEnabled,
                    calculationMethod = startup.calculationMethod,
                    isAzanDownloaded = startup.isAzanAvailable
                )
            }

            currentLocation = startup.location
            startup.location?.let { location -> calculateAndUpdate(location) }
                ?: withContext(Dispatchers.IO) {
                    alarmScheduler.scheduleMidnightWidgetRefresh(TimeZone.getDefault().id)
                }
            loadCheckedPrayers()

            // A cached location gives an immediate timetable, then GPS refreshes it.
            detectLocation()
        }
        startClock()
    }

    /** Load checked prayers from the date-and-prayer-keyed source shared with the Widget. */
    private fun loadCheckedPrayers() {
        val today = currentDateKey()
        val loadToken = latestChecklistLoadToken.incrementAndGet()
        viewModelScope.launch {
            val checked = withContext(Dispatchers.IO) {
                PrayerChecklistStore.checkedPrayerKeys(getApplication(), today)
            }
            // Do not publish yesterday's result, or a superseded preference
            // read, when a Widget/user action races with this load.
            if (loadToken == latestChecklistLoadToken.get() && today == currentDateKey()) {
                _uiState.update { it.copy(checkedPrayers = checked) }
            }
        }
    }

    /** Reloads Widget changes when the activity returns to the foreground. */
    fun refreshChecklist() = loadCheckedPrayers()

    /**
     * Redraws every installed local Widget away from the UI dispatcher. The
     * Salat provider recalculates prayer data and renders clock bitmaps, while
     * the Dzikir provider re-reads its independently selected local list.
     */
    fun refreshWidgets() {
        viewModelScope.launch(Dispatchers.IO) {
            val appContext = getApplication<Application>()
            PrayerWidgetReceiver.updateAllWidgets(appContext)
            DzikirWidgetReceiver.updateAllWidgets(appContext)
        }
    }

    /**
     * Marks a prayer only after its scheduled start time on the current local
     * prayer date. This is the authoritative guard used by every app surface.
     */
    fun checkPrayer(nameKey: String) {
        val schedule = _uiState.value.prayerSchedule ?: return
        val today = schedule.currentDateKey()
        if (!PrayerCompletionPolicy.canMark(schedule, today, nameKey)) return
        persistChecklistIntent(today, nameKey, shouldBeChecked = true)
    }

    /** Lets a user correct a completion accidentally marked today. */
    fun uncheckPrayer(nameKey: String) {
        val schedule = _uiState.value.prayerSchedule ?: return
        val today = schedule.currentDateKey()
        if (!PrayerCompletionPolicy.canUnmark(schedule, today, nameKey)) return
        persistChecklistIntent(today, nameKey, shouldBeChecked = false)
    }

    /**
     * Publishes a checkbox intention immediately, then writes it serially on
     * IO. A newer tap invalidates an older queued write so a rapid check/uncheck
     * gesture cannot leave SharedPreferences behind the visible state.
     */
    private fun persistChecklistIntent(
        dateKey: String,
        prayerKey: String,
        shouldBeChecked: Boolean
    ) {
        val mutationKey = "$dateKey:$prayerKey"
        val writeToken = checklistWriteTokens.issue(mutationKey)
        _uiState.update { state ->
            state.copy(
                checkedPrayers = if (shouldBeChecked) {
                    state.checkedPrayers + prayerKey
                } else {
                    state.checkedPrayers - prayerKey
                }
            )
        }

        viewModelScope.launch {
            val persisted = withContext(Dispatchers.IO) {
                checklistWriteMutex.withLock {
                    if (!checklistWriteTokens.isCurrent(mutationKey, writeToken)) {
                        false
                    } else if (shouldBeChecked) {
                        PrayerChecklistStore.markChecked(getApplication(), dateKey, prayerKey)
                    } else {
                        PrayerChecklistStore.unmarkChecked(getApplication(), dateKey, prayerKey)
                    }
                }
            }
            if (!checklistWriteTokens.isCurrent(mutationKey, writeToken)) return@launch
            if (persisted) {
                // Confirm the shared source for Widget-driven state changes and
                // then redraw installed local Widgets away from the UI lane.
                loadCheckedPrayers()
                refreshWidgets()
            } else {
                // A malformed key or a rare storage failure must not leave an
                // optimistic checkbox permanently out of sync.
                loadCheckedPrayers()
            }
        }
    }

    /** Refreshes GPS/network location and recalculates schedules, alarms and widget. */
    fun detectLocation() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            when (val result = locationHelper.getCurrentLocation()) {
                is LocationResult.Success -> {
                    val location = withContext(Dispatchers.IO) {
                        PrayerLocationStore.saveLocation(
                            context = getApplication(),
                            latitude = result.latitude,
                            longitude = result.longitude,
                            address = result.address,
                            detectedTimeZoneId = result.timeZoneId
                        )
                        PrayerLocationStore.loadLocation(getApplication())
                    }
                    if (location == null) {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                isLocationAvailable = false,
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
                        it.copy(
                            isLoading = false,
                            isLocationAvailable = it.prayerSchedule != null,
                            errorMessage = result.message
                        )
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
        viewModelScope.launch {
            val location = withContext(Dispatchers.IO) {
                PrayerLocationStore.setTimeZoneOverride(getApplication(), timeZoneId)
                PrayerLocationStore.loadLocation(getApplication())
            }
            currentLocation = location
            if (location != null) {
                calculateAndUpdate(location)
                loadCheckedPrayers()
            } else {
                val activeTimeZoneId = timeZoneId ?: TimeZone.getDefault().id
                _uiState.update {
                    it.copy(
                        timeZoneId = activeTimeZoneId,
                        isTimeZoneOverridden = timeZoneId != null,
                        isLocationAvailable = false
                    )
                }
                withContext(Dispatchers.IO) {
                    alarmScheduler.scheduleMidnightWidgetRefresh(activeTimeZoneId)
                }
                refreshWidgets()
            }
        }
    }

    /**
     * Persists a locally selected convention and rebuilds schedules, alarms,
     * and Widgets from the exact same source of truth.
     */
    fun setCalculationMethod(method: PrayerCalculationMethod) {
        if (_uiState.value.calculationMethod == method) return
        // Reflect the selected local convention immediately, then persist and
        // rebuild schedules away from the settings/UI dispatcher.
        _uiState.update { it.copy(calculationMethod = method) }
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                PrayerCalculationPreferences.set(getApplication(), method)
            }
            currentLocation?.let { location -> calculateAndUpdate(location, method = method) }
                ?: refreshWidgets()
        }
    }

    /**
     * Calculates daily and monthly schedules off the UI thread. The result is
     * discarded if location or method changed while calculation was running,
     * preventing stale alarms or Widget data from replacing newer local state.
     */
    private fun calculateAndUpdate(
        location: PrayerLocation,
        method: PrayerCalculationMethod = _uiState.value.calculationMethod,
        accuracyMeters: Float? = null,
        isLastKnownLocation: Boolean = false
    ) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val now = Calendar.getInstance()
                    val schedule = PrayerCalculator.calculatePrayerTimes(
                        calendar = now,
                        latitude = location.latitude,
                        longitude = location.longitude,
                        locationName = location.address,
                        timeZone = location.timeZone,
                        method = method
                    )
                    val monthly = PrayerCalculator.calculateMonthlySchedule(
                        latitude = location.latitude,
                        longitude = location.longitude,
                        locationName = location.address,
                        days = 30,
                        timeZone = location.timeZone,
                        method = method
                    )
                    schedule to monthly
                }
            }

            // A fresh GPS result, timezone override, or method selection owns
            // the next schedule; never let an older background calculation win.
            if (currentLocation != location ||
                _uiState.value.calculationMethod != method
            ) {
                return@launch
            }

            val schedules = result.getOrNull()
            if (schedules == null) {
                val exception = result.exceptionOrNull()
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isLocationAvailable = false,
                        errorMessage = exception?.message
                            ?: "Jadwal salat tidak dapat dihitung untuk lokasi ini"
                    )
                }
                return@launch
            }
            val (schedule, monthly) = schedules
            _uiState.update {
                it.copy(
                    prayerSchedule = schedule,
                    monthlySchedule = monthly,
                    locationAddress = location.address.ifBlank {
                        String.format(Locale.US, "%.4f, %.4f", location.latitude, location.longitude)
                    },
                    latitude = location.latitude,
                    longitude = location.longitude,
                    isLocationAvailable = true,
                    timeZoneId = location.timeZoneId,
                    detectedTimeZoneId = location.detectedTimeZoneId,
                    isTimeZoneOverridden = location.isTimeZoneOverridden,
                    locationUpdatedAtMillis = location.updatedAtMillis,
                    locationAccuracyMeters = accuracyMeters,
                    calculationMethod = method,
                    isLoading = false,
                    errorMessage = if (isLastKnownLocation) {
                        "Menggunakan lokasi terakhir yang masih baru. Perbarui GPS bila Anda berpindah wilayah."
                    } else {
                        null
                    }
                )
            }

            loadCheckedPrayers()
            val alarmsEnabled = _uiState.value.isAlarmEnabled
            withContext(Dispatchers.IO) {
                if (alarmsEnabled) {
                    alarmScheduler.schedulePrayerAlarms(schedule)
                } else {
                    // Notification opt-out must not disable the local-midnight
                    // refresh used by the installed Widgets.
                    alarmScheduler.scheduleMidnightWidgetRefresh(schedule)
                }
            }
            refreshWidgets()
        }
    }

    /** Updates the clock and countdown in the timezone of the prayer schedule. */
    private fun startClock() {
        viewModelScope.launch {
            var checklistDate = currentDateKey()
            while (true) {
                val nowMillis = System.currentTimeMillis()
                val schedule = _uiState.value.prayerSchedule
                val calendar = schedule?.currentCalendar(nowMillis) ?: Calendar.getInstance().apply {
                    timeInMillis = nowMillis
                }
                val activeDate = currentDateKey(nowMillis)
                if (activeDate != checklistDate) {
                    checklistDate = activeDate
                    // Yesterday's queued intents must never write into a fresh
                    // daily UI state after the local date has advanced.
                    checklistWriteTokens.clear()
                    // Prayer times vary by date. Rebuild the main-app timetable
                    // at the prayer-location midnight, not just its checklist.
                    currentLocation?.let(::calculateAndUpdate)
                    loadCheckedPrayers()
                    refreshWidgets()
                }
                val timeStr = String.format(
                    Locale.getDefault(),
                    "%02d:%02d",
                    calendar.get(Calendar.HOUR_OF_DAY),
                    calendar.get(Calendar.MINUTE)
                )
                val seconds = schedule?.getSecondsToNextPrayer(nowMillis) ?: 0
                _uiState.update { it.copy(currentTimeStr = timeStr, countdownSeconds = seconds) }

                // Align each pass to a real second boundary. This makes the
                // local-date transition observable immediately at 00:00 rather
                // than accumulating delay drift over a long open session.
                val nextSecondMillis = (nowMillis / 1_000L + 1L) * 1_000L
                delay((nextSecondMillis - nowMillis).coerceAtLeast(1L))
            }
        }
    }

    fun toggleAlarm(enabled: Boolean) {
        _uiState.update { it.copy(isAlarmEnabled = enabled) }
        val schedule = _uiState.value.prayerSchedule
        viewModelScope.launch(Dispatchers.IO) {
            prefs.edit().putBoolean("alarm_enabled", enabled).apply()
            if (enabled) {
                schedule?.let(alarmScheduler::schedulePrayerAlarms)
            } else {
                // Keep local midnight alive for Widgets even with notification
                // alerts disabled. Only prayer/preparation PendingIntents stop.
                alarmScheduler.cancelPrayerAlarms()
                schedule?.let(alarmScheduler::scheduleMidnightWidgetRefresh)
                PrayerAlarmReceiver.cancelDndDisable(getApplication())
                DndHelper.restoreDndIfOwned(getApplication())
            }
            refreshWidgets()
        }
    }

    fun togglePrepAlarm(enabled: Boolean) {
        _uiState.update { it.copy(isPrepAlarmEnabled = enabled) }
        val shouldReschedule = _uiState.value.isAlarmEnabled
        val schedule = _uiState.value.prayerSchedule
        viewModelScope.launch(Dispatchers.IO) {
            prefs.edit().putBoolean("prep_alarm_enabled", enabled).apply()
            if (shouldReschedule) schedule?.let(alarmScheduler::schedulePrayerAlarms)
            refreshWidgets()
        }
    }

    fun toggleDnd(enabled: Boolean) {
        _uiState.update { it.copy(isDndEnabled = enabled) }
        viewModelScope.launch(Dispatchers.IO) {
            prefs.edit().putBoolean("dnd_enabled", enabled).apply()
            if (!enabled) {
                PrayerAlarmReceiver.cancelDndDisable(getApplication())
                DndHelper.restoreDndIfOwned(getApplication())
            }
            refreshWidgets()
        }
    }

    fun toggleMonthlyView(show: Boolean) {
        _uiState.update { it.copy(showMonthlyView = show) }
    }

    fun checkAzanAvailability() {
        viewModelScope.launch {
            val isAvailable = withContext(Dispatchers.IO) {
                AzanPlayer(getApplication()).isAzanAvailable()
            }
            _uiState.update { it.copy(isAzanDownloaded = isAvailable) }
        }
    }

    override fun onCleared() {
        checklistPreferences?.unregisterOnSharedPreferenceChangeListener(checklistListener)
        super.onCleared()
    }

    private fun currentDateKey(nowMillis: Long = System.currentTimeMillis()): String {
        return _uiState.value.prayerSchedule?.currentDateKey(nowMillis)
            ?: currentLocation?.let { location ->
                val calendar = Calendar.getInstance(location.timeZone).apply {
                    timeInMillis = nowMillis
                }
                String.format(
                    Locale.US,
                    "%04d%02d%02d",
                    calendar.get(Calendar.YEAR),
                    calendar.get(Calendar.MONTH) + 1,
                    calendar.get(Calendar.DAY_OF_MONTH)
                )
            }
            ?: run {
                val calendar = Calendar.getInstance().apply { timeInMillis = nowMillis }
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
