package com.example.standby

import android.content.res.Configuration
import android.os.Build
import android.service.dreams.DreamService
import android.view.WindowManager
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalConfiguration
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.NoxApplication
import com.example.model.BrightnessMode
import com.example.model.NoxPreferences
import com.example.system.AlarmMonitor
import com.example.system.AmbientLightMonitor
import com.example.system.CalendarMonitor
import com.example.system.ChargingDiagnostics
import com.example.system.DiagnosticOutcome
import com.example.system.MediaSessionBridge
import com.example.system.NightModeScheduleHelper
import com.example.system.NoxAppLifecycle
import com.example.system.UpcomingCalendarEvent
import com.example.ui.theme.NoxStanbyTheme
import com.example.ui.widgets.WidgetLiveData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDateTime

class NoxDreamService : DreamService(), LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateController = SavedStateRegistryController.create(this)
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var monitorsStarted = false

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

    override fun onCreate() {
        super.onCreate()
        savedStateController.performRestore(null)
        lifecycleRegistry.currentState = Lifecycle.State.CREATED
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isInteractive = true
        isFullscreen = true
        isScreenBright = true

        window?.let { win ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val attrs = win.attributes
                attrs.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                win.attributes = attrs
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val attrs = win.attributes
                attrs.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                win.attributes = attrs
            }
        }

        val container = (application as NoxApplication).container
        if (!monitorsStarted) {
            container.batteryMonitor.start()
            container.ambientLightMonitor.start()
            monitorsStarted = true
        }
        MediaSessionBridge.refresh(this)

        window?.decorView?.let { decor ->
            decor.setViewTreeLifecycleOwner(this@NoxDreamService)
            decor.setViewTreeViewModelStoreOwner(this@NoxDreamService)
            decor.setViewTreeSavedStateRegistryOwner(this@NoxDreamService)
        }

        ChargingDiagnostics.record(this, "DREAM", "DreamService attached to window", DiagnosticOutcome.OK)

        val composeView = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@NoxDreamService)
            setViewTreeViewModelStoreOwner(this@NoxDreamService)
            setViewTreeSavedStateRegistryOwner(this@NoxDreamService)
            setContent {
                NoxStanbyTheme {
                    val prefs by container.preferencesRepository.preferencesFlow
                        .collectAsStateWithLifecycle(initialValue = NoxPreferences())
                    val battery by container.batteryMonitor.state.collectAsStateWithLifecycle()
                    val ambientLux by container.ambientLightMonitor.lux.collectAsStateWithLifecycle()
                    val weather by container.localRepository.cachedWeather.collectAsStateWithLifecycle(initialValue = null)
                    val worldClocks by container.localRepository.worldClockCities.collectAsStateWithLifecycle(initialValue = emptyList())
                    val media by MediaSessionBridge.state.collectAsStateWithLifecycle()
                    val timer by container.timerStopwatch.timer.collectAsStateWithLifecycle()
                    val stopwatch by container.timerStopwatch.stopwatch.collectAsStateWithLifecycle()

                    var now by remember { mutableStateOf(LocalDateTime.now()) }
                    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
                    var touchLocked by remember(prefs.touchLockDefault) { mutableStateOf(prefs.touchLockDefault) }
                    var nightOverride by remember { mutableStateOf<Boolean?>(null) }
                    var lastInteractionMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
                    var isInactivityDimmed by remember { mutableStateOf(false) }
                    var calEvents by remember { mutableStateOf<List<UpcomingCalendarEvent>>(emptyList()) }

                    LaunchedEffect(Unit) {
                        while (true) {
                            now = LocalDateTime.now()
                            nowMillis = System.currentTimeMillis()
                            delay(1000L)
                        }
                    }

                    val hasCal = CalendarMonitor.hasPermission(this@NoxDreamService)
                    LaunchedEffect(hasCal, now.hour, prefs.is24Hour) {
                        calEvents = if (hasCal) {
                            withContext(Dispatchers.IO) {
                                CalendarMonitor.loadUpcomingEvents(this@NoxDreamService, prefs.is24Hour)
                            }
                        } else {
                            emptyList()
                        }
                    }

                    val config = LocalConfiguration.current
                    val landscape = config.orientation == Configuration.ORIENTATION_LANDSCAPE
                    val nightMode = nightOverride ?: NightModeScheduleHelper.isNightModeActive(
                        prefs = prefs,
                        now = now.toLocalTime(),
                        ambientLux = ambientLux
                    )

                    LaunchedEffect(prefs.keepScreenAwake) {
                        window?.let { win ->
                            if (prefs.keepScreenAwake) {
                                win.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                            } else {
                                win.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                            }
                        }
                    }

                    LaunchedEffect(prefs.inactivityDimEnabled, prefs.inactivityDimMinutes, lastInteractionMillis) {
                        isInactivityDimmed = false
                        while (true) {
                            delay(15_000L)
                            val elapsedMin = (System.currentTimeMillis() - lastInteractionMillis) / 60_000L
                            if (prefs.inactivityDimEnabled && elapsedMin >= prefs.inactivityDimMinutes) {
                                isInactivityDimmed = true
                            }
                        }
                    }

                    LaunchedEffect(
                        prefs.brightnessMode,
                        prefs.manualBrightness,
                        prefs.nightModeBrightness,
                        nightMode,
                        ambientLux,
                        isInactivityDimmed
                    ) {
                        isScreenBright = !nightMode && !isInactivityDimmed
                        window?.let { win ->
                            val attrs = win.attributes
                            attrs.screenBrightness = when {
                                nightMode -> prefs.nightModeBrightness.coerceIn(0.03f, 0.8f)
                                isInactivityDimmed -> 0.08f
                                prefs.brightnessMode == BrightnessMode.MANUAL -> prefs.manualBrightness.coerceIn(0.05f, 1f)
                                prefs.brightnessMode == BrightnessMode.AMBIENT && ambientLux != null ->
                                    AmbientLightMonitor.luxToBrightness(ambientLux!!)
                                else -> WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                            }
                            win.attributes = attrs
                        }
                    }

                    val alarm = remember(now.minute, prefs.is24Hour) {
                        AlarmMonitor.getNextAlarm(this@NoxDreamService, prefs.is24Hour)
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
                        calendarEvents = calEvents,
                        hasCalendarPermission = hasCal,
                        media = media,
                        timer = timer,
                        timerRemainingMillis = container.timerStopwatch.currentTimerRemainingMillis(nowMillis),
                        stopwatch = stopwatch,
                        stopwatchElapsedMillis = container.timerStopwatch.currentStopwatchElapsedMillis(nowMillis),
                        worldClocks = worldClocks
                    )

                    StandbyOverlayContent(
                        prefs = prefs,
                        liveData = liveData,
                        landscape = landscape,
                        nightModeActive = nightMode,
                        touchLocked = touchLocked,
                        onToggleTouchLock = { touchLocked = !touchLocked },
                        onToggleNightMode = { nightOverride = !nightMode },
                        onCycleClock = { step ->
                            serviceScope.launch {
                                container.preferencesRepository.setClockStyle(nextClockStyle(prefs.clockStyle, step))
                            }
                        },
                        onOpenCustomize = { finish() },
                        onExitStandby = { finish() },
                        onUserActivity = {
                            lastInteractionMillis = System.currentTimeMillis()
                            isInactivityDimmed = false
                        },
                        onToggleTimer = container.timerStopwatch::toggleTimer,
                        onResetTimer = container.timerStopwatch::resetTimer,
                        onToggleStopwatch = container.timerStopwatch::toggleStopwatch,
                        onResetStopwatch = container.timerStopwatch::resetStopwatch,
                        onMediaPrev = MediaSessionBridge::skipPrevious,
                        onMediaPlayPause = MediaSessionBridge::togglePlayPause,
                        onMediaNext = MediaSessionBridge::skipNext,
                        isDreamService = true
                    )
                }
            }
        }

        setContentView(composeView)
        lifecycleRegistry.currentState = Lifecycle.State.RESUMED
    }

    override fun onDreamingStarted() {
        super.onDreamingStarted()
        NoxAppLifecycle.dreamActive = true
        ChargingDiagnostics.record(this, "DREAM", "DreamService started by system", DiagnosticOutcome.OK)
    }

    override fun onDreamingStopped() {
        NoxAppLifecycle.dreamActive = false
        ChargingDiagnostics.record(this, "DREAM", "DreamService stopped", DiagnosticOutcome.OK)
        lifecycleRegistry.currentState = Lifecycle.State.CREATED
        stopMonitorsIfNeeded()
        super.onDreamingStopped()
    }

    override fun onDestroy() {
        NoxAppLifecycle.dreamActive = false
        ChargingDiagnostics.record(this, "DREAM", "DreamService destroyed", DiagnosticOutcome.OK)
        stopMonitorsIfNeeded()
        lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
        serviceScope.cancel()
        store.clear()
        super.onDestroy()
    }

    private fun stopMonitorsIfNeeded() {
        if (!monitorsStarted) return
        val container = (application as NoxApplication).container
        container.batteryMonitor.stop()
        container.ambientLightMonitor.stop()
        monitorsStarted = false
    }
}
