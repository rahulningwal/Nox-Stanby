package com.example

import com.example.data.WeatherRepository
import com.example.model.ClockStyle
import com.example.model.NoxColors
import com.example.model.NoxPreferences
import com.example.standby.nextClockStyle
import com.example.system.AmbientLightMonitor
import com.example.system.NightModeScheduleHelper
import com.example.system.TimerStopwatchController
import com.example.ui.clocks.TimeParts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.LocalTime

class ExampleUnitTest {

    @Test
    fun `time parts formats 12h and 24h accurately`() {
        val midnight = LocalDateTime.of(2026, 12, 26, 0, 5, 9)
        val t12 = TimeParts.from(midnight, is24Hour = false)
        assertEquals("12", t12.hourStr)
        assertEquals("05", t12.minuteStr)
        assertEquals("09", t12.secondStr)
        assertEquals("AM", t12.amPm)

        val afternoon = LocalDateTime.of(2026, 12, 26, 19, 30, 45)
        val t24 = TimeParts.from(afternoon, is24Hour = true)
        assertEquals("19", t24.hourStr)
        assertEquals("30", t24.minuteStr)
        assertEquals("", t24.amPm)
    }

    @Test
    fun `color hex validation and conversion`() {
        assertTrue(NoxColors.isValidHex("#FF3030"))
        assertTrue(NoxColors.isValidHex("54db87"))
        assertFalse(NoxColors.isValidHex("#1234"))
        assertFalse(NoxColors.isValidHex("GGGGGG"))
        val parsed = NoxColors.parseHex("#FF3030")
        assertEquals("#FF3030", NoxColors.toHex(parsed))
        assertEquals(8, NoxColors.presets.size)
    }

    @Test
    fun `night mode schedule handles overnight range`() {
        assertTrue(NightModeScheduleHelper.isWithinSchedule(LocalTime.of(23, 30), 22, 0, 7, 0))
        assertTrue(NightModeScheduleHelper.isWithinSchedule(LocalTime.of(6, 59), 22, 0, 7, 0))
        assertFalse(NightModeScheduleHelper.isWithinSchedule(LocalTime.of(7, 0), 22, 0, 7, 0))
        assertFalse(NightModeScheduleHelper.isWithinSchedule(LocalTime.of(14, 0), 22, 0, 7, 0))

        val prefs = NoxPreferences(nightModeAmbientAuto = true, nightModeScheduled = false, nightModeAmbientThresholdLux = 10f)
        assertTrue(NightModeScheduleHelper.isNightModeActive(prefs, LocalTime.of(12, 0), ambientLux = 4f))
        assertFalse(NightModeScheduleHelper.isNightModeActive(prefs, LocalTime.of(12, 0), ambientLux = 120f))
    }

    @Test
    fun `timer and stopwatch controller track elapsed time deterministically`() {
        var now = 1_000L
        val controller = TimerStopwatchController(clockMillis = { now })
        controller.setTimerDuration(60)
        controller.toggleTimer()
        now = 21_000L
        assertEquals(40_000L, controller.currentTimerRemainingMillis())
        controller.resetTimer()
        assertEquals(60_000L, controller.currentTimerRemainingMillis())

        controller.toggleStopwatch()
        now = 31_000L
        assertEquals(10_000L, controller.currentStopwatchElapsedMillis())
        controller.toggleStopwatch()
        now = 99_000L
        assertEquals(10_000L, controller.currentStopwatchElapsedMillis())
        assertEquals("01:05", TimerStopwatchController.formatDuration(65_000L))
    }

    @Test
    fun `clock styles cycle across all 19 designs`() {
        assertEquals(19, ClockStyle.entries.size)
        val first = ClockStyle.NOTHING_DOT_MATRIX
        assertEquals(ClockStyle.CHRONO_GAUGE, nextClockStyle(first, -1))
        assertEquals(ClockStyle.MINIMAL_DIGITAL, nextClockStyle(first, 1))
        assertEquals(ClockStyle.NTYPE_82, ClockStyle.fromId("ntype82"))
        assertEquals(ClockStyle.AVENDISK, ClockStyle.fromId("avendisk"))
        assertEquals(ClockStyle.SQUARE_PIXEL, ClockStyle.fromId("square_pixel"))
        assertEquals(ClockStyle.RADAR_SWEEP, ClockStyle.fromId("radar_sweep"))
        assertEquals(ClockStyle.ORBIT_RINGS, ClockStyle.fromId("orbit_rings"))
        assertEquals(ClockStyle.BINARY_GLYPH, ClockStyle.fromId("binary_glyph"))
        assertEquals(ClockStyle.CHRONO_GAUGE, ClockStyle.fromId("chrono_gauge"))
        // Removed clock styles gracefully fall back to default Dot Matrix
        assertEquals(ClockStyle.NOTHING_DOT_MATRIX, ClockStyle.fromId("bold_digital"))
        assertEquals(ClockStyle.NOTHING_DOT_MATRIX, ClockStyle.fromId("outline_clock"))
        assertEquals(ClockStyle.NOTHING_DOT_MATRIX, ClockStyle.fromId("oversized_digital"))
    }

    @Test
    fun `weather helpers convert temperature and map codes`() {
        assertEquals(32.0, WeatherRepository.celsiusToFahrenheit(0.0), 0.01)
        assertEquals(68.0, WeatherRepository.celsiusToFahrenheit(20.0), 0.01)
        assertEquals("Clear", WeatherRepository.mapWmoCodeToLabel(0))
        assertEquals("Thunderstorm", WeatherRepository.mapWmoCodeToLabel(95))
        assertEquals(0.08f, AmbientLightMonitor.luxToBrightness(1f), 0.01f)
    }

    @Test
    fun `app theme mode parses light dark and system`() {
        assertEquals(com.example.model.AppThemeMode.LIGHT, com.example.model.AppThemeMode.fromId("light"))
        assertEquals(com.example.model.AppThemeMode.DARK, com.example.model.AppThemeMode.fromId("dark"))
        assertEquals(com.example.model.AppThemeMode.SYSTEM, com.example.model.AppThemeMode.fromId("system"))
        assertEquals(com.example.model.AppThemeMode.DARK, com.example.model.AppThemeMode.fromId("unknown"))
    }

    @Test
    fun `clock orientation parses horizontal stacked and rotated`() {
        assertEquals(com.example.model.ClockOrientation.HORIZONTAL, com.example.model.ClockOrientation.fromId("horizontal"))
        assertEquals(com.example.model.ClockOrientation.STACKED, com.example.model.ClockOrientation.fromId("stacked"))
        assertEquals(com.example.model.ClockOrientation.ROTATED_90, com.example.model.ClockOrientation.fromId("rotated_90"))
        assertEquals(com.example.model.ClockOrientation.HORIZONTAL, com.example.model.ClockOrientation.fromId("unknown"))
    }

    @Test
    fun `standby customization enums parse safely`() {
        assertEquals(com.example.model.StandbyLayoutMode.STACKED, com.example.model.StandbyLayoutMode.fromId("stacked"))
        assertEquals(com.example.model.StandbyLayoutMode.CLOCK_ONLY, com.example.model.StandbyLayoutMode.fromId("clock_only"))
        assertEquals(com.example.model.StandbyLayoutMode.SPLIT, com.example.model.StandbyLayoutMode.fromId("unknown"))

        assertEquals(com.example.model.ClockAlignment.START, com.example.model.ClockAlignment.fromId("start"))
        assertEquals(com.example.model.ClockAlignment.END, com.example.model.ClockAlignment.fromId("end"))
        assertEquals(com.example.model.ClockAlignment.CENTER, com.example.model.ClockAlignment.fromId("unknown"))

        assertEquals(com.example.model.WidgetSpacing.COMPACT, com.example.model.WidgetSpacing.fromId("compact"))
        assertEquals(com.example.model.WidgetSpacing.SPACIOUS, com.example.model.WidgetSpacing.fromId("spacious"))
        assertEquals(com.example.model.WidgetSpacing.NORMAL, com.example.model.WidgetSpacing.fromId("unknown"))

        assertEquals(com.example.model.StandbyDoubleTapAction.NIGHT_MODE, com.example.model.StandbyDoubleTapAction.fromId("night"))
        assertEquals(com.example.model.StandbyDoubleTapAction.NEXT_CLOCK, com.example.model.StandbyDoubleTapAction.fromId("next_clock"))
        assertEquals(com.example.model.StandbyDoubleTapAction.LOCK_TOUCH, com.example.model.StandbyDoubleTapAction.fromId("lock"))
        assertEquals(com.example.model.StandbyDoubleTapAction.SHOW_CONTROLS, com.example.model.StandbyDoubleTapAction.fromId("unknown"))

        val defaults = NoxPreferences()
        assertFalse(defaults.clockGlowEnabled)
        assertEquals(0f, defaults.clockLetterSpacing, 0.001f)
        assertEquals(28, defaults.standbyPaddingDp)
        assertEquals(1.25f, defaults.standbyClockRatio, 0.001f)
        assertFalse(defaults.swapClockWidgets)
        assertFalse(defaults.lowBatteryRedTint)
        assertEquals(com.example.model.StandbyDoubleTapAction.SHOW_CONTROLS, defaults.standbyDoubleTapAction)
    }

    @Test
    fun `time progress calculator computes day week month and year fractions`() {
        val midDay = LocalDateTime.of(2026, 6, 15, 12, 0, 0) // Monday
        assertEquals(0.5f, com.example.ui.widgets.TimeProgressCalculator.dayProgress(midDay), 0.001f)
        assertTrue(com.example.ui.widgets.TimeProgressCalculator.weekProgress(midDay) in 0.07f..0.08f)
        assertTrue(com.example.ui.widgets.TimeProgressCalculator.monthProgress(midDay) in 0.47f..0.49f)
        assertTrue(com.example.ui.widgets.TimeProgressCalculator.yearProgress(midDay) in 0.44f..0.47f)
        assertEquals(
            com.example.model.WidgetType.PROGRESS_BAR,
            com.example.model.WidgetType.fromId("progress_bar")
        )
        assertEquals(1.0f, NoxPreferences().standbyUnifiedScale, 0.001f)
        val nonAllCategories = com.example.ui.components.ClockStyleCategory.entries.filter {
            it != com.example.ui.components.ClockStyleCategory.ALL
        }
        ClockStyle.entries.forEach { style ->
            assertTrue("Missing category for $style", nonAllCategories.any { it.matches(style) })
        }
    }

    @Test
    fun `each clock face has a unique default widget set while custom font faces remain time-only`() {
        val clockOnlyFaces = listOf(
            ClockStyle.VEILED_ORACLE,
            ClockStyle.SQUARE_PIXEL,
            ClockStyle.RICHMOND,
            ClockStyle.CAMILLA_SCRIPT,
            ClockStyle.GENIUS_TECHNO,
            ClockStyle.AVENDISK
        )
        assertEquals(6, ClockStyle.entries.count { it.defaultsToClockOnly })
        val legacyDefault = com.example.model.DefaultWidgets.legacySharedDefault()

        // Each of the 6 font clock faces defaults to empty (time clock face only)
        clockOnlyFaces.forEach { style ->
            assertTrue("Expected $style to default to clock-only", style.defaultsToClockOnly)
            assertTrue(
                "Expected empty default widgets for $style",
                com.example.model.DefaultWidgets.forClock(style).isEmpty()
            )
            assertTrue(
                "Expected empty resolved widgets for $style",
                com.example.model.resolveWidgetsForClock(style, legacyDefault, emptyMap()).isEmpty()
            )
        }

        // All 13 other clock faces have unique, non-empty default widget combinations
        val nonFontFaces = ClockStyle.entries.filterNot { it in clockOnlyFaces }
        assertEquals(13, nonFontFaces.size)
        val signatures = nonFontFaces.map { style ->
            val list = com.example.model.DefaultWidgets.forClock(style)
            assertTrue("Expected non-empty defaults for $style", list.isNotEmpty())
            assertEquals(
                "Resolved missing override must match per-clock default for $style",
                list,
                com.example.model.resolveWidgetsForClock(style, legacyDefault, emptyMap())
            )
            // Every default widget ID must be unique per clock face
            assertTrue(list.all { it.id.startsWith("w_${style.id}_") })
            list.joinToString("|") { "${it.typeId}:${it.showDayProgress}:${it.showWeekProgress}" }
        }
        assertEquals("Expected all 13 non-font clock faces to have unique defaults", 13, signatures.toSet().size)

        // Verify requested style pairings
        assertEquals(
            listOf(
                com.example.model.WidgetType.DATE.id,
                com.example.model.WidgetType.BATTERY.id,
                com.example.model.WidgetType.WEATHER.id
            ),
            com.example.model.DefaultWidgets.forClock(ClockStyle.MINIMAL_DIGITAL).map { it.typeId }
        )
        val retroLed = com.example.model.DefaultWidgets.forClock(ClockStyle.RETRO_LED)
        assertEquals(
            listOf(com.example.model.WidgetType.STOPWATCH.id, com.example.model.WidgetType.PROGRESS_BAR.id),
            retroLed.map { it.typeId }
        )
        assertTrue(retroLed[1].showDayProgress)
        assertFalse(retroLed[1].showWeekProgress)
        assertEquals(
            listOf(com.example.model.WidgetType.DATE.id, com.example.model.WidgetType.BATTERY.id),
            com.example.model.DefaultWidgets.forClock(ClockStyle.RADAR_SWEEP).map { it.typeId }
        )
        val orbit = com.example.model.DefaultWidgets.forClock(ClockStyle.ORBIT_RINGS)
        assertEquals(
            listOf(com.example.model.WidgetType.PROGRESS_BAR.id, com.example.model.WidgetType.GREETING.id),
            orbit.map { it.typeId }
        )
        assertTrue(orbit[0].showWeekProgress)
        assertFalse(orbit[0].showDayProgress)

        // Custom user edits are never overwritten by migration or unique-default upgrade
        val customOracleWidget = listOf(
            com.example.model.WidgetInstance(
                id = "w_custom_date",
                typeId = com.example.model.WidgetType.DATE.id,
                order = 0
            )
        )
        val customMinimal = listOf(
            legacyDefault.first().copy(colorHex = "#FF3030"),
            legacyDefault[1]
        )
        val existingMap = mapOf(
            ClockStyle.VEILED_ORACLE.id to customOracleWidget,
            ClockStyle.MINIMAL_DIGITAL.id to customMinimal,
            ClockStyle.RADAR_SWEEP.id to legacyDefault
        )
        val upgraded = com.example.model.migrateClockWidgetMap(
            legacyShared = legacyDefault,
            existingMap = existingMap,
            upgradeLegacyIdentical = true
        )
        assertEquals(ClockStyle.entries.size, upgraded.size)
        assertEquals(customOracleWidget, upgraded[ClockStyle.VEILED_ORACLE.id])
        assertEquals(customMinimal, upgraded[ClockStyle.MINIMAL_DIGITAL.id])
        assertEquals(
            com.example.model.DefaultWidgets.forClock(ClockStyle.RADAR_SWEEP),
            upgraded[ClockStyle.RADAR_SWEEP.id]
        )
        clockOnlyFaces.filterNot { it == ClockStyle.VEILED_ORACLE }.forEach { style ->
            assertTrue("Migrated $style must remain empty time-only", upgraded[style.id].orEmpty().isEmpty())
        }
        assertTrue(
            com.example.model.resolveWidgetsForClock(ClockStyle.AVENDISK, legacyDefault, existingMap).isEmpty()
        )
    }

    @Test
    fun `text widgets format day month greeting week and templates accurately`() {
        val sample = LocalDateTime.of(2026, 12, 27, 9, 15, 0) // Sunday
        assertEquals("SUNDAY", com.example.ui.widgets.TextWidgetFormatter.dayName(sample, short = false))
        assertEquals("SUN", com.example.ui.widgets.TextWidgetFormatter.dayName(sample, short = true))
        assertEquals("DECEMBER", com.example.ui.widgets.TextWidgetFormatter.monthName(sample, short = false))
        assertEquals("DEC", com.example.ui.widgets.TextWidgetFormatter.monthName(sample, short = true))
        assertEquals("GOOD MORNING", com.example.ui.widgets.TextWidgetFormatter.greeting(sample))
        assertEquals(
            "GOOD NIGHT",
            com.example.ui.widgets.TextWidgetFormatter.greeting(LocalDateTime.of(2026, 12, 27, 23, 0, 0))
        )
        assertEquals(
            "SUNDAY · DECEMBER 2026",
            com.example.ui.widgets.TextWidgetFormatter.resolveTemplate("{day} · {month} {year}", sample)
        )
        assertEquals(com.example.model.WidgetType.DAY_NAME, com.example.model.WidgetType.fromId("day_name"))
        assertEquals(com.example.model.WidgetType.MONTH_NAME, com.example.model.WidgetType.fromId("month_name"))
        assertEquals(com.example.model.WidgetType.GREETING, com.example.model.WidgetType.fromId("greeting"))
        assertEquals(com.example.model.WidgetType.WEEK_INFO, com.example.model.WidgetType.fromId("week_info"))
        assertEquals(com.example.model.WidgetType.YEAR_LABEL, com.example.model.WidgetType.fromId("year_label"))
    }

    @Test
    fun `preset transfer exports and imports presets safely`() {
        val preset = com.example.data.LayoutPresetEntity(
            name = "Desk Night",
            clockStyleId = ClockStyle.VEILED_ORACLE.id,
            clockColorHex = "#FF3030",
            clockScale = 1.15f,
            is24Hour = true,
            showSeconds = false,
            showAmPm = false,
            widgetsJson = "[]"
        )
        val json = com.example.data.PresetTransferHelper.exportToJson(
            presets = listOf(preset),
            currentPrefs = NoxPreferences(),
            encodeCurrentWidgets = { "[]" }
        )
        val imported = com.example.data.PresetTransferHelper.importFromJson(json).getOrThrow()
        assertEquals(1, imported.size)
        assertEquals("Desk Night", imported.first().name)
        assertEquals(ClockStyle.VEILED_ORACLE.id, imported.first().clockStyleId)
        assertEquals("#FF3030", imported.first().clockColorHex)
        assertTrue(com.example.data.PresetTransferHelper.importFromJson("{not json").isFailure)
    }
}
