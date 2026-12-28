package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.zIndex
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.launch
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AppThemeMode
import com.example.system.ChargingDiagnostics
import com.example.system.ChargingReceiver
import com.example.system.DiagnosticOutcome
import com.example.system.NightModeScheduleHelper
import com.example.system.NoxAppLifecycle
import com.example.system.PowerEvent
import com.example.system.StandbyActivationScheduler
import com.example.ui.components.FloatingNavCapsule
import com.example.ui.components.LocalNoxHapticsEnabled
import com.example.ui.components.NoxTab
import com.example.ui.screens.CustomizeScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.NoxStanbyTheme
import com.example.ui.widgets.WidgetLiveData
import com.example.viewmodel.NoxViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: NoxViewModel by viewModels()

    private val pendingOpenTab = mutableStateOf<NoxTab?>(null)
    private val resumeCheckTrigger = androidx.compose.runtime.mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val initialTab = if (intent?.getStringExtra(EXTRA_OPEN_TAB) == "customize") {
            NoxTab.CUSTOMIZE
        } else {
            NoxTab.HOME
        }

        setContent {
            val prefs by viewModel.prefs.collectAsStateWithLifecycle()
            val prefsLoaded by viewModel.prefsLoaded.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val isDark = when (prefs.appThemeMode) {
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
                AppThemeMode.SYSTEM -> systemDark
            }

            val view = LocalView.current
            SideEffect {
                val controller = WindowInsetsControllerCompat(window, view)
                controller.isAppearanceLightStatusBars = !isDark
                controller.isAppearanceLightNavigationBars = !isDark
            }

            NoxStanbyTheme(darkTheme = isDark) {
                val now by viewModel.now.collectAsStateWithLifecycle()
                val nowMillis by viewModel.nowMillis.collectAsStateWithLifecycle()
                val battery by viewModel.battery.collectAsStateWithLifecycle()
                val pendingActivation by viewModel.pendingActivation.collectAsStateWithLifecycle()
                val ambientLux by viewModel.ambientLux.collectAsStateWithLifecycle()
                val weather by viewModel.cachedWeather.collectAsStateWithLifecycle()
                val weatherStatus by viewModel.weatherStatusMessage.collectAsStateWithLifecycle()
                val cityResults by viewModel.cityResults.collectAsStateWithLifecycle()
                val alarm by viewModel.alarm.collectAsStateWithLifecycle()
                val calendarEvents by viewModel.calendarEvents.collectAsStateWithLifecycle()
                val hasCalPerm by viewModel.hasCalendarPermission.collectAsStateWithLifecycle()
                val media by viewModel.media.collectAsStateWithLifecycle()
                val timer by viewModel.timerState.collectAsStateWithLifecycle()
                val stopwatch by viewModel.stopwatchState.collectAsStateWithLifecycle()
                val layoutPresets by viewModel.layoutPresets.collectAsStateWithLifecycle()
                val customColors by viewModel.customColors.collectAsStateWithLifecycle()
                val worldClockCities by viewModel.worldClockCities.collectAsStateWithLifecycle()

                val pagerState = rememberPagerState(
                    initialPage = initialTab.ordinal,
                    pageCount = { NoxTab.entries.size }
                )
                val coroutineScope = rememberCoroutineScope()
                val selectedTab = NoxTab.entries[pagerState.currentPage.coerceIn(0, NoxTab.entries.lastIndex)]
                var hasSettledOnce by remember { mutableStateOf(false) }

                fun switchTab(target: NoxTab) {
                    if (target.ordinal == pagerState.currentPage) return
                    coroutineScope.launch {
                        pagerState.animateScrollToPage(
                            page = target.ordinal,
                            animationSpec = tween(260, easing = FastOutSlowInEasing)
                        )
                    }
                }

                LaunchedEffect(pagerState.settledPage) {
                    if (hasSettledOnce && prefs.hapticFeedback) {
                        view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                    }
                    hasSettledOnce = true
                }

                val requestedTab by pendingOpenTab
                LaunchedEffect(requestedTab) {
                    val target = requestedTab ?: return@LaunchedEffect
                    pendingOpenTab.value = null
                    switchTab(target)
                }

                BackHandler(enabled = pagerState.currentPage != NoxTab.HOME.ordinal) {
                    switchTab(NoxTab.HOME)
                }

                DisposableEffect(Unit) {
                    viewModel.startMonitors()
                    onDispose { viewModel.stopMonitors() }
                }

                // Auto-launch Standby via centralized scheduler (applies configured Activation Delay).
                fun tryForegroundStandbyLaunch(reason: String, respectSuppression: Boolean) {
                    val loaded = viewModel.prefsLoaded.value
                    val livePrefs = viewModel.prefs.value
                    val liveBattery = viewModel.battery.value
                    if (!loaded) {
                        ChargingDiagnostics.record(
                            this@MainActivity,
                            "FOREGROUND",
                            "Waiting for prefs ($reason)",
                            DiagnosticOutcome.SKIPPED
                        )
                        return
                    }
                    if (!NoxAppLifecycle.mainStarted) {
                        ChargingDiagnostics.record(
                            this@MainActivity,
                            "FOREGROUND",
                            "Skipped ($reason): MainActivity not started",
                            DiagnosticOutcome.SKIPPED
                        )
                        return
                    }
                    StandbyActivationScheduler.scheduleOrExecute(
                        context = this@MainActivity,
                        prefs = livePrefs,
                        source = liveBattery.chargeSource,
                        isWireless = liveBattery.isWireless,
                        origin = "FOREGROUND",
                        respectSessionSuppression = respectSuppression
                    )
                }

                LaunchedEffect(Unit) {
                    viewModel.powerEvents.collect { event ->
                        when (event) {
                            is PowerEvent.Connected -> tryForegroundStandbyLaunch("POWER_CONNECTED", respectSuppression = false)
                            is PowerEvent.Disconnected -> {
                                StandbyActivationScheduler.cancel(this@MainActivity, "POWER_DISCONNECTED")
                                NoxAppLifecycle.autoLaunchSuppressedForCurrentCharge = false
                            }
                        }
                    }
                }

                val resumeTick by resumeCheckTrigger
                LaunchedEffect(resumeTick, prefsLoaded, battery.isCharging, battery.isPlugged, prefs.standbyEnabled, prefs.launchOnCharging) {
                    if (!battery.isCharging && !battery.isPlugged) {
                        StandbyActivationScheduler.cancel(this@MainActivity, "BATTERY_NOT_CHARGING")
                        NoxAppLifecycle.autoLaunchSuppressedForCurrentCharge = false
                        return@LaunchedEffect
                    }
                    if (prefsLoaded && (battery.isCharging || battery.isPlugged)) {
                        tryForegroundStandbyLaunch(
                            reason = if (resumeTick > 0) "ON_RESUME" else "CHARGING_ACTIVE",
                            respectSuppression = true
                        )
                    }
                }

                val nightModeActive = NightModeScheduleHelper.isNightModeActive(
                    prefs = prefs,
                    now = now.toLocalTime(),
                    ambientLux = ambientLux
                )

                val liveData = remember(
                    now,
                    nowMillis,
                    prefs.is24Hour,
                    battery,
                    weather,
                    prefs.weatherCity,
                    prefs.weatherUnit,
                    alarm,
                    calendarEvents,
                    hasCalPerm,
                    media,
                    timer,
                    stopwatch,
                    worldClockCities
                ) {
                    WidgetLiveData(
                        now = now,
                        nowMillis = nowMillis,
                        is24Hour = prefs.is24Hour,
                        battery = battery,
                        weather = weather,
                        weatherCityFallback = prefs.weatherCity,
                        temperatureUnit = prefs.weatherUnit,
                        alarm = alarm,
                        calendarEvents = calendarEvents,
                        hasCalendarPermission = hasCalPerm,
                        media = media,
                        timer = timer,
                        timerRemainingMillis = viewModel.currentTimerRemaining(),
                        stopwatch = stopwatch,
                        stopwatchElapsedMillis = viewModel.currentStopwatchElapsed(),
                        worldClocks = worldClockCities
                    )
                }

                CompositionLocalProvider(LocalNoxHapticsEnabled provides prefs.hapticFeedback) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                    ) {
                        HorizontalPager(
                            state = pagerState,
                            beyondViewportPageCount = 2,
                            modifier = Modifier.fillMaxSize()
                        ) { page ->
                            val tab = NoxTab.entries[page]
                            when (tab) {
                                NoxTab.HOME -> HomeScreen(
                                    prefs = prefs,
                                    battery = battery,
                                    nightModeActive = nightModeActive,
                                    liveData = liveData,
                                    onTogglePreviewLandscape = viewModel::setPreviewLandscape,
                                    onCycleClock = viewModel::cycleClockStyle,
                                    showSwipeTutorial = prefsLoaded && !prefs.hasCompletedSwipeTutorial,
                                    onTutorialCompleted = viewModel::markSwipeTutorialCompleted,
                                    onEnableStandby = {
                                        StandbyActivationScheduler.cancel(this@MainActivity, "MANUAL_LAUNCH")
                                        NoxAppLifecycle.autoLaunchSuppressedForCurrentCharge = false
                                        startActivity(ChargingReceiver.buildStandbyIntent(this@MainActivity, fromNewTask = false))
                                    },
                                    onOpenCustomize = { switchTab(NoxTab.CUSTOMIZE) }
                                )

                                NoxTab.CUSTOMIZE -> CustomizeScreen(
                                    prefs = prefs,
                                    nightModeActive = nightModeActive,
                                    liveData = liveData,
                                    layoutPresets = layoutPresets,
                                    customColors = customColors,
                                    worldClockCities = worldClockCities,
                                    cityResults = cityResults,
                                    weatherStatus = weatherStatus,
                                    onSetClockStyle = viewModel::setClockStyle,
                                    onCycleClock = viewModel::cycleClockStyle,
                                    showSwipeTutorial = prefsLoaded && !prefs.hasCompletedSwipeTutorial,
                                    onTutorialCompleted = viewModel::markSwipeTutorialCompleted,
                                    onSetClockOrientation = viewModel::setClockOrientation,
                                    onSetIs24Hour = viewModel::setIs24Hour,
                                    onSetShowSeconds = viewModel::setShowSeconds,
                                    onSetShowAmPm = viewModel::setShowAmPm,
                                    onSetClockScale = viewModel::setClockScale,
                                    onSetStandbyUnifiedScale = viewModel::setStandbyUnifiedScale,
                                    onSetClockOffset = viewModel::setClockOffset,
                                    onSetClockOpacity = viewModel::setClockOpacity,
                                    onSetClockAlignment = viewModel::setClockAlignment,
                                    onSetStandbyLayoutMode = viewModel::setStandbyLayoutMode,
                                    onSetShowStandbyDivider = viewModel::setShowStandbyDivider,
                                    onSetWidgetSpacing = viewModel::setWidgetSpacing,
                                    onSetClockGlowEnabled = viewModel::setClockGlowEnabled,
                                    onSetStandbyPaddingDp = viewModel::setStandbyPaddingDp,
                                    onSetStandbyClockRatio = viewModel::setStandbyClockRatio,
                                    onSetSwapClockWidgets = viewModel::setSwapClockWidgets,
                                    onSetLowBatteryRedTint = viewModel::setLowBatteryRedTint,
                                    onSetStandbyDoubleTapAction = viewModel::setStandbyDoubleTapAction,
                                    onSetClockColor = viewModel::setClockColor,
                                    onApplyColorToAll = viewModel::applyColorToAll,
                                    onResetColors = viewModel::resetColors,
                                    onSaveCustomColor = viewModel::saveCustomColor,
                                    onDeleteCustomColor = viewModel::deleteCustomColor,
                                    onAddWidget = viewModel::addWidget,
                                    onRemoveWidget = viewModel::removeWidget,
                                    onMoveWidget = viewModel::moveWidget,
                                    onReorderWidget = viewModel::reorderWidget,
                                    onSetWidgetColor = viewModel::setWidgetColor,
                                    onUpdateWidget = viewModel::updateWidget,
                                    onSearchCities = viewModel::searchCities,
                                    onSelectCity = viewModel::selectWeatherCity,
                                    onRefreshWeather = { viewModel.refreshWeather() },
                                    onSetWeatherUnit = viewModel::setWeatherUnit,
                                    onAddWorldClock = viewModel::addWorldClock,
                                    onRemoveWorldClock = viewModel::removeWorldClock,
                                    onSetTimerDuration = viewModel::setTimerDuration,
                                    onSaveLayoutPreset = viewModel::saveLayoutPreset,
                                    onApplyLayoutPreset = viewModel::applyLayoutPreset,
                                    onDeleteLayoutPreset = viewModel::deleteLayoutPreset,
                                    onExportPresetsJson = viewModel::exportPresetsJson,
                                    onImportPresetsJson = viewModel::importPresetsJson,
                                    onResetClockWidgets = viewModel::resetCurrentClockWidgets,
                                    onResetLayout = viewModel::resetLayoutToDefault
                                )

                                NoxTab.SETTINGS -> SettingsScreen(
                                    prefs = prefs,
                                    pendingActivation = pendingActivation,
                                    ambientSensorSupported = viewModel.ambientSensorSupported,
                                    ambientLux = ambientLux,
                                    onSetAppThemeMode = viewModel::setAppThemeMode,
                                    onSetStandbyEnabled = viewModel::setStandbyEnabled,
                                    onSetLaunchOnCharging = viewModel::setLaunchOnCharging,
                                    onSetActivationDelaySeconds = viewModel::setActivationDelaySeconds,
                                    onSetExitOnDisconnect = viewModel::setExitOnDisconnect,
                                    onSetBackgroundMonitorEnabled = viewModel::setBackgroundMonitorEnabled,
                                    onSetAdvancedBackgroundLaunch = viewModel::setAdvancedBackgroundLaunch,
                                    onSetKeepScreenAwake = viewModel::setKeepScreenAwake,
                                    onSetScreenTimeoutMinutes = viewModel::setScreenTimeoutMinutes,
                                    onSetOrientationPreference = viewModel::setOrientationPreference,
                                    onSetHapticFeedback = viewModel::setHapticFeedback,
                                    onSetTouchLockDefault = viewModel::setTouchLockDefault,
                                    onSetBrightnessMode = viewModel::setBrightnessMode,
                                    onSetManualBrightness = viewModel::setManualBrightness,
                                    onSetInactivityDim = viewModel::setInactivityDim,
                                    onSetNightModeEnabled = viewModel::setNightModeEnabled,
                                    onSetNightModeRedMono = viewModel::setNightModeRedMono,
                                    onSetNightModeBrightness = viewModel::setNightModeBrightness,
                                    onSetNightModeScheduled = viewModel::setNightModeScheduled,
                                    onSetNightModeSchedule = viewModel::setNightModeSchedule,
                                    onSetNightModeAmbientAuto = viewModel::setNightModeAmbientAuto,
                                    onSetBurnInProtection = viewModel::setBurnInProtection,
                                    onSetBurnInIntervalSeconds = viewModel::setBurnInIntervalSeconds,
                                    onPermissionsChanged = viewModel::refreshSystemSignals,
                                    onOpenCustomize = { switchTab(NoxTab.CUSTOMIZE) }
                                )
                            }
                        }

                        FloatingNavCapsule(
                            selectedTab = selectedTab,
                            onSelectTab = { switchTab(it) },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .zIndex(3f)
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getStringExtra(EXTRA_OPEN_TAB) == "customize") {
            pendingOpenTab.value = NoxTab.CUSTOMIZE
        }
    }

    override fun onStart() {
        super.onStart()
        NoxAppLifecycle.mainStarted = true
        ChargingDiagnostics.record(this, "LIFECYCLE", "MainActivity onStart", DiagnosticOutcome.OK)
    }

    override fun onStop() {
        NoxAppLifecycle.mainStarted = false
        ChargingDiagnostics.record(this, "LIFECYCLE", "MainActivity onStop", DiagnosticOutcome.OK)
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshSystemSignals()
        resumeCheckTrigger.intValue += 1
    }

    companion object {
        const val EXTRA_OPEN_TAB = "extra_open_tab"
    }
}
