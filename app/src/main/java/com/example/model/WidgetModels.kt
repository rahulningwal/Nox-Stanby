package com.example.model

import com.squareup.moshi.JsonClass

enum class WidgetType(
    val id: String,
    val displayName: String,
    val description: String
) {
    DATE("date", "Date", "Day, month and formatted date"),
    BATTERY("battery", "Battery", "Live level and charging animation"),
    WEATHER("weather", "Weather", "Temperature, condition and icon"),
    CALENDAR("calendar", "Calendar", "Month grid and upcoming events"),
    MUSIC("music", "Music", "Active media session controls"),
    ALARM("alarm", "Alarm", "Next scheduled system alarm"),
    TIMER("timer", "Timer", "Countdown with start, pause and reset"),
    STOPWATCH("stopwatch", "Stopwatch", "Elapsed time tracker"),
    CUSTOM_TEXT("custom_text", "Custom Text", "Personal note or status line"),
    WORLD_CLOCK("world_clock", "World Clock", "Multiple cities and time zones"),
    PROGRESS_BAR("progress_bar", "Progress Bars", "Time, date, week and month bars"),
    DAY_NAME("day_name", "Day Name", "Full or short day of week"),
    MONTH_NAME("month_name", "Month Name", "Full or short month name"),
    GREETING("greeting", "Greeting", "Time-aware morning, afternoon or night"),
    WEEK_INFO("week_info", "Week & Day", "Current week number and day of year"),
    YEAR_LABEL("year_label", "Year", "Minimal current year display");

    companion object {
        fun fromId(id: String): WidgetType? = entries.firstOrNull { it.id == id }
    }
}

enum class DateFormatOption(val id: String, val label: String, val pattern: String) {
    DAY_MON_NUM("day_mon_num", "SAT, 26 DEC", "EEE, dd MMM"),
    FULL("full", "SATURDAY, DEC 26", "EEEE, MMM d"),
    DAY_FULL_MONTH("day_full_month", "26 DECEMBER", "dd MMMM"),
    DAY_NAME_ONLY("day_name_only", "SATURDAY", "EEEE"),
    MONTH_NAME_ONLY("month_name_only", "DECEMBER", "MMMM"),
    DAY_MONTH_YEAR("day_month_year", "SAT · 26 DEC 2026", "EEE · dd MMM yyyy"),
    ISO("iso", "2026.12.26", "yyyy.MM.dd"),
    US("us", "12 / 26 / 2026", "MM / dd / yyyy"),
    COMPACT("compact", "26 DEC", "dd MMM");

    companion object {
        fun fromId(id: String): DateFormatOption = entries.firstOrNull { it.id == id } ?: DAY_MON_NUM
    }
}

enum class WidgetAlignment(val id: String, val label: String) {
    START("start", "Left"),
    CENTER("center", "Center"),
    END("end", "Right");

    companion object {
        fun fromId(id: String): WidgetAlignment = entries.firstOrNull { it.id == id } ?: START
    }
}

@JsonClass(generateAdapter = true)
data class WidgetInstance(
    val id: String,
    val typeId: String,
    val order: Int = 0,
    val scale: Float = 1.0f,
    val colorHex: String = "#FFFFFF",
    val opacity: Float = 1.0f,
    val alignmentId: String = WidgetAlignment.START.id,
    val dateFormatId: String = DateFormatOption.DAY_MON_NUM.id,
    val customText: String = "STAY FOCUSED",
    val customTextSizeSp: Float = 16f,
    val showAlbumArt: Boolean = true,
    val showDayProgress: Boolean = true,
    val showWeekProgress: Boolean = true,
    val showMonthProgress: Boolean = true,
    val showYearProgress: Boolean = false,
    val useShortLabel: Boolean = false,
    val visible: Boolean = true,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f
) {
    val type: WidgetType
        get() = WidgetType.fromId(typeId) ?: WidgetType.DATE

    val alignment: WidgetAlignment
        get() = WidgetAlignment.fromId(alignmentId)

    val dateFormat: DateFormatOption
        get() = DateFormatOption.fromId(dateFormatId)
}

object DefaultWidgets {

    /**
     * Previous identical 4-widget default shared across all non-font clock faces.
     * Kept solely for safe one-time migration detection so customized user layouts
     * are never overwritten.
     */
    fun legacySharedDefault(): List<WidgetInstance> = listOf(
        WidgetInstance(
            id = "w_date",
            typeId = WidgetType.DATE.id,
            order = 0,
            colorHex = "#FFFFFF",
            alignmentId = WidgetAlignment.START.id
        ),
        WidgetInstance(
            id = "w_battery",
            typeId = WidgetType.BATTERY.id,
            order = 1,
            colorHex = "#54DB87",
            alignmentId = WidgetAlignment.START.id
        ),
        WidgetInstance(
            id = "w_weather",
            typeId = WidgetType.WEATHER.id,
            order = 2,
            colorHex = "#FFFFFF",
            alignmentId = WidgetAlignment.START.id
        ),
        WidgetInstance(
            id = "w_alarm",
            typeId = WidgetType.ALARM.id,
            order = 3,
            colorHex = "#FF9F43",
            alignmentId = WidgetAlignment.START.id
        )
    )

    /** Returns true only when [widgets] matches the untouched legacy shared 4-widget default. */
    fun isLegacyIdenticalDefault(widgets: List<WidgetInstance>): Boolean =
        widgets.sortedBy { it.order } == legacySharedDefault()

    private fun w(
        style: ClockStyle,
        type: WidgetType,
        order: Int,
        colorHex: String = "#FFFFFF",
        alignment: WidgetAlignment = WidgetAlignment.START,
        dateFormat: DateFormatOption = DateFormatOption.DAY_MON_NUM,
        showDayProgress: Boolean = true,
        showWeekProgress: Boolean = true,
        showMonthProgress: Boolean = true,
        showYearProgress: Boolean = false,
        useShortLabel: Boolean = false
    ) = WidgetInstance(
        id = "w_${style.id}_${type.id}",
        typeId = type.id,
        order = order,
        colorHex = colorHex,
        alignmentId = alignment.id,
        dateFormatId = dateFormat.id,
        showDayProgress = showDayProgress,
        showWeekProgress = showWeekProgress,
        showMonthProgress = showMonthProgress,
        showYearProgress = showYearProgress,
        useShortLabel = useShortLabel
    )

    /**
     * Curated unique default widget combination for each [ClockStyle].
     * The 6 custom font faces (Veiled Oracle, Square Pixel, Richmond, Camilla Script,
     * Genius Techno, Avendisk) remain time-only by default.
     */
    fun forClock(style: ClockStyle): List<WidgetInstance> = when (style) {
        // 6 time-only custom font faces
        ClockStyle.VEILED_ORACLE,
        ClockStyle.SQUARE_PIXEL,
        ClockStyle.RICHMOND,
        ClockStyle.CAMILLA_SCRIPT,
        ClockStyle.GENIUS_TECHNO,
        ClockStyle.AVENDISK -> emptyList()

        // Signature Nothing dot-matrix desk layout
        ClockStyle.NOTHING_DOT_MATRIX -> listOf(
            w(style, WidgetType.DATE, order = 0),
            w(style, WidgetType.BATTERY, order = 1, colorHex = "#54DB87"),
            w(style, WidgetType.WEATHER, order = 2),
            w(style, WidgetType.ALARM, order = 3, colorHex = "#FF9F43")
        )

        // Minimal Clock: Date, Battery and Weather
        ClockStyle.MINIMAL_DIGITAL -> listOf(
            w(style, WidgetType.DATE, order = 0),
            w(style, WidgetType.BATTERY, order = 1, colorHex = "#54DB87"),
            w(style, WidgetType.WEATHER, order = 2)
        )

        // Bedside Flip Clock: Day Name, Alarm and Timer
        ClockStyle.FLIP_CLOCK -> listOf(
            w(style, WidgetType.DAY_NAME, order = 0),
            w(style, WidgetType.ALARM, order = 1, colorHex = "#FF9F43"),
            w(style, WidgetType.TIMER, order = 2, colorHex = "#62A9FF")
        )

        // Classic Minimal Analog: Month Name, Date and Calendar
        ClockStyle.MINIMAL_ANALOG -> listOf(
            w(style, WidgetType.MONTH_NAME, order = 0),
            w(style, WidgetType.DATE, order = 1, dateFormat = DateFormatOption.DAY_MONTH_YEAR),
            w(style, WidgetType.CALENDAR, order = 2, colorHex = "#62A9FF")
        )

        // Dot Analog: Battery, Alarm and Music
        ClockStyle.DOT_ANALOG -> listOf(
            w(style, WidgetType.BATTERY, order = 0, colorHex = "#54DB87"),
            w(style, WidgetType.ALARM, order = 1, colorHex = "#FF9F43"),
            w(style, WidgetType.MUSIC, order = 2, colorHex = "#62A9FF")
        )

        // Vertical Stacked: Greeting, Date and Weather
        ClockStyle.VERTICAL_STACKED -> listOf(
            w(style, WidgetType.GREETING, order = 0),
            w(style, WidgetType.DATE, order = 1, dateFormat = DateFormatOption.FULL),
            w(style, WidgetType.WEATHER, order = 2)
        )

        // Techno / Retro LED: Stopwatch and Day Progress
        ClockStyle.RETRO_LED -> listOf(
            w(style, WidgetType.STOPWATCH, order = 0, colorHex = "#54DB87"),
            w(
                style,
                WidgetType.PROGRESS_BAR,
                order = 1,
                colorHex = "#FF9F43",
                showDayProgress = true,
                showWeekProgress = false,
                showMonthProgress = false,
                showYearProgress = false
            )
        )

        // Minimal Thin: Greeting and Month Name
        ClockStyle.MINIMAL_THIN -> listOf(
            w(style, WidgetType.GREETING, order = 0),
            w(style, WidgetType.MONTH_NAME, order = 1)
        )

        // NType 82 editorial headline: Date, Battery, Music and Week & Day
        ClockStyle.NTYPE_82 -> listOf(
            w(style, WidgetType.DATE, order = 0),
            w(style, WidgetType.BATTERY, order = 1, colorHex = "#54DB87"),
            w(style, WidgetType.MUSIC, order = 2, colorHex = "#62A9FF"),
            w(style, WidgetType.WEEK_INFO, order = 3)
        )

        // Radar Sweep: Date and Battery
        ClockStyle.RADAR_SWEEP -> listOf(
            w(style, WidgetType.DATE, order = 0),
            w(style, WidgetType.BATTERY, order = 1, colorHex = "#54DB87")
        )

        // Orbit Rings: Week Progress and Greeting
        ClockStyle.ORBIT_RINGS -> listOf(
            w(
                style,
                WidgetType.PROGRESS_BAR,
                order = 0,
                colorHex = "#62A9FF",
                showDayProgress = false,
                showWeekProgress = true,
                showMonthProgress = false,
                showYearProgress = false
            ),
            w(style, WidgetType.GREETING, order = 1)
        )

        // Binary Glyph: Week & Day, World Clock and Battery
        ClockStyle.BINARY_GLYPH -> listOf(
            w(style, WidgetType.WEEK_INFO, order = 0),
            w(style, WidgetType.WORLD_CLOCK, order = 1, colorHex = "#62A9FF"),
            w(style, WidgetType.BATTERY, order = 2, colorHex = "#54DB87")
        )

        // Chrono Gauge: Stopwatch, Weather and Year
        ClockStyle.CHRONO_GAUGE -> listOf(
            w(style, WidgetType.STOPWATCH, order = 0, colorHex = "#FF9F43"),
            w(style, WidgetType.WEATHER, order = 1),
            w(style, WidgetType.YEAR_LABEL, order = 2)
        )
    }

    fun initial(): List<WidgetInstance> = forClock(ClockStyle.NOTHING_DOT_MATRIX)
}
