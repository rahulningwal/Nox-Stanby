package com.example.standby

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.MainActivity
import com.example.model.BrightnessMode
import com.example.model.OrientationPreference
import com.example.system.AmbientLightMonitor
import com.example.system.ChargingDiagnostics
import com.example.system.ChargingReceiver
import com.example.system.DiagnosticOutcome
import com.example.system.NightModeScheduleHelper
import com.example.system.NoxAppLifecycle
import com.example.system.StandbyActivationScheduler
import com.example.ui.theme.NoxStanbyTheme
import com.example.ui.widgets.WidgetLiveData
import com.example.viewmodel.NoxViewModel
import kotlinx.coroutines.delay

class StandbyActivity : ComponentActivity() {

    private val viewModel: NoxViewModel by viewModels()

    private val internalExitReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == ChargingReceiver.ACTION_EXIT_STANDBY) {
                ChargingDiagnostics.record(
                    this@StandbyActivity,
                    "STANDBY",
                    "Closing on ACTION_EXIT_STANDBY",
                    DiagnosticOutcome.OK
                )
                finish()
            }
        }
    }

    private val powerDisconnectReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_POWER_DISCONNECTED) {
                NoxAppLifecycle.autoLaunchSuppressedForCurrentCharge = false
                if (viewModel.prefs.value.exitOnDisconnect && !isDreamPreview) {
                    ChargingDiagnostics.record(
                        this@StandbyActivity,
                        "STANDBY",
                        "Closing on direct ACTION_POWER_DISCONNECTED",
                        DiagnosticOutcome.OK
                    )
                    finish()
                }
            }
        }
    }

    private var isDreamPreview = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        isDreamPreview = intent?.getBooleanExtra(EXTRA_DREAM_PREVIEW, false) == true
        StandbyActivationScheduler.cancel(this, "STANDBY_OPENED", silent = true)
        NoxAppLifecycle.markStandbyStarted()
        enableEdgeToEdge()
        configureLockScreenBehavior()
        hideSystemBars()

        ContextCompat.registerReceiver(
            this,
            internalExitReceiver,
            IntentFilter(ChargingReceiver.ACTION_EXIT_STANDBY),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        ContextCompat.registerReceiver(
            this,
            powerDisconnectReceiver,
            IntentFilter(Intent.ACTION_POWER_DISCONNECTED),
            ContextCompat.RECEIVER_EXPORTED
        )
        androidx.core.app.NotificationManagerCompat.from(this).cancel(ChargingReceiver.NOTIFICATION_ID)
        ChargingDiagnostics.record(
            this,
            "STANDBY",
            "StandbyActivity created (dreamPreview=$isDreamPreview)",
            DiagnosticOutcome.OK
        )

        setContent {
            NoxStanbyTheme {
                val prefs by viewModel.prefs.collectAsStateWithLifecycle()
                val now by viewModel.now.collectAsStateWithLifecycle()
                val nowMillis by viewModel.nowMillis.collectAsStateWithLifecycle()
                val battery by viewModel.battery.collectAsStateWithLifecycle()
                val ambientLux by viewModel.ambientLux.collectAsStateWithLifecycle()
                val weather by viewModel.cachedWeather.collectAsStateWithLifecycle()
                val alarm by viewModel.alarm.collectAsStateWithLifecycle()
                val calendarEvents by viewModel.calendarEvents.collectAsStateWithLifecycle()
                val hasCalPerm by viewModel.hasCalendarPermission.collectAsStateWithLifecycle()
                val media by viewModel.media.collectAsStateWithLifecycle()
                val timer by viewModel.timerState.collectAsStateWithLifecycle()
                val stopwatch by viewModel.stopwatchState.collectAsStateWithLifecycle()
                val worldClocks by viewModel.worldClockCities.collectAsStateWithLifecycle()

                BackHandler {
                    NoxAppLifecycle.autoLaunchSuppressedForCurrentCharge = true
                    finish()
                }

                var touchLocked by remember(prefs.touchLockDefault) { mutableStateOf(prefs.touchLockDefault) }
                var nightOverride by remember { mutableStateOf<Boolean?>(null) }
                var lastInteractionMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
                var isInactivityDimmed by remember { mutableStateOf(false) }

                val config = LocalConfiguration.current
                val isLandscape = config.orientation == Configuration.ORIENTATION_LANDSCAPE

                val nightModeActive = nightOverride ?: NightModeScheduleHelper.isNightModeActive(
                    prefs = prefs,
                    now = now.toLocalTime(),
                    ambientLux = ambientLux
                )

                // Orientation preference
                LaunchedEffect(prefs.orientationPreference) {
                    requestedOrientation = when (prefs.orientationPreference) {
                        OrientationPreference.AUTO -> ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
                        OrientationPreference.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                        OrientationPreference.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                    }
                }

                // Keep screen awake flag
                LaunchedEffect(prefs.keepScreenAwake) {
                    if (prefs.keepScreenAwake) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                }

                // Inactivity dim & optional screen timeout
                LaunchedEffect(prefs.inactivityDimEnabled, prefs.inactivityDimMinutes, prefs.screenTimeoutMinutes, lastInteractionMillis) {
                    isInactivityDimmed = false
                    while (true) {
                        delay(15_000L)
                        val elapsedMin = (System.currentTimeMillis() - lastInteractionMillis) / 60_000L
                        if (prefs.inactivityDimEnabled && elapsedMin >= prefs.inactivityDimMinutes) {
                            isInactivityDimmed = true
                        }
                        if (prefs.screenTimeoutMinutes > 0 && elapsedMin >= prefs.screenTimeoutMinutes) {
                            finish()
                            break
                        }
                    }
                }

                // Window-only brightness (never modifies global system brightness settings)
                LaunchedEffect(prefs.brightnessMode, prefs.manualBrightness, prefs.nightModeBrightness, nightModeActive, ambientLux, isInactivityDimmed) {
                    val attrs = window.attributes
                    attrs.screenBrightness = when {
                        nightModeActive -> prefs.nightModeBrightness.coerceIn(0.03f, 0.8f)
                        isInactivityDimmed -> 0.08f
                        prefs.brightnessMode == BrightnessMode.MANUAL -> prefs.manualBrightness.coerceIn(0.05f, 1f)
                        prefs.brightnessMode == BrightnessMode.AMBIENT && ambientLux != null ->
                            AmbientLightMonitor.luxToBrightness(ambientLux!!)
                        else -> WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                    }
                    window.attributes = attrs
                }

                DisposableEffect(Unit) {
                    viewModel.startMonitors()
                    onDispose { viewModel.stopMonitors() }
                }

                val liveData = WidgetLiveData(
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
                    worldClocks = worldClocks
                )

                StandbyOverlayContent(
                    prefs = prefs,
                    liveData = liveData,
                    landscape = isLandscape,
                    nightModeActive = nightModeActive,
                    touchLocked = touchLocked,
                    onToggleTouchLock = { touchLocked = !touchLocked },
                    onToggleNightMode = { nightOverride = !nightModeActive },
                    onCycleClock = { step -> viewModel.setClockStyle(nextClockStyle(prefs.clockStyle, step)) },
                    onOpenCustomize = {
                        NoxAppLifecycle.autoLaunchSuppressedForCurrentCharge = true
                        startActivity(
                            Intent(this@StandbyActivity, MainActivity::class.java).apply {
                                putExtra(MainActivity.EXTRA_OPEN_TAB, "customize")
                                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
                            }
                        )
                        finish()
                    },
                    onExitStandby = {
                        NoxAppLifecycle.autoLaunchSuppressedForCurrentCharge = true
                        finish()
                    },
                    onUserActivity = {
                        lastInteractionMillis = System.currentTimeMillis()
                        isInactivityDimmed = false
                    },
                    onToggleTimer = viewModel::toggleTimer,
                    onResetTimer = viewModel::resetTimer,
                    onToggleStopwatch = viewModel::toggleStopwatch,
                    onResetStopwatch = viewModel::resetStopwatch,
                    onMediaPrev = viewModel::mediaPrev,
                    onMediaPlayPause = viewModel::mediaPlayPause,
                    onMediaNext = viewModel::mediaNext,
                    isDreamService = isDreamPreview
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        hideSystemBars()
        viewModel.refreshSystemSignals()
    }

    override fun onStart() {
        super.onStart()
        NoxAppLifecycle.markStandbyStarted()
    }

    override fun onStop() {
        NoxAppLifecycle.markStandbyStopped()
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshSystemSignals()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    override fun onDestroy() {
        NoxAppLifecycle.markStandbyStopped()
        try {
            unregisterReceiver(internalExitReceiver)
        } catch (_: IllegalArgumentException) {
        }
        try {
            unregisterReceiver(powerDisconnectReceiver)
        } catch (_: IllegalArgumentException) {
        }
        super.onDestroy()
    }

    companion object {
        const val EXTRA_DREAM_PREVIEW = "extra_dream_preview"
    }

    @Suppress("DEPRECATION")
    private fun configureLockScreenBehavior() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val attrs = window.attributes
            attrs.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            window.attributes = attrs
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val attrs = window.attributes
            attrs.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            window.attributes = attrs
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    private fun hideSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}
