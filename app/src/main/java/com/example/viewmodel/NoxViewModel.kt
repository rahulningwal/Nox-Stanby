package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.NoxApplication
import com.example.data.CachedWeatherEntity
import com.example.data.CitySearchResult
import com.example.data.ColorPresetEntity
import com.example.data.LayoutPresetEntity
import com.example.data.PresetTransferHelper
import com.example.data.WorldClockCityEntity
import com.example.model.AppThemeMode
import com.example.model.BrightnessMode
import com.example.model.ClockAlignment
import com.example.model.ClockOrientation
import com.example.model.ClockStyle
import com.example.model.DateFormatOption
import com.example.model.NoxPreferences
import com.example.model.resolveWidgetsForClock
import com.example.model.OrientationPreference
import com.example.model.StandbyDoubleTapAction
import com.example.model.StandbyLayoutMode
import com.example.model.TemperatureUnit
import com.example.model.WidgetAlignment
import com.example.model.WidgetInstance
import com.example.model.WidgetSpacing
import com.example.model.WidgetType
import com.example.system.ActiveMediaState
import com.example.system.AlarmMonitor
import com.example.system.BatteryState
import com.example.system.CalendarMonitor
import com.example.system.ChargingMonitorService
import com.example.system.MediaSessionBridge
import com.example.system.NextAlarmInfo
import com.example.system.StopwatchState
import com.example.system.TimerState
import com.example.system.UpcomingCalendarEvent
import com.example.system.PowerEvent
import com.example.system.PendingActivationState
import com.example.system.StandbyActivationScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.util.UUID

class NoxViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as NoxApplication).container
    private val prefsRepo = container.preferencesRepository
    private val localRepo = container.localRepository
    private val weatherRepo = container.weatherRepository

    private val _optimisticClockStyle = MutableStateFlow<ClockStyle?>(null)
    private val _optimisticStandbyScale = MutableStateFlow<Float?>(null)
    private val _optimisticSwipeTutorialDone = MutableStateFlow(false)
    private val _prefsLoaded = MutableStateFlow(false)
    val prefsLoaded: StateFlow<Boolean> = _prefsLoaded.asStateFlow()

    val prefs: StateFlow<NoxPreferences> = combine(
        prefsRepo.preferencesFlow.onEach { _prefsLoaded.value = true },
        _optimisticClockStyle,
        _optimisticStandbyScale,
        _optimisticSwipeTutorialDone
    ) { persisted, optimisticStyle, optimisticScale, optimisticTutorialDone ->
        val activeStyle = optimisticStyle ?: persisted.clockStyle
        val activeWidgets = resolveWidgetsForClock(
            style = activeStyle,
            defaultWidgets = persisted.defaultWidgets,
            overrides = persisted.clockWidgetOverrides
        )
        persisted.copy(
            clockStyle = activeStyle,
            widgets = activeWidgets,
            standbyUnifiedScale = optimisticScale ?: persisted.standbyUnifiedScale,
            hasCompletedSwipeTutorial = persisted.hasCompletedSwipeTutorial || optimisticTutorialDone
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), NoxPreferences())

    val battery: StateFlow<BatteryState> = container.batteryMonitor.state
    val powerEvents: SharedFlow<PowerEvent> = container.batteryMonitor.powerEvents
    val pendingActivation: StateFlow<PendingActivationState> = StandbyActivationScheduler.pending
    val ambientLux: StateFlow<Float?> = container.ambientLightMonitor.lux
    val ambientSensorSupported: Boolean = container.ambientLightMonitor.isSupported
    val cachedWeather: StateFlow<CachedWeatherEntity?> = localRepo.cachedWeather
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val layoutPresets: StateFlow<List<LayoutPresetEntity>> = localRepo.layoutPresets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val customColors: StateFlow<List<ColorPresetEntity>> = localRepo.customColors
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val worldClockCities: StateFlow<List<WorldClockCityEntity>> = localRepo.worldClockCities
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val media: StateFlow<ActiveMediaState> = MediaSessionBridge.state
    val timerState: StateFlow<TimerState> = container.timerStopwatch.timer
    val stopwatchState: StateFlow<StopwatchState> = container.timerStopwatch.stopwatch

    private val _now = MutableStateFlow(LocalDateTime.now())
    val now: StateFlow<LocalDateTime> = _now.asStateFlow()

    private val _nowMillis = MutableStateFlow(System.currentTimeMillis())
    val nowMillis: StateFlow<Long> = _nowMillis.asStateFlow()

    private val _alarm = MutableStateFlow(AlarmMonitor.getNextAlarm(application, false))
    val alarm: StateFlow<NextAlarmInfo> = _alarm.asStateFlow()

    private val _calendarEvents = MutableStateFlow<List<UpcomingCalendarEvent>>(emptyList())
    val calendarEvents: StateFlow<List<UpcomingCalendarEvent>> = _calendarEvents.asStateFlow()

    private val _hasCalendarPermission = MutableStateFlow(CalendarMonitor.hasPermission(application))
    val hasCalendarPermission: StateFlow<Boolean> = _hasCalendarPermission.asStateFlow()

    private val _weatherLoading = MutableStateFlow(false)
    val weatherLoading: StateFlow<Boolean> = _weatherLoading.asStateFlow()

    private val _weatherStatusMessage = MutableStateFlow<String?>(null)
    val weatherStatusMessage: StateFlow<String?> = _weatherStatusMessage.asStateFlow()

    private val _cityResults = MutableStateFlow<List<CitySearchResult>>(emptyList())
    val cityResults: StateFlow<List<CitySearchResult>> = _cityResults.asStateFlow()

    private var activeMonitorClients = 0
    private var tickerJob: Job? = null
    private var syncJob: Job? = null

    init {
        refreshWeather()
    }

    fun startMonitors() {
        activeMonitorClients += 1
        container.batteryMonitor.start()
        container.ambientLightMonitor.start()
        if (tickerJob?.isActive != true) {
            tickerJob = viewModelScope.launch {
                while (true) {
                    _now.value = LocalDateTime.now()
                    _nowMillis.value = System.currentTimeMillis()
                    delay(1000L)
                }
            }
        }
        if (syncJob?.isActive != true) {
            syncJob = viewModelScope.launch {
                while (true) {
                    refreshSystemSignals()
                    delay(60_000L)
                }
            }
        }
    }

    fun stopMonitors() {
        if (activeMonitorClients > 0) activeMonitorClients -= 1
        container.batteryMonitor.stop()
        container.ambientLightMonitor.stop()
        if (activeMonitorClients == 0) {
            tickerJob?.cancel()
            tickerJob = null
            syncJob?.cancel()
            syncJob = null
        }
    }

    fun refreshBatteryState(): BatteryState = container.batteryMonitor.refreshNow()

    fun refreshSystemSignals() {
        val ctx = getApplication<Application>()
        container.batteryMonitor.refreshNow()
        val is24 = prefs.value.is24Hour
        viewModelScope.launch {
            val nextAlarm = withContext(Dispatchers.IO) { AlarmMonitor.getNextAlarm(ctx, is24) }
            _alarm.value = nextAlarm
            val hasCal = CalendarMonitor.hasPermission(ctx)
            _hasCalendarPermission.value = hasCal
            _calendarEvents.value = if (hasCal) {
                withContext(Dispatchers.IO) { CalendarMonitor.loadUpcomingEvents(ctx, is24) }
            } else {
                emptyList()
            }
            MediaSessionBridge.refresh(ctx)
        }
    }

    // App theme
    fun setAppThemeMode(mode: AppThemeMode) = viewModelScope.launch { prefsRepo.setAppThemeMode(mode) }

    // Clock & preview controls
    fun setClockStyle(style: ClockStyle) {
        _optimisticClockStyle.value = style
        viewModelScope.launch { prefsRepo.setClockStyle(style) }
    }
    fun cycleClockStyle(step: Int) {
        val entries = ClockStyle.entries
        val current = _optimisticClockStyle.value ?: prefs.value.clockStyle
        val currentIdx = entries.indexOf(current).takeIf { it >= 0 } ?: 0
        val next = entries[(currentIdx + step + entries.size) % entries.size]
        _optimisticClockStyle.value = next
        viewModelScope.launch { prefsRepo.setClockStyle(next) }
    }
    fun setClockOrientation(orientation: ClockOrientation) = viewModelScope.launch { prefsRepo.setClockOrientation(orientation) }
    fun setIs24Hour(v: Boolean) = viewModelScope.launch {
        prefsRepo.setIs24Hour(v)
        _alarm.value = AlarmMonitor.getNextAlarm(getApplication(), v)
    }
    fun setShowSeconds(v: Boolean) = viewModelScope.launch { prefsRepo.setShowSeconds(v) }
    fun setShowAmPm(v: Boolean) = viewModelScope.launch { prefsRepo.setShowAmPm(v) }
    fun setClockScale(scale: Float) = viewModelScope.launch { prefsRepo.setClockScale(scale) }
    fun setStandbyUnifiedScale(scale: Float) {
        val clamped = scale.coerceIn(0.65f, 1.40f)
        _optimisticStandbyScale.value = clamped
        viewModelScope.launch { prefsRepo.setStandbyUnifiedScale(clamped) }
    }
    fun setClockOffset(x: Float, y: Float) = viewModelScope.launch { prefsRepo.setClockOffset(x, y) }
    fun setClockColor(hex: String) = viewModelScope.launch { prefsRepo.setClockColor(hex) }
    fun setClockOpacity(v: Float) = viewModelScope.launch { prefsRepo.setClockOpacity(v) }
    fun setClockGlowEnabled(v: Boolean) = viewModelScope.launch { prefsRepo.setClockGlowEnabled(v) }
    fun setClockLetterSpacing(v: Float) = viewModelScope.launch { prefsRepo.setClockLetterSpacing(v) }
    fun setClockAlignment(v: ClockAlignment) = viewModelScope.launch { prefsRepo.setClockAlignment(v) }
    fun setStandbyLayoutMode(v: StandbyLayoutMode) = viewModelScope.launch { prefsRepo.setStandbyLayoutMode(v) }
    fun setShowStandbyDivider(v: Boolean) = viewModelScope.launch { prefsRepo.setShowStandbyDivider(v) }
    fun setWidgetSpacing(v: WidgetSpacing) = viewModelScope.launch { prefsRepo.setWidgetSpacing(v) }
    fun setStandbyPaddingDp(v: Int) = viewModelScope.launch { prefsRepo.setStandbyPaddingDp(v) }
    fun setStandbyClockRatio(v: Float) = viewModelScope.launch { prefsRepo.setStandbyClockRatio(v) }
    fun setSwapClockWidgets(v: Boolean) = viewModelScope.launch { prefsRepo.setSwapClockWidgets(v) }
    fun setLowBatteryRedTint(v: Boolean) = viewModelScope.launch { prefsRepo.setLowBatteryRedTint(v) }
    fun setStandbyDoubleTapAction(v: StandbyDoubleTapAction) = viewModelScope.launch { prefsRepo.setStandbyDoubleTapAction(v) }
    fun setPreviewLandscape(v: Boolean) = viewModelScope.launch { prefsRepo.setPreviewLandscape(v) }
    fun markSwipeTutorialCompleted() {
        _optimisticSwipeTutorialDone.value = true
        viewModelScope.launch { prefsRepo.setSwipeTutorialCompleted(true) }
    }

    // Color actions
    fun applyColorToAll(hex: String) = viewModelScope.launch {
        val style = _optimisticClockStyle.value ?: prefs.value.clockStyle
        prefsRepo.applyColorToAll(style, hex, prefs.value.widgets)
    }
    fun resetColors() = viewModelScope.launch {
        val style = _optimisticClockStyle.value ?: prefs.value.clockStyle
        prefsRepo.resetColorsToDefault(style, prefs.value.widgets)
    }
    fun saveCustomColor(hex: String, name: String) = viewModelScope.launch {
        localRepo.saveCustomColor(hex, name)
        prefsRepo.recordRecentColor(hex)
    }
    fun deleteCustomColor(hex: String) = viewModelScope.launch {
        localRepo.deleteCustomColor(hex)
    }

    // Widget CRUD & customization (saved per clock face for clock-only font faces)
    private fun activeClockStyle(): ClockStyle = _optimisticClockStyle.value ?: prefs.value.clockStyle

    fun addWidget(type: WidgetType) = viewModelScope.launch {
        val style = activeClockStyle()
        val list = prefs.value.widgets.toMutableList()
        list.add(
            WidgetInstance(
                id = "w_${type.id}_${UUID.randomUUID().toString().take(6)}",
                typeId = type.id,
                order = list.size,
                colorHex = prefs.value.clockColorHex
            )
        )
        prefsRepo.saveWidgets(style, list)
    }

    fun removeWidget(id: String) = viewModelScope.launch {
        val style = activeClockStyle()
        prefsRepo.saveWidgets(style, prefs.value.widgets.filterNot { it.id == id })
    }

    fun moveWidget(id: String, delta: Int) = viewModelScope.launch {
        val style = activeClockStyle()
        val sorted = prefs.value.widgets.sortedBy { it.order }.toMutableList()
        val idx = sorted.indexOfFirst { it.id == id }
        if (idx < 0) return@launch
        val target = (idx + delta).coerceIn(0, sorted.lastIndex)
        if (idx == target) return@launch
        val item = sorted.removeAt(idx)
        sorted.add(target, item)
        prefsRepo.saveWidgets(style, sorted)
    }

    fun reorderWidget(fromIndex: Int, toIndex: Int) = viewModelScope.launch {
        val style = activeClockStyle()
        val sorted = prefs.value.widgets.sortedBy { it.order }.toMutableList()
        if (fromIndex !in sorted.indices || toIndex !in sorted.indices || fromIndex == toIndex) return@launch
        val item = sorted.removeAt(fromIndex)
        sorted.add(toIndex, item)
        prefsRepo.saveWidgets(style, sorted)
    }

    fun updateWidget(id: String, transform: (WidgetInstance) -> WidgetInstance) = viewModelScope.launch {
        val style = activeClockStyle()
        val updated = prefs.value.widgets.map { if (it.id == id) transform(it) else it }
        prefsRepo.saveWidgets(style, updated)
    }

    fun toggleWidgetVisibility(id: String) = updateWidget(id) {
        it.copy(visible = !it.visible)
    }

    fun setWidgetColor(id: String, hex: String) = viewModelScope.launch {
        updateWidget(id) { it.copy(colorHex = hex.uppercase()) }
        prefsRepo.recordRecentColor(hex)
    }

    fun setWidgetAlignment(id: String, align: WidgetAlignment) = updateWidget(id) {
        it.copy(alignmentId = align.id)
    }

    fun setWidgetDateFormat(id: String, format: DateFormatOption) = updateWidget(id) {
        it.copy(dateFormatId = format.id)
    }

    fun resetCurrentClockWidgets() = viewModelScope.launch {
        prefsRepo.resetWidgetsForClock(activeClockStyle())
    }

    // Layout Presets
    fun saveLayoutPreset(name: String) = viewModelScope.launch {
        val p = prefs.value
        localRepo.saveLayoutPreset(
            LayoutPresetEntity(
                name = name.trim().ifBlank { "Preset ${layoutPresets.value.size + 1}" },
                clockStyleId = p.clockStyle.id,
                clockColorHex = p.clockColorHex,
                clockScale = p.clockScale,
                is24Hour = p.is24Hour,
                showSeconds = p.showSeconds,
                showAmPm = p.showAmPm,
                widgetsJson = prefsRepo.encodeWidgets(p.widgets)
            )
        )
    }

    fun applyLayoutPreset(preset: LayoutPresetEntity) {
        _optimisticClockStyle.value = null
        _optimisticStandbyScale.value = null
        viewModelScope.launch { prefsRepo.applyLayoutPreset(preset) }
    }

    fun deleteLayoutPreset(id: Int) = viewModelScope.launch {
        localRepo.deleteLayoutPreset(id)
    }

    fun exportPresetsJson(): String {
        val p = prefs.value
        return PresetTransferHelper.exportToJson(
            presets = layoutPresets.value,
            currentPrefs = p,
            encodeCurrentWidgets = { prefsRepo.encodeWidgets(p.widgets) }
        )
    }

    fun importPresetsJson(rawJson: String, onComplete: (Result<Int>) -> Unit) = viewModelScope.launch {
        val parsed = PresetTransferHelper.importFromJson(rawJson)
        parsed.onSuccess { imported ->
            imported.forEach { localRepo.saveLayoutPreset(it) }
            onComplete(Result.success(imported.size))
        }.onFailure { err ->
            onComplete(Result.failure(err))
        }
    }

    fun resetLayoutToDefault() {
        _optimisticClockStyle.value = null
        _optimisticStandbyScale.value = null
        viewModelScope.launch { prefsRepo.resetLayoutToDefault() }
    }

    // World Clock Cities
    fun addWorldClock(city: String, zoneId: String) = viewModelScope.launch {
        if (city.isNotBlank() && zoneId.isNotBlank()) {
            localRepo.addWorldClock(city, zoneId)
        }
    }

    fun removeWorldClock(id: Int) = viewModelScope.launch {
        localRepo.removeWorldClock(id)
    }

    // Weather
    fun searchCities(query: String) = viewModelScope.launch {
        weatherRepo.searchCities(query)
            .onSuccess { _cityResults.value = it }
            .onFailure { _cityResults.value = emptyList() }
    }

    fun selectWeatherCity(result: CitySearchResult) = viewModelScope.launch {
        prefsRepo.setWeatherCity(result.city, result.latitude, result.longitude)
        prefsRepo.setWeatherUseLocation(false)
        _cityResults.value = emptyList()
        refreshWeather(result.city, result.latitude, result.longitude)
    }

    fun setWeatherUnit(unit: TemperatureUnit) = viewModelScope.launch {
        prefsRepo.setWeatherUnit(unit)
    }

    fun setWeatherUseLocation(enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setWeatherUseLocation(enabled)
        if (enabled) refreshWeatherFromLocation()
    }

    fun refreshWeather(
        city: String = prefs.value.weatherCity,
        lat: Double = prefs.value.weatherLat,
        lon: Double = prefs.value.weatherLon
    ) = viewModelScope.launch {
        _weatherLoading.value = true
        _weatherStatusMessage.value = null
        val result = weatherRepo.refreshWeather(city, lat, lon)
        _weatherLoading.value = false
        result.onSuccess {
            _weatherStatusMessage.value = "Updated · ${it.city}"
        }.onFailure {
            _weatherStatusMessage.value = "Offline — using cached weather"
        }
    }

    @Suppress("MissingPermission")
    fun refreshWeatherFromLocation() {
        val ctx = getApplication<Application>()
        val granted = ContextCompat.checkSelfPermission(
            ctx,
            android.Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            _weatherStatusMessage.value = "Location permission required"
            return
        }
        val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return
        val loc = try {
            lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                ?: lm.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER)
                ?: lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
        } catch (_: SecurityException) {
            null
        }
        if (loc != null) {
            refreshWeather("LOCAL", loc.latitude, loc.longitude)
        } else {
            refreshWeather()
        }
    }

    // Timer, Stopwatch & Media controls
    fun toggleTimer() = container.timerStopwatch.toggleTimer()
    fun resetTimer() = container.timerStopwatch.resetTimer()
    fun setTimerDuration(seconds: Int) {
        container.timerStopwatch.setTimerDuration(seconds)
        viewModelScope.launch { prefsRepo.setTimerDefaultSeconds(seconds) }
    }
    fun currentTimerRemaining(): Long = container.timerStopwatch.currentTimerRemainingMillis(_nowMillis.value)
    fun toggleStopwatch() = container.timerStopwatch.toggleStopwatch()
    fun resetStopwatch() = container.timerStopwatch.resetStopwatch()
    fun currentStopwatchElapsed(): Long = container.timerStopwatch.currentStopwatchElapsedMillis(_nowMillis.value)
    fun mediaPrev() = MediaSessionBridge.skipPrevious()
    fun mediaPlayPause() = MediaSessionBridge.togglePlayPause()
    fun mediaNext() = MediaSessionBridge.skipNext()

    // General & Display Settings
    fun setStandbyEnabled(v: Boolean) = viewModelScope.launch {
        prefsRepo.setStandbyEnabled(v)
        val app = getApplication<Application>()
        if (!v) {
            StandbyActivationScheduler.cancel(app, "STANDBY_DISABLED")
            ChargingMonitorService.stop(app)
        } else if (prefs.value.backgroundMonitorEnabled && prefs.value.launchOnCharging) {
            ChargingMonitorService.start(app)
        }
    }
    fun setLaunchOnCharging(v: Boolean) = viewModelScope.launch {
        prefsRepo.setLaunchOnCharging(v)
        val app = getApplication<Application>()
        if (!v) {
            StandbyActivationScheduler.cancel(app, "LAUNCH_ON_CHARGING_DISABLED")
            ChargingMonitorService.stop(app)
        } else if (prefs.value.backgroundMonitorEnabled && prefs.value.standbyEnabled) {
            ChargingMonitorService.start(app)
        }
    }
    fun setActivationDelaySeconds(seconds: Int) = viewModelScope.launch {
        prefsRepo.setActivationDelaySeconds(seconds)
    }
    fun setExitOnDisconnect(v: Boolean) = viewModelScope.launch { prefsRepo.setExitOnDisconnect(v) }
    fun setBackgroundMonitorEnabled(v: Boolean) = viewModelScope.launch {
        prefsRepo.setBackgroundMonitorEnabled(v)
        val app = getApplication<Application>()
        if (v && prefs.value.standbyEnabled && prefs.value.launchOnCharging) {
            ChargingMonitorService.start(app)
        } else {
            ChargingMonitorService.stop(app)
        }
    }
    fun setAdvancedBackgroundLaunch(v: Boolean) = viewModelScope.launch {
        prefsRepo.setAdvancedBackgroundLaunch(v)
    }
    fun setKeepScreenAwake(v: Boolean) = viewModelScope.launch { prefsRepo.setKeepScreenAwake(v) }
    fun setScreenTimeoutMinutes(v: Int) = viewModelScope.launch { prefsRepo.setScreenTimeoutMinutes(v) }
    fun setOrientationPreference(v: OrientationPreference) = viewModelScope.launch { prefsRepo.setOrientationPreference(v) }
    fun setHapticFeedback(v: Boolean) = viewModelScope.launch { prefsRepo.setHapticFeedback(v) }
    fun setTouchLockDefault(v: Boolean) = viewModelScope.launch { prefsRepo.setTouchLockDefault(v) }
    fun setBrightnessMode(v: BrightnessMode) = viewModelScope.launch { prefsRepo.setBrightnessMode(v) }
    fun setManualBrightness(v: Float) = viewModelScope.launch { prefsRepo.setManualBrightness(v) }
    fun setInactivityDim(v: Boolean) = viewModelScope.launch { prefsRepo.setInactivityDim(v) }
    fun setInactivityDimMinutes(v: Int) = viewModelScope.launch { prefsRepo.setInactivityDimMinutes(v) }
    fun setNightModeEnabled(v: Boolean) = viewModelScope.launch { prefsRepo.setNightModeEnabled(v) }
    fun setNightModeRedMono(v: Boolean) = viewModelScope.launch { prefsRepo.setNightModeRedMono(v) }
    fun setNightModeBrightness(v: Float) = viewModelScope.launch { prefsRepo.setNightModeBrightness(v) }
    fun setNightModeScheduled(v: Boolean) = viewModelScope.launch { prefsRepo.setNightModeScheduled(v) }
    fun setNightModeSchedule(sh: Int, sm: Int, eh: Int, em: Int) = viewModelScope.launch {
        prefsRepo.setNightModeSchedule(sh, sm, eh, em)
    }
    fun setNightModeAmbientAuto(v: Boolean) = viewModelScope.launch { prefsRepo.setNightModeAmbientAuto(v) }
    fun setBurnInProtection(v: Boolean) = viewModelScope.launch { prefsRepo.setBurnInProtection(v) }
    fun setBurnInIntervalSeconds(sec: Int) = viewModelScope.launch { prefsRepo.setBurnInIntervalSeconds(sec) }
}
