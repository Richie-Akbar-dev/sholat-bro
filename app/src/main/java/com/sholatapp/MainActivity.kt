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
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.sholatapp.azan.AzanPlayer
import com.sholatapp.ui.theme.DarkColors
import com.sholatapp.ui.theme.SholatAppTheme
import com.sholatapp.ui.screens.*
import com.sholatapp.widget.PrayerWidgetReceiver
import com.sholatapp.viewmodel.PrayerViewModel

enum class AppTab(val label: String, val icon: ImageVector) {
    BERANDA("Beranda", Icons.Default.Home),
    SALAT("Salat", Icons.Default.AccessTime),
    TASBIH("Dzikir", Icons.Default.TouchApp),
    PUASA("Puasa", Icons.Default.Brightness3),
    PROFIL("Profil", Icons.Default.Person)
}

class MainActivity : ComponentActivity() {

    private val viewModel: PrayerViewModel by viewModels()
    private val appPrefs by lazy { getSharedPreferences("sholatapp_prefs", MODE_PRIVATE) }
    private val azanPlayer by lazy { AzanPlayer(this) }
    private var requestedTab by mutableStateOf<AppTab?>(null)
    // A separate event counter lets a second Widget tap reopen Salat even when
    // the requested tab value is already SALAT.
    private var requestedTabEvent by mutableIntStateOf(0)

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

        val isFirstRun = appPrefs.getBoolean("is_first_run", true)
        val hasChosenAzan = azanPlayer.hasSelectedAzan()
        setContent {
            SholatAppTheme {
                var showMubinWelcome by rememberSaveable { mutableStateOf(true) }

                if (showMubinWelcome) {
                    MubinLaunchScreen(
                        onFinished = {
                            showMubinWelcome = false
                            // Keep the opening screen visually calm; request
                            // system permissions only after it has completed.
                            requestPermissions()
                            checkExactAlarmPermission()
                        }
                    )
                } else {
                    when {
                    // Step 1: First run — Welcome screen (enter name)
                    isFirstRun -> {
                        WelcomeScreen(
                            onComplete = { name ->
                                appPrefs.edit()
                                    .putString("user_name", name)
                                    .putBoolean("is_first_run", false)
                                    .apply()
                                recreate()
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
                        var selectedTab by remember {
                            mutableStateOf(requestedTab ?: AppTab.BERANDA)
                        }
                        LaunchedEffect(requestedTabEvent) {
                            requestedTab?.let { selectedTab = it }
                        }
                        var showKiblat by remember { mutableStateOf(false) }
                        var showKalender by remember { mutableStateOf(false) }
                        var showMushaf by remember { mutableStateOf(false) }
                        var showQuran by remember { mutableStateOf(false) }
                        var showDoa by remember { mutableStateOf(false) }
                        var showMutabaah by remember { mutableStateOf(false) }
                        var showNotificationHistory by remember { mutableStateOf(false) }
                        var showAzanPicker by remember { mutableStateOf(false) }
                        val hasOpenOverlay = showKiblat || showKalender || showMushaf || showQuran ||
                            showDoa || showMutabaah || showNotificationHistory || showAzanPicker

                        BackHandler(enabled = hasOpenOverlay) {
                            when {
                                showAzanPicker -> showAzanPicker = false
                                showNotificationHistory -> showNotificationHistory = false
                                showDoa -> showDoa = false
                                showQuran -> showQuran = false
                                showMushaf -> showMushaf = false
                                showMutabaah -> showMutabaah = false
                                showKalender -> showKalender = false
                                showKiblat -> showKiblat = false
                            }
                        }

                        val uiState by viewModel.uiState.collectAsState()
                        val userName = remember {
                            appPrefs.getString("user_name", "") ?: ""
                        }

                        Scaffold(
                            containerColor = DarkColors.Background,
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
                                        onKalenderClick = { showKalender = true },
                                        onMutabaahClick = { showMutabaah = true },
                                        onNotificationClick = { showNotificationHistory = true },
                                        onSettingsClick = { selectedTab = AppTab.PROFIL },
                                        onSalatClick = { selectedTab = AppTab.SALAT },
                                        onMushafClick = { showMushaf = true }
                                    )
                                    AppTab.SALAT -> SalatScreen(
                                        viewModel = viewModel,
                                        onRefreshLocation = ::refreshLocationWithPermission
                                    )
                                    AppTab.TASBIH -> DzikirScreen(
                                        prayerSchedule = uiState.prayerSchedule,
                                        onQuranClick = { showQuran = true },
                                        onDoaClick = { showDoa = true }
                                    )
                                    AppTab.PUASA -> PuasaScreen(
                                        viewModel = viewModel,
                                        onRefreshLocation = ::refreshLocationWithPermission
                                    )
                                    AppTab.PROFIL -> SettingsScreen(
                                        uiState = uiState,
                                        onToggleAlarm = { viewModel.toggleAlarm(it) },
                                        onTogglePrepAlarm = { viewModel.togglePrepAlarm(it) },
                                        onToggleDnd = { viewModel.toggleDnd(it) },
                                        onRefreshLocation = ::refreshLocationWithPermission,
                                        onTimeZoneChange = { viewModel.setTimeZoneOverride(it) },
                                        context = this@MainActivity,
                                        onResetDzikir = {
                                            val reset = DzikirProgressStore.resetActive(
                                                context = this@MainActivity,
                                                schedule = uiState.prayerSchedule
                                            )
                                            android.widget.Toast.makeText(
                                                this@MainActivity,
                                                "Progress Dzikir aktif direset (${reset.activePrayerName})",
                                                android.widget.Toast.LENGTH_SHORT
                                            ).show()
                                        },
                                        onChangeAzan = { showAzanPicker = true }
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

                                // Kalender overlay
                                if (showKalender) {
                                    KalenderScreen(onBack = { showKalender = false })
                                }

                                // Mutabaah overlay, opened from Beranda.
                                if (showMutabaah) {
                                    IbadahScreen(onBack = { showMutabaah = false })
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
                                        onBack = { showNotificationHistory = false }
                                    )
                                }

                                // Azan picker overlay (from Settings)
                                if (showAzanPicker) {
                                    AzanPickerScreen(
                                        azanPlayer = azanPlayer,
                                        onComplete = { showAzanPicker = false }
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

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        tabForIntent(intent)?.let {
            requestedTab = it
            requestedTabEvent++
        }
    }

    override fun onResume() {
        super.onResume()
        // A checklist tap can be made from the Widget while the app is away.
        // Reload the shared source when the activity becomes visible again.
        viewModel.refreshChecklist()
        PrayerWidgetReceiver.updateAllWidgets(this)
    }

    override fun onDestroy() {
        super.onDestroy()
        azanPlayer.stopAzan()
    }

    private fun tabForIntent(intent: Intent?): AppTab? = when (intent?.getStringExtra("open_tab")) {
        "salat" -> AppTab.SALAT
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

@Composable
private fun BottomNavBar(selectedTab: AppTab, onTabSelected: (AppTab) -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color(0xFFFFFFFF),
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(top = 6.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            AppTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                val tint by animateColorAsState(
                    targetValue = if (isSelected) Color(0xFF1B4D3E) else Color(0xFF9CA3AF),
                    label = "tabTint"
                )
                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) Color(0xFFE8F5E9) else Color.Transparent,
                    label = "tabBg"
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(bgColor)
                        .clickable { onTabSelected(tab) }
                        .padding(vertical = 6.dp)
                ) {
                    Icon(
                        tab.icon,
                        contentDescription = tab.label,
                        tint = tint,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        tab.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = tint,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
    }
}