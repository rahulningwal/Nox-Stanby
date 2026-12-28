package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.ActivationDelayOption
import com.example.model.AppThemeMode
import com.example.model.BrightnessMode
import com.example.model.ClockAlignment
import com.example.model.ClockOrientation
import com.example.model.ClockStyle
import com.example.model.DefaultWidgets
import com.example.model.NoxPreferences
import com.example.model.OrientationPreference
import com.example.model.StandbyDoubleTapAction
import com.example.model.StandbyLayoutMode
import com.example.model.TemperatureUnit
import com.example.model.WidgetInstance
import com.example.model.WidgetSpacing
import com.example.model.migrateClockWidgetMap
import com.example.model.resolveWidgetsForClock
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.noxDataStore: DataStore<Preferences> by preferencesDataStore(name = "nox_stanby_prefs")

class PreferencesRepository(private val context: Context) {

    private val moshi = Moshi.Builder().build()
    private val widgetListType = Types.newParameterizedType(List::class.java, WidgetInstance::class.java)
    private val widgetAdapter = moshi.adapter<List<WidgetInstance>>(widgetListType)
    private val widgetMapType = Types.newParameterizedType(Map::class.java, String::class.java, widgetListType)
    private val widgetMapAdapter = moshi.adapter<Map<String, List<WidgetInstance>>>(widgetMapType)

    private object Keys {
        val APP_THEME_MODE = stringPreferencesKey("app_theme_mode")
        val CLOCK_STYLE = stringPreferencesKey("clock_style")
        val CLOCK_ORIENTATION = stringPreferencesKey("clock_orientation")
        val IS_24_HOUR = booleanPreferencesKey("is_24_hour")
        val SHOW_SECONDS = booleanPreferencesKey("show_seconds")
        val SHOW_AM_PM = booleanPreferencesKey("show_am_pm")
        val CLOCK_SCALE = floatPreferencesKey("clock_scale")
        val STANDBY_UNIFIED_SCALE = floatPreferencesKey("standby_unified_scale")
        val CLOCK_OFFSET_X = floatPreferencesKey("clock_offset_x")
        val CLOCK_OFFSET_Y = floatPreferencesKey("clock_offset_y")
        val CLOCK_COLOR_HEX = stringPreferencesKey("clock_color_hex")
        val CLOCK_OPACITY = floatPreferencesKey("clock_opacity")
        val CLOCK_GLOW_ENABLED = booleanPreferencesKey("clock_glow_enabled")
        val CLOCK_LETTER_SPACING = floatPreferencesKey("clock_letter_spacing")
        val CLOCK_ALIGNMENT = stringPreferencesKey("clock_alignment")
        val STANDBY_LAYOUT_MODE = stringPreferencesKey("standby_layout_mode")
        val SHOW_STANDBY_DIVIDER = booleanPreferencesKey("show_standby_divider")
        val WIDGET_SPACING = stringPreferencesKey("widget_spacing")
        val STANDBY_PADDING_DP = intPreferencesKey("standby_padding_dp")
        val STANDBY_CLOCK_RATIO = floatPreferencesKey("standby_clock_ratio")
        val SWAP_CLOCK_WIDGETS = booleanPreferencesKey("swap_clock_widgets")
        val LOW_BATTERY_RED_TINT = booleanPreferencesKey("low_battery_red_tint")
        val DOUBLE_TAP_ACTION = stringPreferencesKey("standby_double_tap_action")
        val WIDGETS_JSON = stringPreferencesKey("widgets_json")
        val CLOCK_WIDGET_MAP_JSON = stringPreferencesKey("clock_widget_map_json")
        val PER_CLOCK_WIDGETS_MIGRATED = booleanPreferencesKey("per_clock_widgets_migrated")
        val UNIQUE_CLOCK_DEFAULTS_APPLIED = booleanPreferencesKey("unique_clock_defaults_applied")
        val RECENT_COLORS = stringPreferencesKey("recent_colors")

        val STANDBY_ENABLED = booleanPreferencesKey("standby_enabled")
        val LAUNCH_ON_CHARGING = booleanPreferencesKey("launch_on_charging")
        val ACTIVATION_DELAY_SECONDS = intPreferencesKey("activation_delay_seconds")
        val EXIT_ON_DISCONNECT = booleanPreferencesKey("exit_on_disconnect")
        val BACKGROUND_MONITOR_ENABLED = booleanPreferencesKey("background_monitor_enabled")
        val ADVANCED_BACKGROUND_LAUNCH = booleanPreferencesKey("advanced_background_launch")
        val KEEP_SCREEN_AWAKE = booleanPreferencesKey("keep_screen_awake")
        val SCREEN_TIMEOUT_MIN = intPreferencesKey("screen_timeout_min")
        val ORIENTATION_PREF = stringPreferencesKey("orientation_pref")
        val PREVIEW_LANDSCAPE = booleanPreferencesKey("preview_landscape")
        val SWIPE_TUTORIAL_COMPLETED = booleanPreferencesKey("swipe_tutorial_completed")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val TOUCH_LOCK_DEFAULT = booleanPreferencesKey("touch_lock_default")

        val BRIGHTNESS_MODE = stringPreferencesKey("brightness_mode")
        val MANUAL_BRIGHTNESS = floatPreferencesKey("manual_brightness")
        val INACTIVITY_DIM = booleanPreferencesKey("inactivity_dim")
        val INACTIVITY_DIM_MIN = intPreferencesKey("inactivity_dim_min")

        val NIGHT_MODE_ENABLED = booleanPreferencesKey("night_mode_enabled")
        val NIGHT_MODE_RED_MONO = booleanPreferencesKey("night_mode_red_mono")
        val NIGHT_MODE_BRIGHTNESS = floatPreferencesKey("night_mode_brightness")
        val NIGHT_MODE_SCHEDULED = booleanPreferencesKey("night_mode_scheduled")
        val NIGHT_START_HOUR = intPreferencesKey("night_start_hour")
        val NIGHT_START_MIN = intPreferencesKey("night_start_min")
        val NIGHT_END_HOUR = intPreferencesKey("night_end_hour")
        val NIGHT_END_MIN = intPreferencesKey("night_end_min")
        val NIGHT_AMBIENT_AUTO = booleanPreferencesKey("night_ambient_auto")
        val NIGHT_AMBIENT_LUX = floatPreferencesKey("night_ambient_lux")

        val BURN_IN_ENABLED = booleanPreferencesKey("burn_in_enabled")
        val BURN_IN_INTERVAL_SEC = intPreferencesKey("burn_in_interval_sec")

        val WEATHER_CITY = stringPreferencesKey("weather_city")
        val WEATHER_LAT = doublePreferencesKey("weather_lat")
        val WEATHER_LON = doublePreferencesKey("weather_lon")
        val WEATHER_USE_LOCATION = booleanPreferencesKey("weather_use_location")
        val WEATHER_UNIT = stringPreferencesKey("weather_unit")
        val TIMER_DEFAULT_SECONDS = intPreferencesKey("timer_default_seconds")
    }

    val preferencesFlow: Flow<NoxPreferences> = context.noxDataStore.data.map { p ->
        val clockStyle = ClockStyle.fromId(p[Keys.CLOCK_STYLE] ?: ClockStyle.NOTHING_DOT_MATRIX.id)
        val defaultWidgets = decodeWidgets(p[Keys.WIDGETS_JSON])
        val clockWidgetOverrides = decodeWidgetMap(p[Keys.CLOCK_WIDGET_MAP_JSON])
        val widgets = resolveWidgetsForClock(clockStyle, defaultWidgets, clockWidgetOverrides)
        val recentRaw = p[Keys.RECENT_COLORS]
        val recent = if (recentRaw.isNullOrBlank()) {
            listOf("#FFFFFF", "#FF3030", "#54DB87", "#62A9FF")
        } else {
            recentRaw.split(",").filter { it.isNotBlank() }.distinct().take(8)
        }

        NoxPreferences(
            appThemeMode = AppThemeMode.fromId(p[Keys.APP_THEME_MODE] ?: AppThemeMode.DARK.id),
            clockStyle = clockStyle,
            clockOrientation = ClockOrientation.fromId(p[Keys.CLOCK_ORIENTATION] ?: ClockOrientation.HORIZONTAL.id),
            is24Hour = p[Keys.IS_24_HOUR] ?: false,
            showSeconds = p[Keys.SHOW_SECONDS] ?: true,
            showAmPm = p[Keys.SHOW_AM_PM] ?: true,
            clockScale = p[Keys.CLOCK_SCALE] ?: 1.0f,
            standbyUnifiedScale = p[Keys.STANDBY_UNIFIED_SCALE] ?: 1.0f,
            clockOffsetX = p[Keys.CLOCK_OFFSET_X] ?: 0f,
            clockOffsetY = p[Keys.CLOCK_OFFSET_Y] ?: 0f,
            clockColorHex = p[Keys.CLOCK_COLOR_HEX] ?: "#FFFFFF",
            clockOpacity = p[Keys.CLOCK_OPACITY] ?: 1.0f,
            clockGlowEnabled = p[Keys.CLOCK_GLOW_ENABLED] ?: false,
            clockLetterSpacing = p[Keys.CLOCK_LETTER_SPACING] ?: 0f,
            clockAlignment = ClockAlignment.fromId(p[Keys.CLOCK_ALIGNMENT] ?: ClockAlignment.CENTER.id),
            standbyLayoutMode = StandbyLayoutMode.fromId(p[Keys.STANDBY_LAYOUT_MODE] ?: StandbyLayoutMode.SPLIT.id),
            showStandbyDivider = p[Keys.SHOW_STANDBY_DIVIDER] ?: true,
            widgetSpacing = WidgetSpacing.fromId(p[Keys.WIDGET_SPACING] ?: WidgetSpacing.NORMAL.id),
            standbyPaddingDp = p[Keys.STANDBY_PADDING_DP] ?: 28,
            standbyClockRatio = p[Keys.STANDBY_CLOCK_RATIO] ?: 1.25f,
            swapClockWidgets = p[Keys.SWAP_CLOCK_WIDGETS] ?: false,
            lowBatteryRedTint = p[Keys.LOW_BATTERY_RED_TINT] ?: false,
            standbyDoubleTapAction = StandbyDoubleTapAction.fromId(p[Keys.DOUBLE_TAP_ACTION] ?: StandbyDoubleTapAction.SHOW_CONTROLS.id),
            widgets = widgets,
            defaultWidgets = defaultWidgets,
            clockWidgetOverrides = clockWidgetOverrides,
            recentColorHexes = recent,
            standbyEnabled = p[Keys.STANDBY_ENABLED] ?: true,
            launchOnCharging = p[Keys.LAUNCH_ON_CHARGING] ?: true,
            activationDelaySeconds = ActivationDelayOption.fromSeconds(p[Keys.ACTIVATION_DELAY_SECONDS] ?: 15).seconds,
            exitOnDisconnect = p[Keys.EXIT_ON_DISCONNECT] ?: true,
            backgroundMonitorEnabled = p[Keys.BACKGROUND_MONITOR_ENABLED] ?: false,
            advancedBackgroundLaunch = p[Keys.ADVANCED_BACKGROUND_LAUNCH] ?: false,
            keepScreenAwake = p[Keys.KEEP_SCREEN_AWAKE] ?: true,
            screenTimeoutMinutes = p[Keys.SCREEN_TIMEOUT_MIN] ?: 0,
            orientationPreference = OrientationPreference.fromId(p[Keys.ORIENTATION_PREF] ?: OrientationPreference.AUTO.id),
            previewLandscape = p[Keys.PREVIEW_LANDSCAPE] ?: true,
            hasCompletedSwipeTutorial = p[Keys.SWIPE_TUTORIAL_COMPLETED] ?: false,
            hapticFeedback = p[Keys.HAPTIC_FEEDBACK] ?: true,
            touchLockDefault = p[Keys.TOUCH_LOCK_DEFAULT] ?: false,
            brightnessMode = BrightnessMode.fromId(p[Keys.BRIGHTNESS_MODE] ?: BrightnessMode.SYSTEM.id),
            manualBrightness = p[Keys.MANUAL_BRIGHTNESS] ?: 0.65f,
            inactivityDimEnabled = p[Keys.INACTIVITY_DIM] ?: false,
            inactivityDimMinutes = p[Keys.INACTIVITY_DIM_MIN] ?: 10,
            nightModeEnabled = p[Keys.NIGHT_MODE_ENABLED] ?: false,
            nightModeRedMono = p[Keys.NIGHT_MODE_RED_MONO] ?: true,
            nightModeBrightness = p[Keys.NIGHT_MODE_BRIGHTNESS] ?: 0.15f,
            nightModeScheduled = p[Keys.NIGHT_MODE_SCHEDULED] ?: true,
            nightModeStartHour = p[Keys.NIGHT_START_HOUR] ?: 22,
            nightModeStartMinute = p[Keys.NIGHT_START_MIN] ?: 0,
            nightModeEndHour = p[Keys.NIGHT_END_HOUR] ?: 7,
            nightModeEndMinute = p[Keys.NIGHT_END_MIN] ?: 0,
            nightModeAmbientAuto = p[Keys.NIGHT_AMBIENT_AUTO] ?: false,
            nightModeAmbientThresholdLux = p[Keys.NIGHT_AMBIENT_LUX] ?: 8f,
            burnInProtectionEnabled = p[Keys.BURN_IN_ENABLED] ?: true,
            burnInIntervalSeconds = p[Keys.BURN_IN_INTERVAL_SEC] ?: 60,
            weatherCity = p[Keys.WEATHER_CITY] ?: "San Francisco",
            weatherLat = p[Keys.WEATHER_LAT] ?: 37.7749,
            weatherLon = p[Keys.WEATHER_LON] ?: -122.4194,
            weatherUseLocation = p[Keys.WEATHER_USE_LOCATION] ?: false,
            weatherUnit = TemperatureUnit.fromId(p[Keys.WEATHER_UNIT] ?: "C"),
            timerDefaultSeconds = p[Keys.TIMER_DEFAULT_SECONDS] ?: 300
        )
    }

    fun encodeWidgets(widgets: List<WidgetInstance>): String = widgetAdapter.toJson(widgets)

    fun decodeWidgets(json: String?): List<WidgetInstance> {
        if (json.isNullOrBlank()) return DefaultWidgets.initial()
        return try {
            widgetAdapter.fromJson(json)?.sortedBy { it.order } ?: DefaultWidgets.initial()
        } catch (_: Exception) {
            DefaultWidgets.initial()
        }
    }

    private fun decodeWidgetMap(json: String?): Map<String, List<WidgetInstance>> {
        if (json.isNullOrBlank()) return emptyMap()
        return try {
            widgetMapAdapter.fromJson(json)
                ?.mapValues { (_, list) -> list.sortedBy { it.order } }
                ?: emptyMap()
        } catch (_: Exception) {
            emptyMap()
        }
    }

    /**
     * One-time migration moving legacy shared widgets into independent per-clock-face layouts
     * and upgrading untouched legacy identical defaults to each clock face's unique curated set.
     * Preserves all user-created and customized per-clock widget layouts.
     */
    suspend fun migrateSharedWidgetsIfNeeded() {
        context.noxDataStore.edit { prefs ->
            val alreadyMigrated = prefs[Keys.PER_CLOCK_WIDGETS_MIGRATED] == true
            val uniqueApplied = prefs[Keys.UNIQUE_CLOCK_DEFAULTS_APPLIED] == true
            val currentMap = decodeWidgetMap(prefs[Keys.CLOCK_WIDGET_MAP_JSON])
            if (alreadyMigrated && uniqueApplied && ClockStyle.entries.all { currentMap.containsKey(it.id) }) {
                return@edit
            }
            val legacyShared = decodeWidgets(prefs[Keys.WIDGETS_JSON])
            val migrated = migrateClockWidgetMap(
                legacyShared = legacyShared,
                existingMap = currentMap,
                upgradeLegacyIdentical = !uniqueApplied
            )
            prefs[Keys.CLOCK_WIDGET_MAP_JSON] = widgetMapAdapter.toJson(migrated)
            prefs[Keys.PER_CLOCK_WIDGETS_MIGRATED] = true
            prefs[Keys.UNIQUE_CLOCK_DEFAULTS_APPLIED] = true
        }
    }

    private fun writeWidgetsForStyle(
        prefs: androidx.datastore.preferences.core.MutablePreferences,
        style: ClockStyle,
        ordered: List<WidgetInstance>
    ) {
        val currentMap = decodeWidgetMap(prefs[Keys.CLOCK_WIDGET_MAP_JSON])
        val legacyShared = decodeWidgets(prefs[Keys.WIDGETS_JSON])
        val uniqueApplied = prefs[Keys.UNIQUE_CLOCK_DEFAULTS_APPLIED] == true
        val nextMap = migrateClockWidgetMap(
            legacyShared = legacyShared,
            existingMap = currentMap,
            upgradeLegacyIdentical = !uniqueApplied
        ).toMutableMap()
        nextMap[style.id] = ordered.mapIndexed { idx, w -> w.copy(order = idx) }
        prefs[Keys.CLOCK_WIDGET_MAP_JSON] = widgetMapAdapter.toJson(nextMap)
        prefs[Keys.PER_CLOCK_WIDGETS_MIGRATED] = true
        prefs[Keys.UNIQUE_CLOCK_DEFAULTS_APPLIED] = true
    }

    /** Resets ONLY the given [style]'s widgets to its unique curated default without affecting any other clock face. */
    suspend fun resetWidgetsForClock(style: ClockStyle) {
        val defaults = DefaultWidgets.forClock(style)
        context.noxDataStore.edit { prefs ->
            writeWidgetsForStyle(prefs, style, defaults)
        }
    }

    suspend fun setAppThemeMode(mode: AppThemeMode) {
        context.noxDataStore.edit { it[Keys.APP_THEME_MODE] = mode.id }
    }

    suspend fun setClockStyle(style: ClockStyle) {
        context.noxDataStore.edit { it[Keys.CLOCK_STYLE] = style.id }
    }

    suspend fun setClockOrientation(orientation: ClockOrientation) {
        context.noxDataStore.edit { it[Keys.CLOCK_ORIENTATION] = orientation.id }
    }

    suspend fun setIs24Hour(value: Boolean) {
        context.noxDataStore.edit { it[Keys.IS_24_HOUR] = value }
    }

    suspend fun setShowSeconds(value: Boolean) {
        context.noxDataStore.edit { it[Keys.SHOW_SECONDS] = value }
    }

    suspend fun setShowAmPm(value: Boolean) {
        context.noxDataStore.edit { it[Keys.SHOW_AM_PM] = value }
    }

    suspend fun setClockScale(scale: Float) {
        context.noxDataStore.edit { it[Keys.CLOCK_SCALE] = scale.coerceIn(0.6f, 1.5f) }
    }

    suspend fun setStandbyUnifiedScale(scale: Float) {
        context.noxDataStore.edit { it[Keys.STANDBY_UNIFIED_SCALE] = scale.coerceIn(0.65f, 1.40f) }
    }

    suspend fun setClockOffset(x: Float, y: Float) {
        context.noxDataStore.edit {
            it[Keys.CLOCK_OFFSET_X] = x.coerceIn(-120f, 120f)
            it[Keys.CLOCK_OFFSET_Y] = y.coerceIn(-120f, 120f)
        }
    }

    suspend fun setClockColor(hex: String) {
        val normalized = hex.uppercase()
        context.noxDataStore.edit { prefs ->
            prefs[Keys.CLOCK_COLOR_HEX] = normalized
            appendRecentColor(prefs, normalized)
        }
    }

    suspend fun saveWidgets(style: ClockStyle, widgets: List<WidgetInstance>) {
        val ordered = widgets.mapIndexed { idx, w -> w.copy(order = idx) }
        context.noxDataStore.edit { prefs ->
            writeWidgetsForStyle(prefs, style, ordered)
        }
    }

    suspend fun recordRecentColor(hex: String) {
        val normalized = hex.uppercase()
        context.noxDataStore.edit { prefs -> appendRecentColor(prefs, normalized) }
    }

    private fun appendRecentColor(prefs: androidx.datastore.preferences.core.MutablePreferences, hex: String) {
        val existing = prefs[Keys.RECENT_COLORS]?.split(",")?.filter { it.isNotBlank() } ?: emptyList()
        val updated = (listOf(hex) + existing).distinct().take(8)
        prefs[Keys.RECENT_COLORS] = updated.joinToString(",")
    }

    suspend fun applyColorToAll(style: ClockStyle, hex: String, currentWidgets: List<WidgetInstance>) {
        val normalized = hex.uppercase()
        val updated = currentWidgets.mapIndexed { i, w -> w.copy(colorHex = normalized, order = i) }
        context.noxDataStore.edit { prefs ->
            prefs[Keys.CLOCK_COLOR_HEX] = normalized
            if (updated.isNotEmpty() || !style.defaultsToClockOnly) {
                writeWidgetsForStyle(prefs, style, updated)
            }
            appendRecentColor(prefs, normalized)
        }
    }

    suspend fun resetColorsToDefault(style: ClockStyle, currentWidgets: List<WidgetInstance>) {
        val updated = currentWidgets.mapIndexed { i, w -> w.copy(colorHex = "#FFFFFF", order = i) }
        context.noxDataStore.edit { prefs ->
            prefs[Keys.CLOCK_COLOR_HEX] = "#FFFFFF"
            if (updated.isNotEmpty() || !style.defaultsToClockOnly) {
                writeWidgetsForStyle(prefs, style, updated)
            }
        }
    }

    suspend fun resetLayoutToDefault() {
        context.noxDataStore.edit { prefs ->
            prefs[Keys.CLOCK_STYLE] = ClockStyle.NOTHING_DOT_MATRIX.id
            prefs[Keys.CLOCK_SCALE] = 1.0f
            prefs[Keys.STANDBY_UNIFIED_SCALE] = 1.0f
            prefs[Keys.CLOCK_OFFSET_X] = 0f
            prefs[Keys.CLOCK_OFFSET_Y] = 0f
            prefs[Keys.CLOCK_COLOR_HEX] = "#FFFFFF"
            prefs[Keys.CLOCK_OPACITY] = 1.0f
            prefs[Keys.CLOCK_GLOW_ENABLED] = false
            prefs[Keys.CLOCK_LETTER_SPACING] = 0f
            prefs[Keys.CLOCK_ALIGNMENT] = ClockAlignment.CENTER.id
            prefs[Keys.STANDBY_LAYOUT_MODE] = StandbyLayoutMode.SPLIT.id
            prefs[Keys.SHOW_STANDBY_DIVIDER] = true
            prefs[Keys.WIDGET_SPACING] = WidgetSpacing.NORMAL.id
            prefs[Keys.STANDBY_PADDING_DP] = 28
            prefs[Keys.STANDBY_CLOCK_RATIO] = 1.25f
            prefs[Keys.SWAP_CLOCK_WIDGETS] = false
            prefs[Keys.LOW_BATTERY_RED_TINT] = false
            prefs[Keys.DOUBLE_TAP_ACTION] = StandbyDoubleTapAction.SHOW_CONTROLS.id
            prefs[Keys.WIDGETS_JSON] = encodeWidgets(DefaultWidgets.initial())
            val defaultsMap = ClockStyle.entries.associate { it.id to DefaultWidgets.forClock(it) }
            prefs[Keys.CLOCK_WIDGET_MAP_JSON] = widgetMapAdapter.toJson(defaultsMap)
            prefs[Keys.PER_CLOCK_WIDGETS_MIGRATED] = true
            prefs[Keys.UNIQUE_CLOCK_DEFAULTS_APPLIED] = true
        }
    }

    suspend fun applyLayoutPreset(preset: LayoutPresetEntity) {
        val presetStyle = ClockStyle.fromId(preset.clockStyleId)
        val decoded = try {
            widgetAdapter.fromJson(preset.widgetsJson)?.mapIndexed { idx, w -> w.copy(order = idx) }
        } catch (_: Exception) {
            null
        }
        context.noxDataStore.edit { prefs ->
            prefs[Keys.CLOCK_STYLE] = preset.clockStyleId
            prefs[Keys.CLOCK_COLOR_HEX] = preset.clockColorHex
            prefs[Keys.CLOCK_SCALE] = preset.clockScale
            prefs[Keys.IS_24_HOUR] = preset.is24Hour
            prefs[Keys.SHOW_SECONDS] = preset.showSeconds
            prefs[Keys.SHOW_AM_PM] = preset.showAmPm
            if (decoded != null) {
                writeWidgetsForStyle(prefs, presetStyle, decoded)
            } else {
                prefs[Keys.WIDGETS_JSON] = preset.widgetsJson
            }
        }
    }

    suspend fun setStandbyEnabled(v: Boolean) = context.noxDataStore.edit { it[Keys.STANDBY_ENABLED] = v }
    suspend fun setLaunchOnCharging(v: Boolean) = context.noxDataStore.edit { it[Keys.LAUNCH_ON_CHARGING] = v }
    suspend fun setActivationDelaySeconds(seconds: Int) = context.noxDataStore.edit {
        it[Keys.ACTIVATION_DELAY_SECONDS] = ActivationDelayOption.fromSeconds(seconds).seconds
    }
    suspend fun setExitOnDisconnect(v: Boolean) = context.noxDataStore.edit { it[Keys.EXIT_ON_DISCONNECT] = v }
    suspend fun setBackgroundMonitorEnabled(v: Boolean) = context.noxDataStore.edit { it[Keys.BACKGROUND_MONITOR_ENABLED] = v }
    suspend fun setAdvancedBackgroundLaunch(v: Boolean) = context.noxDataStore.edit { it[Keys.ADVANCED_BACKGROUND_LAUNCH] = v }
    suspend fun setKeepScreenAwake(v: Boolean) = context.noxDataStore.edit { it[Keys.KEEP_SCREEN_AWAKE] = v }
    suspend fun setScreenTimeoutMinutes(v: Int) = context.noxDataStore.edit { it[Keys.SCREEN_TIMEOUT_MIN] = v }
    suspend fun setOrientationPreference(v: OrientationPreference) = context.noxDataStore.edit { it[Keys.ORIENTATION_PREF] = v.id }
    suspend fun setPreviewLandscape(v: Boolean) = context.noxDataStore.edit { it[Keys.PREVIEW_LANDSCAPE] = v }
    suspend fun setSwipeTutorialCompleted(v: Boolean) = context.noxDataStore.edit { it[Keys.SWIPE_TUTORIAL_COMPLETED] = v }
    suspend fun setHapticFeedback(v: Boolean) = context.noxDataStore.edit { it[Keys.HAPTIC_FEEDBACK] = v }
    suspend fun setTouchLockDefault(v: Boolean) = context.noxDataStore.edit { it[Keys.TOUCH_LOCK_DEFAULT] = v }

    suspend fun setBrightnessMode(v: BrightnessMode) = context.noxDataStore.edit { it[Keys.BRIGHTNESS_MODE] = v.id }
    suspend fun setManualBrightness(v: Float) = context.noxDataStore.edit { it[Keys.MANUAL_BRIGHTNESS] = v.coerceIn(0.05f, 1.0f) }
    suspend fun setInactivityDim(enabled: Boolean) = context.noxDataStore.edit { it[Keys.INACTIVITY_DIM] = enabled }
    suspend fun setInactivityDimMinutes(v: Int) = context.noxDataStore.edit { it[Keys.INACTIVITY_DIM_MIN] = v }

    suspend fun setNightModeEnabled(v: Boolean) = context.noxDataStore.edit { it[Keys.NIGHT_MODE_ENABLED] = v }
    suspend fun setNightModeRedMono(v: Boolean) = context.noxDataStore.edit { it[Keys.NIGHT_MODE_RED_MONO] = v }
    suspend fun setNightModeBrightness(v: Float) = context.noxDataStore.edit { it[Keys.NIGHT_MODE_BRIGHTNESS] = v.coerceIn(0.03f, 0.8f) }
    suspend fun setNightModeScheduled(v: Boolean) = context.noxDataStore.edit { it[Keys.NIGHT_MODE_SCHEDULED] = v }
    suspend fun setNightModeSchedule(startH: Int, startM: Int, endH: Int, endM: Int) =
        context.noxDataStore.edit {
            it[Keys.NIGHT_START_HOUR] = startH.coerceIn(0, 23)
            it[Keys.NIGHT_START_MIN] = startM.coerceIn(0, 59)
            it[Keys.NIGHT_END_HOUR] = endH.coerceIn(0, 23)
            it[Keys.NIGHT_END_MIN] = endM.coerceIn(0, 59)
        }
    suspend fun setNightModeAmbientAuto(v: Boolean) = context.noxDataStore.edit { it[Keys.NIGHT_AMBIENT_AUTO] = v }
    suspend fun setNightModeAmbientThresholdLux(v: Float) = context.noxDataStore.edit { it[Keys.NIGHT_AMBIENT_LUX] = v.coerceIn(1f, 100f) }

    suspend fun setBurnInProtection(enabled: Boolean) = context.noxDataStore.edit { it[Keys.BURN_IN_ENABLED] = enabled }
    suspend fun setBurnInIntervalSeconds(sec: Int) = context.noxDataStore.edit { it[Keys.BURN_IN_INTERVAL_SEC] = sec.coerceIn(15, 300) }

    suspend fun setWeatherCity(city: String, lat: Double, lon: Double) =
        context.noxDataStore.edit {
            it[Keys.WEATHER_CITY] = city
            it[Keys.WEATHER_LAT] = lat
            it[Keys.WEATHER_LON] = lon
        }

    suspend fun setClockOpacity(v: Float) = context.noxDataStore.edit { it[Keys.CLOCK_OPACITY] = v.coerceIn(0.35f, 1.0f) }
    suspend fun setClockGlowEnabled(v: Boolean) = context.noxDataStore.edit { it[Keys.CLOCK_GLOW_ENABLED] = v }
    suspend fun setClockLetterSpacing(v: Float) = context.noxDataStore.edit { it[Keys.CLOCK_LETTER_SPACING] = v.coerceIn(-4f, 12f) }
    suspend fun setClockAlignment(v: ClockAlignment) = context.noxDataStore.edit { it[Keys.CLOCK_ALIGNMENT] = v.id }
    suspend fun setStandbyLayoutMode(v: StandbyLayoutMode) = context.noxDataStore.edit { it[Keys.STANDBY_LAYOUT_MODE] = v.id }
    suspend fun setShowStandbyDivider(v: Boolean) = context.noxDataStore.edit { it[Keys.SHOW_STANDBY_DIVIDER] = v }
    suspend fun setWidgetSpacing(v: WidgetSpacing) = context.noxDataStore.edit { it[Keys.WIDGET_SPACING] = v.id }
    suspend fun setStandbyPaddingDp(v: Int) = context.noxDataStore.edit { it[Keys.STANDBY_PADDING_DP] = v.coerceIn(12, 56) }
    suspend fun setStandbyClockRatio(v: Float) = context.noxDataStore.edit { it[Keys.STANDBY_CLOCK_RATIO] = v.coerceIn(0.85f, 1.75f) }
    suspend fun setSwapClockWidgets(v: Boolean) = context.noxDataStore.edit { it[Keys.SWAP_CLOCK_WIDGETS] = v }
    suspend fun setLowBatteryRedTint(v: Boolean) = context.noxDataStore.edit { it[Keys.LOW_BATTERY_RED_TINT] = v }
    suspend fun setStandbyDoubleTapAction(v: StandbyDoubleTapAction) = context.noxDataStore.edit { it[Keys.DOUBLE_TAP_ACTION] = v.id }

    suspend fun setWeatherUseLocation(v: Boolean) = context.noxDataStore.edit { it[Keys.WEATHER_USE_LOCATION] = v }
    suspend fun setWeatherUnit(u: TemperatureUnit) = context.noxDataStore.edit { it[Keys.WEATHER_UNIT] = u.id }
    suspend fun setTimerDefaultSeconds(sec: Int) = context.noxDataStore.edit { it[Keys.TIMER_DEFAULT_SECONDS] = sec.coerceIn(10, 36000) }
}
