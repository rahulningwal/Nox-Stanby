package com.example.model

enum class OrientationPreference(val id: String, val label: String) {
    AUTO("auto", "Auto"),
    LANDSCAPE("landscape", "Landscape"),
    PORTRAIT("portrait", "Portrait");

    companion object {
        fun fromId(id: String): OrientationPreference = entries.firstOrNull { it.id == id } ?: AUTO
    }
}

enum class BrightnessMode(val id: String, val label: String) {
    SYSTEM("system", "Follow System"),
    MANUAL("manual", "Manual"),
    AMBIENT("ambient", "Ambient Sensor");

    companion object {
        fun fromId(id: String): BrightnessMode = entries.firstOrNull { it.id == id } ?: SYSTEM
    }
}

enum class AppThemeMode(val id: String, val label: String) {
    LIGHT("light", "Light"),
    DARK("dark", "Dark"),
    SYSTEM("system", "System");

    companion object {
        fun fromId(id: String): AppThemeMode = entries.firstOrNull { it.id == id } ?: DARK
    }
}

enum class ClockOrientation(val id: String, val label: String) {
    HORIZONTAL("horizontal", "Horizontal"),
    STACKED("stacked", "Vertical"),
    ROTATED_90("rotated_90", "Sideways 90°");

    companion object {
        fun fromId(id: String): ClockOrientation = entries.firstOrNull { it.id == id } ?: HORIZONTAL
    }
}

enum class StandbyLayoutMode(val id: String, val label: String) {
    SPLIT("split", "Split"),
    STACKED("stacked", "Stacked"),
    CLOCK_ONLY("clock_only", "Clock Only");

    companion object {
        fun fromId(id: String): StandbyLayoutMode = entries.firstOrNull { it.id == id } ?: SPLIT
    }
}

enum class ClockAlignment(val id: String, val label: String) {
    START("start", "Left"),
    CENTER("center", "Center"),
    END("end", "Right");

    companion object {
        fun fromId(id: String): ClockAlignment = entries.firstOrNull { it.id == id } ?: CENTER
    }
}

enum class WidgetSpacing(val id: String, val label: String, val compactDp: Int, val fullDp: Int) {
    COMPACT("compact", "Tight", 5, 12),
    NORMAL("normal", "Normal", 8, 20),
    SPACIOUS("spacious", "Airy", 12, 30);

    companion object {
        fun fromId(id: String): WidgetSpacing = entries.firstOrNull { it.id == id } ?: NORMAL
    }
}

enum class StandbyDoubleTapAction(val id: String, val label: String) {
    SHOW_CONTROLS("controls", "Controls"),
    NIGHT_MODE("night", "Night"),
    NEXT_CLOCK("next_clock", "Next Clock"),
    LOCK_TOUCH("lock", "Lock");

    companion object {
        fun fromId(id: String): StandbyDoubleTapAction = entries.firstOrNull { it.id == id } ?: SHOW_CONTROLS
    }
}

enum class TemperatureUnit(val id: String, val symbol: String) {
    CELSIUS("C", "°C"),
    FAHRENHEIT("F", "°F");

    companion object {
        fun fromId(id: String): TemperatureUnit = if (id == "F") FAHRENHEIT else CELSIUS
    }
}

enum class ActivationDelayOption(val seconds: Int, val label: String) {
    INSTANT(0, "Instant"),
    SEC_5(5, "5s"),
    SEC_10(10, "10s"),
    SEC_15(15, "15s"),
    SEC_30(30, "30s"),
    SEC_60(60, "60s");

    companion object {
        fun fromSeconds(seconds: Int): ActivationDelayOption =
            entries.firstOrNull { it.seconds == seconds } ?: SEC_15
    }
}

data class NoxPreferences(
    // App appearance
    val appThemeMode: AppThemeMode = AppThemeMode.DARK,

    // Clock settings
    val clockStyle: ClockStyle = ClockStyle.NOTHING_DOT_MATRIX,
    val clockOrientation: ClockOrientation = ClockOrientation.HORIZONTAL,
    val is24Hour: Boolean = false,
    val showSeconds: Boolean = true,
    val showAmPm: Boolean = true,
    val clockScale: Float = 1.0f,
    val standbyUnifiedScale: Float = 1.0f,
    val clockOffsetX: Float = 0f,
    val clockOffsetY: Float = 0f,
    val clockColorHex: String = "#FFFFFF",
    val clockOpacity: Float = 1.0f,
    val clockGlowEnabled: Boolean = false,
    val clockLetterSpacing: Float = 0f,
    val clockAlignment: ClockAlignment = ClockAlignment.CENTER,
    val standbyLayoutMode: StandbyLayoutMode = StandbyLayoutMode.SPLIT,
    val showStandbyDivider: Boolean = true,
    val widgetSpacing: WidgetSpacing = WidgetSpacing.NORMAL,
    val standbyPaddingDp: Int = 28,
    val standbyClockRatio: Float = 1.25f,
    val swapClockWidgets: Boolean = false,
    val lowBatteryRedTint: Boolean = false,
    val standbyDoubleTapAction: StandbyDoubleTapAction = StandbyDoubleTapAction.SHOW_CONTROLS,

    // Widgets & colors (widgets is resolved for the active clockStyle)
    val widgets: List<WidgetInstance> = DefaultWidgets.initial(),
    val defaultWidgets: List<WidgetInstance> = DefaultWidgets.initial(),
    val clockWidgetOverrides: Map<String, List<WidgetInstance>> = emptyMap(),
    val recentColorHexes: List<String> = listOf("#FFFFFF", "#FF3030", "#54DB87", "#62A9FF"),

    // General Standby behavior
    val standbyEnabled: Boolean = true,
    val launchOnCharging: Boolean = true,
    val activationDelaySeconds: Int = 15,
    val exitOnDisconnect: Boolean = true,
    val backgroundMonitorEnabled: Boolean = false,
    val advancedBackgroundLaunch: Boolean = false,
    val keepScreenAwake: Boolean = true,
    val screenTimeoutMinutes: Int = 0, // 0 = never
    val orientationPreference: OrientationPreference = OrientationPreference.AUTO,
    val previewLandscape: Boolean = true,
    val hasCompletedSwipeTutorial: Boolean = false,
    val hapticFeedback: Boolean = true,
    val touchLockDefault: Boolean = false,

    // Brightness
    val brightnessMode: BrightnessMode = BrightnessMode.SYSTEM,
    val manualBrightness: Float = 0.65f,
    val inactivityDimEnabled: Boolean = false,
    val inactivityDimMinutes: Int = 10,

    // Night Mode
    val nightModeEnabled: Boolean = false,
    val nightModeRedMono: Boolean = true,
    val nightModeBrightness: Float = 0.15f,
    val nightModeScheduled: Boolean = true,
    val nightModeStartHour: Int = 22,
    val nightModeStartMinute: Int = 0,
    val nightModeEndHour: Int = 7,
    val nightModeEndMinute: Int = 0,
    val nightModeAmbientAuto: Boolean = false,
    val nightModeAmbientThresholdLux: Float = 8f,

    // Burn-in Protection
    val burnInProtectionEnabled: Boolean = true,
    val burnInIntervalSeconds: Int = 60,

    // Weather
    val weatherCity: String = "San Francisco",
    val weatherLat: Double = 37.7749,
    val weatherLon: Double = -122.4194,
    val weatherUseLocation: Boolean = false,
    val weatherUnit: TemperatureUnit = TemperatureUnit.CELSIUS,

    // Timer duration default (seconds)
    val timerDefaultSeconds: Int = 300
)

fun resolveWidgetsForClock(
    style: ClockStyle,
    defaultWidgets: List<WidgetInstance>,
    overrides: Map<String, List<WidgetInstance>>
): List<WidgetInstance> {
    val overrideList = overrides[style.id]
    return when {
        overrideList != null -> overrideList.sortedBy { it.order }
        else -> DefaultWidgets.forClock(style)
    }
}

/**
 * Migrates legacy shared widget configuration into an independent map keyed by every [ClockStyle.id].
 * Existing customized per-clock entries are preserved untouched. The 6 custom font faces default
 * to empty (time-only) unless the user already customized them.
 *
 * When [upgradeLegacyIdentical] is true, untouched entries that match the old identical 4-widget
 * default are upgraded once to each clock face's unique curated default combination.
 */
fun migrateClockWidgetMap(
    legacyShared: List<WidgetInstance>,
    existingMap: Map<String, List<WidgetInstance>>,
    upgradeLegacyIdentical: Boolean = false
): Map<String, List<WidgetInstance>> {
    val sharedOrdered = legacyShared.sortedBy { it.order }
    val sharedIsLegacyDefault = DefaultWidgets.isLegacyIdenticalDefault(sharedOrdered)
    val migrated = existingMap.toMutableMap()
    ClockStyle.entries.forEach { style ->
        val existing = migrated[style.id]
        if (existing == null) {
            migrated[style.id] = when {
                style.defaultsToClockOnly -> emptyList()
                !sharedIsLegacyDefault && sharedOrdered.isNotEmpty() -> {
                    sharedOrdered.mapIndexed { idx, w -> w.copy(order = idx) }
                }
                else -> DefaultWidgets.forClock(style)
            }
        } else if (
            upgradeLegacyIdentical &&
            !style.defaultsToClockOnly &&
            DefaultWidgets.isLegacyIdenticalDefault(existing)
        ) {
            migrated[style.id] = DefaultWidgets.forClock(style)
        }
    }
    return migrated
}
