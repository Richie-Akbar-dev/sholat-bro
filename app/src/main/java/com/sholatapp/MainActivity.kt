package com.sholatapp

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.sholatapp.azan.AzanPlayer
import com.sholatapp.data.DzikirProgressStore
import com.sholatapp.data.LocalPrayerPlaceStore
import com.sholatapp.ui.theme.MubinColors
import com.sholatapp.ui.theme.SholatAppTheme
import com.sholatapp.ui.screens.*
import com.sholatapp.viewmodel.MutabaahViewModel
import com.sholatapp.viewmodel.PrayerViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppTab(
    val label: String,
    val icon: ImageVector,
    /** Compact copy keeps all five destinations readable on narrow phones. */
    val navigationLabel: String = label
) {
    BERANDA("Beranda", Icons.Default.Home),
    SALAT("Salat", Icons.Default.AccessTime),
    ZIKIR_DOA("Zikir & Doa", Icons.Default.MenuBook, navigationLabel = "Zikir"),
    PUASA("Puasa", Icons.Default.Brightness3),
    PENGATURAN("Pengaturan", Icons.Default.Settings)
}

/** Small private launch snapshot loaded before any preference-backed UI renders. */
private data class MainLaunchSnapshot(
    val isFirstRun: Boolean,
    val hasChosenAzan: Boolean,
    val userName: String
)

class MainActivity : ComponentActivity() {

    private val viewModel: PrayerViewModel by viewModels()
    /** One activity-scoped local snapshot shared by Beranda and Mutaba'ah. */
    private val mutabaahViewModel: MutabaahViewModel by viewModels()
    private val appPrefs by lazy { getSharedPreferences("sholatapp_prefs", MODE_PRIVATE) }
    private val azanPlayer by lazy { AzanPlayer(this) }
    private var launchSnapshot by mutableStateOf<MainLaunchSnapshot?>(null)
    private var requestedTab by mutableStateOf<AppTab?>(null)
    // A separate event counter lets a second Widget tap reopen Salat even when
    // the requested tab value is already SALAT.
    private var requestedTabEvent by mutableIntStateOf(0)
    private var requestedNotificationDetail by mutableStateOf<PrayerNotificationDetail?>(null)
    private var requestedNotificationDetailEvent by mutableIntStateOf(0)

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val hasLocation = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (hasLocation) viewModel.detectLocation()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedTab = tabForIntent(intent)
        requestedNotificationDetail = prayerNotificationDetailFromIntent(intent)

        setContent {
            SholatAppTheme {
                val snapshot = launchSnapshot
                if (snapshot == null) {
                    // Keep the private launch read off the UI thread without
                    // exposing a blank shell or any account/network state.
                    MubinLaunchScreen(onFinished = {})
                } else {
                    val isFirstRun = snapshot.isFirstRun
                    val hasChosenAzan = snapshot.hasChosenAzan
                    var showMubinWelcome by rememberSaveable { mutableStateOf(true) }
                    var postLaunchActionsRequested by rememberSaveable { mutableStateOf(false) }

                    // The system prompts wait until the splash has faded away so a
                    // permission dialog never cuts through the opening transition.
                    LaunchedEffect(showMubinWelcome) {
                        if (!showMubinWelcome && !postLaunchActionsRequested) {
                            delay(MUBIN_SPLASH_EXIT_DURATION_MS.toLong())
                            requestPermissions()
                            checkExactAlarmPermission()
                            postLaunchActionsRequested = true
                        }
                    }

                    Crossfade(
                        targetState = showMubinWelcome,
                        animationSpec = tween(durationMillis = MUBIN_SPLASH_EXIT_DURATION_MS.toInt()),
                        label = "mubinLaunchCrossfade"
                    ) { displayingWelcome ->
                        if (displayingWelcome) {
                            MubinLaunchScreen(onFinished = { showMubinWelcome = false })
                        } else {
                            when {
                                // Step 1: First run — Welcome screen (enter name)
                                isFirstRun -> {
                                    WelcomeScreen(
                                        onComplete = { name ->
                                            lifecycleScope.launch {
                                                withContext(Dispatchers.IO) {
                                                    appPrefs.edit()
                                                        .putString("user_name", name)
                                                        .putBoolean("is_first_run", false)
                                                        .apply()
                                                }
                                                recreate()
                                            }
                                        }
                                    )
                                }
                                // Step 2: Name set but azan not chosen — Azan picker
                                !hasChosenAzan -> {
                                    AzanPickerScreen(
                                        azanPlayer = azanPlayer,
                                        onComplete = { recreate() }
                                    )
                                }
                                // Step 3: Main app
                                else -> {
                                    // Widget taps must work both on a cold start and when
                                    // this Activity is already alive and receives onNewIntent.
                                    val localPersistenceScope = rememberCoroutineScope()
                                    var selectedTab by remember {
                                        mutableStateOf(requestedTab ?: AppTab.BERANDA)
                                    }
                                    LaunchedEffect(requestedTabEvent) {
                                        requestedTab?.let { selectedTab = it }
                                    }
                                    var showKiblat by remember { mutableStateOf(false) }
                                    var showMushaf by remember { mutableStateOf(false) }
                                    var showQuran by remember { mutableStateOf(false) }
                                    var showDoa by remember { mutableStateOf(false) }
                                    var showMutabaah by remember { mutableStateOf(false) }
                                    var showNotificationHistory by remember { mutableStateOf(false) }
                                    var showAzanPicker by remember { mutableStateOf(false) }
                                    var azanSelectionRevision by remember { mutableIntStateOf(0) }
                                    var showProfile by remember { mutableStateOf(false) }
                                    var notificationDetail by remember { mutableStateOf(requestedNotificationDetail) }
                                    var nearestMosqueName by remember { mutableStateOf("") }
                                    val hasOpenOverlay = showKiblat || showMushaf || showQuran || showDoa ||
                                        showMutabaah || showNotificationHistory || showAzanPicker || showProfile ||
                                        notificationDetail != null

                                    LaunchedEffect(requestedNotificationDetailEvent) {
                                        requestedNotificationDetail?.let { notificationDetail = it }
                                    }

                                    BackHandler(enabled = hasOpenOverlay) {
                                        when {
                                            showAzanPicker -> showAzanPicker = false
                                            notificationDetail != null -> notificationDetail = null
                                            showNotificationHistory -> showNotificationHistory = false
                                            showProfile -> showProfile = false
                                            showDoa -> showDoa = false
                                            showQuran -> showQuran = false
                                            showMushaf -> showMushaf = false
                                            showMutabaah -> showMutabaah = false
                                            showKiblat -> showKiblat = false
                                        }
                                    }

                                    val uiState by viewModel.uiState.collectAsState()
                                    // PrayerViewModel ticks every second in the saved local
                                    // timezone, so this refresh reaches Mutaba'ah exactly
                                    // when the visible local date rolls over.
                                    val activePrayerDateKey = uiState.prayerSchedule?.currentDateKey()
                                    LaunchedEffect(activePrayerDateKey) {
                                        mutabaahViewModel.refresh()
                                    }
                                    val userName = snapshot.userName
                                    LaunchedEffect(uiState.locationAddress, notificationDetail?.timestampMillis) {
                                        nearestMosqueName = withContext(Dispatchers.IO) {
                                            LocalPrayerPlaceStore.displayName(
                                                this@MainActivity,
                                                uiState.locationAddress
                                            )
                                        }
                                    }

                                    Scaffold(
                                        containerColor = MubinColors.WarmOffWhite,
                                        bottomBar = {
                                            if (!hasOpenOverlay) {
                                                BottomNavBar(
                                                    selectedTab = selectedTab,
                                                    onTabSelected = { selectedTab = it }
                                                )
                                            }
                                        }
                                    ) { paddingValues ->
                                        Box(modifier = Modifier.padding(paddingValues)) {
                                            when (selectedTab) {
                                                AppTab.BERANDA -> HomeScreen(
                                                    viewModel = viewModel,
                                                    onRefreshLocation = ::refreshLocationWithPermission,
                                                    userName = userName,
                                                    onKiblatClick = { showKiblat = true },
                                                    onDzikirClick = { selectedTab = AppTab.ZIKIR_DOA },
                                                    onMutabaahClick = { showMutabaah = true },
                                                    onNotificationClick = { showNotificationHistory = true },
                                                    onSettingsClick = { selectedTab = AppTab.PENGATURAN },
                                                    onSalatClick = { selectedTab = AppTab.SALAT },
                                                    onMushafClick = { showMushaf = true },
                                                    mutabaahViewModel = mutabaahViewModel
                                                )
                                                AppTab.SALAT -> SalatScreen(
                                                    viewModel = viewModel,
                                                    onRefreshLocation = ::refreshLocationWithPermission
                                                )
                                                AppTab.ZIKIR_DOA -> DzikirScreen(
                                                    prayerSchedule = uiState.prayerSchedule,
                                                    onQuranClick = { showQuran = true },
                                                    onDoaClick = { showDoa = true }
                                                )
                                                AppTab.PUASA -> PuasaScreen(
                                                    viewModel = viewModel,
                                                    onRefreshLocation = ::refreshLocationWithPermission,
                                                    onDoaClick = { showDoa = true }
                                                )
                                                AppTab.PENGATURAN -> SettingsScreen(
                                                    uiState = uiState,
                                                    onToggleAlarm = { viewModel.toggleAlarm(it) },
                                                    onTogglePrepAlarm = { viewModel.togglePrepAlarm(it) },
                                                    onToggleDnd = { viewModel.toggleDnd(it) },
                                                    onRefreshLocation = ::refreshLocationWithPermission,
                                                    onTimeZoneChange = { viewModel.setTimeZoneOverride(it) },
                                                    userName = userName,
                                                    context = this@MainActivity,
                                                    azanSelectionRevision = azanSelectionRevision,
                                                    onResetDzikir = {
                                                        localPersistenceScope.launch {
                                                            val reset = withContext(Dispatchers.IO) {
                                                                val nowMillis = System.currentTimeMillis()
                                                                val activeWindow = resolveDzikirPrayerWindow(
                                                                    schedule = uiState.prayerSchedule,
                                                                    nowMillis = nowMillis
                                                                )
                                                                DzikirProgressStore.resetActive(
                                                                    context = this@MainActivity,
                                                                    dailyDateKey = dzikirDateKey(
                                                                        uiState.prayerSchedule,
                                                                        nowMillis
                                                                    ),
                                                                    afterPrayerWindowKey = activeWindow.key,
                                                                    activePrayerName = activeWindow.prayerName
                                                                )
                                                            }
                                                            android.widget.Toast.makeText(
                                                                this@MainActivity,
                                                                "Progress Dzikir aktif direset (${reset.activePrayerName})",
                                                                android.widget.Toast.LENGTH_SHORT
                                                            ).show()
                                                        }
                                                    },
                                                    onChangeAzan = { showAzanPicker = true },
                                                    onCalculationMethodChange = { viewModel.setCalculationMethod(it) },
                                                    onProfileClick = { showProfile = true }
                                                )
                                            }

                                            // Kiblat overlay
                                            if (showKiblat) {
                                                KiblatScreen(
                                                    context = this@MainActivity,
                                                    latitude = uiState.latitude,
                                                    longitude = uiState.longitude,
                                                    locationName = uiState.locationAddress,
                                                    isLocationAvailable = uiState.isLocationAvailable,
                                                    onRefreshLocation = ::refreshLocationWithPermission,
                                                    onBack = { showKiblat = false }
                                                )
                                            }

                                            // Mutabaah overlay, opened from Beranda.
                                            if (showMutabaah) {
                                                IbadahScreen(
                                                    onBack = { showMutabaah = false },
                                                    mutabaahViewModel = mutabaahViewModel
                                                )
                                            }

                                            // Scheduled Mushaf overlay, opened from Beranda.
                                            if (showMushaf) {
                                                MushafScheduleScreen(
                                                    context = this@MainActivity,
                                                    onBack = { showMushaf = false }
                                                )
                                            }

                                            // Full Al-Qur'an overlay, opened from Dzikir.
                                            if (showQuran) {
                                                QuranScreen(
                                                    context = this@MainActivity,
                                                    onBack = { showQuran = false }
                                                )
                                            }

                                            // Doa overlay, opened from Dzikir.
                                            if (showDoa) {
                                                DoaScreen(onBack = { showDoa = false })
                                            }

                                            // Notification history overlay, opened from Home.
                                            if (showNotificationHistory) {
                                                NotificationHistoryScreen(
                                                    onBack = { showNotificationHistory = false },
                                                    onOpenPrayerDetail = { notificationDetail = it }
                                                )
                                            }

                                            // Local Profile overlay, opened from Settings identity.
                                            if (showProfile) {
                                                ProfileScreen(
                                                    userName = userName,
                                                    onBack = { showProfile = false }
                                                )
                                            }

                                            // Notification detail can be opened from history or a real
                                            // Android notification; its journal shortcut opens Mutaba'ah.
                                            notificationDetail?.let { detail ->
                                                PrayerNotificationDetailSheet(
                                                    detail = detail,
                                                    mosqueName = nearestMosqueName.ifBlank { "Belum ditetapkan" },
                                                    timeZoneId = uiState.timeZoneId,
                                                    onDismiss = { notificationDetail = null },
                                                    onOpenJournal = {
                                                        notificationDetail = null
                                                        showNotificationHistory = false
                                                        showMutabaah = true
                                                    }
                                                )
                                            }

                                            // Azan picker overlay (from Settings)
                                            if (showAzanPicker) {
                                                AzanPickerScreen(
                                                    azanPlayer = azanPlayer,
                                                    onComplete = {
                                                        showAzanPicker = false
                                                        azanSelectionRevision++
                                                        viewModel.checkAzanAvailability()
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        lifecycleScope.launch {
            launchSnapshot = withContext(Dispatchers.IO) {
                MainLaunchSnapshot(
                    isFirstRun = appPrefs.getBoolean("is_first_run", true),
                    hasChosenAzan = azanPlayer.hasSelectedAzan(),
                    userName = appPrefs.getString("user_name", "").orEmpty()
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        tabForIntent(intent)?.let {
            requestedTab = it
            requestedTabEvent++
        }
        prayerNotificationDetailFromIntent(intent)?.let {
            requestedNotificationDetail = it
            requestedNotificationDetailEvent++
        }
    }

    override fun onResume() {
        super.onResume()
        // A checklist tap can be made from the Widget while the app is away.
        // Reload the shared source when the activity becomes visible again.
        viewModel.refreshChecklist()
        viewModel.refreshWidgets()
    }

    override fun onDestroy() {
        super.onDestroy()
        azanPlayer.stopAzan()
    }

    private fun tabForIntent(intent: Intent?): AppTab? = when (intent?.getStringExtra("open_tab")) {
        "salat" -> AppTab.SALAT
        "zikir" -> AppTab.ZIKIR_DOA
        else -> null
    }

    /** Re-requests foreground location when a recovery CTA is tapped. */
    private fun refreshLocationWithPermission() {
        val hasLocation =
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (hasLocation) {
            viewModel.detectLocation()
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    private fun requestPermissions() {
        val p = mutableListOf<String>()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED)
            p.add(Manifest.permission.ACCESS_FINE_LOCATION)
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED)
            p.add(Manifest.permission.ACCESS_COARSE_LOCATION)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
                p.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (p.isNotEmpty()) permissionLauncher.launch(p.toTypedArray())
    }

    private fun checkExactAlarmPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val am = getSystemService(ALARM_SERVICE) as android.app.AlarmManager
            if (!am.canScheduleExactAlarms()) {
                android.widget.Toast.makeText(this, "Izinkan alarm tepat di pengaturan untuk pengingat sholat", android.widget.Toast.LENGTH_LONG).show()
            }
        }
    }
}

/**
 * Shared five-destination shell. The compact active pill mirrors the reviewed
 * Mubin navigation while the outer cell remains a comfortable, full-width tap
 * target on narrow devices.
 */
@Composable
internal fun BottomNavBar(selectedTab: AppTab, onTabSelected: (AppTab) -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MubinColors.WarmOffWhite.copy(alpha = 0.98f),
        contentColor = MubinColors.TextPrimary,
        border = BorderStroke(1.dp, MubinColors.Divider),
        shadowElevation = 10.dp,
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 2.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            AppTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                val tint by animateColorAsState(
                    targetValue = if (isSelected) MubinColors.DeepForest else MubinColors.TextSecondary,
                    animationSpec = tween(180),
                    label = "navigationTint${tab.name}"
                )
                val containerColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        MubinColors.DeepForest.copy(alpha = 0.11f)
                    } else {
                        Color.Transparent
                    },
                    animationSpec = tween(180),
                    label = "navigationContainer${tab.name}"
                )
                val borderColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        MubinColors.DeepForest.copy(alpha = 0.24f)
                    } else {
                        Color.Transparent
                    },
                    animationSpec = tween(180),
                    label = "navigationBorder${tab.name}"
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .testTag("bottom_navigation_${tab.name}")
                        .clip(RoundedCornerShape(16.dp))
                        .semantics(mergeDescendants = true) {
                            contentDescription = tab.label
                        }
                        .selectable(
                            selected = isSelected,
                            role = Role.Tab,
                            onClick = { onTabSelected(tab) }
                        )
                        .padding(vertical = 3.dp)
                ) {
                    Surface(
                        color = containerColor,
                        contentColor = tint,
                        shape = RoundedCornerShape(14.dp),
                        border = if (isSelected) BorderStroke(1.dp, borderColor) else null,
                        shadowElevation = 0.dp,
                        tonalElevation = 0.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 3.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size(21.dp)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = tab.navigationLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    lineHeight = 14.sp,
                                    letterSpacing = 0.sp
                                ),
                                color = tint,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}