package com.example.model

enum class ClockStyle(
    val id: String,
    val displayName: String,
    val shortLabel: String,
    val description: String
) {
    NOTHING_DOT_MATRIX(
        id = "nothing_dot_matrix",
        displayName = "Dot Matrix",
        shortLabel = "DOT",
        description = "5×7 LED matrix grid"
    ),
    MINIMAL_DIGITAL(
        id = "minimal_digital",
        displayName = "Minimal Digital",
        shortLabel = "MIN",
        description = "Balanced geometric digits"
    ),
    FLIP_CLOCK(
        id = "flip_clock",
        displayName = "Flip Clock",
        shortLabel = "FLP",
        description = "Split-flap animated cards"
    ),
    MINIMAL_ANALOG(
        id = "minimal_analog",
        displayName = "Minimal Analog",
        shortLabel = "ANA",
        description = "Hairline dial with smooth sweep"
    ),
    DOT_ANALOG(
        id = "dot_analog",
        displayName = "Dot Analog",
        shortLabel = "D-A",
        description = "60-dot circular bezel"
    ),
    VERTICAL_STACKED(
        id = "vertical_stacked",
        displayName = "Vertical Stacked",
        shortLabel = "STK",
        description = "Hours stacked over minutes"
    ),
    RETRO_LED(
        id = "retro_led",
        displayName = "Retro LED",
        shortLabel = "LED",
        description = "Classic 7-segment display"
    ),
    MINIMAL_THIN(
        id = "minimal_thin",
        displayName = "Minimal Thin",
        shortLabel = "THN",
        description = "Ultra-light hairline type"
    ),
    NTYPE_82(
        id = "ntype82",
        displayName = "NType 82",
        shortLabel = "N82",
        description = "Nothing dot-headline clock"
    ),
    AVENDISK(
        id = "avendisk",
        displayName = "Avendisk",
        shortLabel = "AVD",
        description = "Sleek futuristic display type"
    ),
    GENIUS_TECHNO(
        id = "genius_techno",
        displayName = "Genius Techno",
        shortLabel = "TEC",
        description = "Cyber-industrial framed clock"
    ),
    CAMILLA_SCRIPT(
        id = "camilla_script",
        displayName = "Camilla Script",
        shortLabel = "SCR",
        description = "Expressive editorial script"
    ),
    RICHMOND(
        id = "richmond",
        displayName = "Richmond",
        shortLabel = "RCH",
        description = "Refined classic display face"
    ),
    SQUARE_PIXEL(
        id = "square_pixel",
        displayName = "Square Pixel",
        shortLabel = "PX7",
        description = "Crisp 7-pixel arcade clock"
    ),
    VEILED_ORACLE(
        id = "veiled_oracle",
        displayName = "Veiled Oracle",
        shortLabel = "ORC",
        description = "High-contrast mythic display"
    ),
    RADAR_SWEEP(
        id = "radar_sweep",
        displayName = "Radar Sweep",
        shortLabel = "RDR",
        description = "Sonar rings with live second sweep"
    ),
    ORBIT_RINGS(
        id = "orbit_rings",
        displayName = "Orbit Rings",
        shortLabel = "ORB",
        description = "Concentric hour, minute and second arcs"
    ),
    BINARY_GLYPH(
        id = "binary_glyph",
        displayName = "Binary Glyph",
        shortLabel = "BIN",
        description = "Minimal hardware BCD dot icon clock"
    ),
    CHRONO_GAUGE(
        id = "chrono_gauge",
        displayName = "Chrono Gauge",
        shortLabel = "GGE",
        description = "Precision instrument dial arc"
    );

    /** Clock faces that default to showing only the time clock until the user adds custom widgets for them. */
    val defaultsToClockOnly: Boolean
        get() = this == VEILED_ORACLE ||
            this == SQUARE_PIXEL ||
            this == RICHMOND ||
            this == CAMILLA_SCRIPT ||
            this == GENIUS_TECHNO ||
            this == AVENDISK

    companion object {
        fun fromId(id: String): ClockStyle = entries.firstOrNull { it.id == id } ?: NOTHING_DOT_MATRIX
    }
}
