package com.example.ui.clocks

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ClockOrientation
import com.example.model.ClockStyle
import com.example.ui.theme.AvendiskFontFamily
import com.example.ui.theme.DotoFontFamily
import com.example.ui.theme.GeniusTechnoFontFamily
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NType82FontFamily
import com.example.ui.theme.RemoraCamillaFontFamily
import com.example.ui.theme.RichmondFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.SquarePixel7FontFamily
import com.example.ui.theme.VeiledOracleFontFamily
import java.time.LocalDateTime

data class TimeParts(
    val hour24: Int,
    val displayHour: Int,
    val minute: Int,
    val second: Int,
    val amPm: String
) {
    val hourStr: String get() = String.format("%02d", displayHour)
    val minuteStr: String get() = String.format("%02d", minute)
    val secondStr: String get() = String.format("%02d", second)

    companion object {
        fun from(dateTime: LocalDateTime, is24Hour: Boolean): TimeParts {
            val h24 = dateTime.hour
            val display = if (is24Hour) h24 else {
                val mod = h24 % 12
                if (mod == 0) 12 else mod
            }
            val suffix = if (is24Hour) "" else if (h24 < 12) "AM" else "PM"
            return TimeParts(
                hour24 = h24,
                displayHour = display,
                minute = dateTime.minute,
                second = dateTime.second,
                amPm = suffix
            )
        }
    }
}

@Composable
fun ClockRenderer(
    style: ClockStyle,
    dateTime: LocalDateTime,
    is24Hour: Boolean,
    showSeconds: Boolean,
    showAmPm: Boolean,
    color: Color,
    orientation: ClockOrientation = ClockOrientation.HORIZONTAL,
    scale: Float = 1f,
    offsetX: Float = 0f,
    offsetY: Float = 0f,
    letterSpacingSp: Float = 0f,
    compact: Boolean = false,
    animateTransitions: Boolean = true,
    modifier: Modifier = Modifier
) {
    val parts = TimeParts.from(dateTime, is24Hour)
    val targetRotation = if (orientation == ClockOrientation.ROTATED_90) 90f else 0f
    val animatedRotation by animateFloatAsState(
        targetValue = targetRotation,
        animationSpec = spring(stiffness = 210f, dampingRatio = 0.78f),
        label = "clock_rotation"
    )
    val animatedScale by animateFloatAsState(
        targetValue = scale,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.85f),
        label = "clock_scale"
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                translationX = offsetX.dp.toPx()
                translationY = offsetY.dp.toPx()
                scaleX = animatedScale
                scaleY = animatedScale
                rotationZ = animatedRotation
            },
        contentAlignment = Alignment.Center
    ) {
        if (animateTransitions) {
            AnimatedContent(
                targetState = style to orientation,
                transitionSpec = {
                    (fadeIn(tween(190)) + slideInVertically(tween(210)) { it / 6 })
                        .togetherWith(fadeOut(tween(120)) + slideOutVertically(tween(140)) { -it / 6 })
                        .using(SizeTransform(clip = false))
                },
                label = "clock_face_switch"
            ) { (activeStyle, activeOrientation) ->
                RenderClockFace(
                    style = activeStyle,
                    orientation = activeOrientation,
                    parts = parts,
                    color = color,
                    showSeconds = showSeconds,
                    showAmPm = showAmPm,
                    letterSpacingSp = letterSpacingSp,
                    compact = compact
                )
            }
        } else {
            RenderClockFace(
                style = style,
                orientation = orientation,
                parts = parts,
                color = color,
                showSeconds = showSeconds,
                showAmPm = showAmPm,
                letterSpacingSp = letterSpacingSp,
                compact = compact
            )
        }
    }
}

@Composable
private fun RenderClockFace(
    style: ClockStyle,
    orientation: ClockOrientation,
    parts: TimeParts,
    color: Color,
    showSeconds: Boolean,
    showAmPm: Boolean,
    letterSpacingSp: Float,
    compact: Boolean
) {
    val isStacked = orientation == ClockOrientation.STACKED

    if (isStacked) {
        when (style) {
            ClockStyle.FLIP_CLOCK -> FlipClock(parts, color, showSeconds, showAmPm, compact, vertical = true)
            ClockStyle.MINIMAL_ANALOG -> AnalogWithVerticalDigits(parts, color, showSeconds, showAmPm, compact, isDot = false)
            ClockStyle.DOT_ANALOG -> AnalogWithVerticalDigits(parts, color, showSeconds, showAmPm, compact, isDot = true)
            ClockStyle.VERTICAL_STACKED -> VerticalStackedClock(parts, color, showSeconds, showAmPm, compact, extraSpacingSp = letterSpacingSp)
            ClockStyle.RADAR_SWEEP -> RadarSweepClock(parts, color, showSeconds, showAmPm, compact, vertical = true, extraSpacingSp = letterSpacingSp)
            ClockStyle.ORBIT_RINGS -> OrbitRingsClock(parts, color, showSeconds, showAmPm, compact, vertical = true, extraSpacingSp = letterSpacingSp)
            ClockStyle.BINARY_GLYPH -> BinaryGlyphClock(parts, color, showSeconds, showAmPm, compact, vertical = true, extraSpacingSp = letterSpacingSp)
            ClockStyle.CHRONO_GAUGE -> ChronoGaugeClock(parts, color, showSeconds, showAmPm, compact, vertical = true, extraSpacingSp = letterSpacingSp)
            else -> UniversalVerticalClock(style, parts, color, showSeconds, showAmPm, compact, extraSpacingSp = letterSpacingSp)
        }
        return
    }

    when (style) {
        ClockStyle.NOTHING_DOT_MATRIX -> NothingDotMatrixClock(parts, color, showSeconds, showAmPm, compact)
        ClockStyle.MINIMAL_DIGITAL -> MinimalDigitalClock(parts, color, showSeconds, showAmPm, compact, extraSpacingSp = letterSpacingSp)
        ClockStyle.FLIP_CLOCK -> FlipClock(parts, color, showSeconds, showAmPm, compact, vertical = false)
        ClockStyle.MINIMAL_ANALOG -> MinimalAnalogClock(parts, color, showSeconds, compact)
        ClockStyle.DOT_ANALOG -> DotAnalogClock(parts, color, showSeconds, showAmPm, compact)
        ClockStyle.VERTICAL_STACKED -> VerticalStackedClock(parts, color, showSeconds, showAmPm, compact, extraSpacingSp = letterSpacingSp)
        ClockStyle.RETRO_LED -> RetroLedClock(parts, color, showSeconds, showAmPm, compact)
        ClockStyle.MINIMAL_THIN -> MinimalThinClock(parts, color, showSeconds, showAmPm, compact, extraSpacingSp = letterSpacingSp)
        ClockStyle.NTYPE_82 -> NType82Clock(parts, color, showSeconds, showAmPm, compact, extraSpacingSp = letterSpacingSp)
        ClockStyle.AVENDISK -> AvendiskClock(parts, color, showSeconds, showAmPm, compact, extraSpacingSp = letterSpacingSp)
        ClockStyle.GENIUS_TECHNO -> GeniusTechnoClock(parts, color, showSeconds, showAmPm, compact, extraSpacingSp = letterSpacingSp)
        ClockStyle.CAMILLA_SCRIPT -> CamillaScriptClock(parts, color, showSeconds, showAmPm, compact, extraSpacingSp = letterSpacingSp)
        ClockStyle.RICHMOND -> RichmondClock(parts, color, showSeconds, showAmPm, compact, extraSpacingSp = letterSpacingSp)
        ClockStyle.SQUARE_PIXEL -> SquarePixelClock(parts, color, showSeconds, showAmPm, compact, extraSpacingSp = letterSpacingSp)
        ClockStyle.VEILED_ORACLE -> VeiledOracleClock(parts, color, showSeconds, showAmPm, compact, extraSpacingSp = letterSpacingSp)
        ClockStyle.RADAR_SWEEP -> RadarSweepClock(parts, color, showSeconds, showAmPm, compact, vertical = false, extraSpacingSp = letterSpacingSp)
        ClockStyle.ORBIT_RINGS -> OrbitRingsClock(parts, color, showSeconds, showAmPm, compact, vertical = false, extraSpacingSp = letterSpacingSp)
        ClockStyle.BINARY_GLYPH -> BinaryGlyphClock(parts, color, showSeconds, showAmPm, compact, vertical = false, extraSpacingSp = letterSpacingSp)
        ClockStyle.CHRONO_GAUGE -> ChronoGaugeClock(parts, color, showSeconds, showAmPm, compact, vertical = false, extraSpacingSp = letterSpacingSp)
    }
}

@Composable
private fun UniversalVerticalClock(
    style: ClockStyle,
    time: TimeParts,
    color: Color,
    showSeconds: Boolean,
    showAmPm: Boolean,
    compact: Boolean,
    extraSpacingSp: Float = 0f
) {
    val (family, weight, letterSpacing) = when (style) {
        ClockStyle.NOTHING_DOT_MATRIX -> Triple(DotoFontFamily, FontWeight.Bold, 0.sp)
        ClockStyle.RETRO_LED -> Triple(SquarePixel7FontFamily, FontWeight.Normal, 2.sp)
        ClockStyle.MINIMAL_DIGITAL -> Triple(SpaceGroteskFontFamily, FontWeight.Normal, (-2).sp)
        ClockStyle.MINIMAL_THIN -> Triple(InterFontFamily, FontWeight.Light, 1.sp)
        ClockStyle.NTYPE_82 -> Triple(NType82FontFamily, FontWeight.Normal, 1.sp)
        ClockStyle.AVENDISK -> Triple(AvendiskFontFamily, FontWeight.Normal, 1.sp)
        ClockStyle.GENIUS_TECHNO -> Triple(GeniusTechnoFontFamily, FontWeight.Normal, 1.sp)
        ClockStyle.CAMILLA_SCRIPT -> Triple(RemoraCamillaFontFamily, FontWeight.Normal, 0.sp)
        ClockStyle.RICHMOND -> Triple(RichmondFontFamily, FontWeight.Normal, 1.sp)
        ClockStyle.SQUARE_PIXEL -> Triple(SquarePixel7FontFamily, FontWeight.Normal, 2.sp)
        ClockStyle.VEILED_ORACLE -> Triple(VeiledOracleFontFamily, FontWeight.Normal, 0.5.sp)
        else -> Triple(SpaceGroteskFontFamily, FontWeight.Bold, (-2).sp)
    }

    val digitSize = if (compact) 36.sp else 74.sp
    val lineHeight = if (compact) 35.sp else 70.sp
    val scaledExtra = if (compact) extraSpacingSp * 0.45f else extraSpacingSp
    val textStyle = TextStyle(
        fontFamily = family,
        fontWeight = weight,
        fontSize = digitSize,
        lineHeight = lineHeight,
        letterSpacing = (letterSpacing.value + scaledExtra).sp
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        AnimatedUnitText(time.hourStr, textStyle.copy(color = color))
        AnimatedUnitText(time.minuteStr, textStyle.copy(color = color.copy(alpha = 0.80f)))
        if (showSeconds || (showAmPm && time.amPm.isNotEmpty())) {
            Spacer(modifier = Modifier.height(if (compact) 2.dp else 6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showSeconds) {
                    AnimatedUnitText(
                        time.secondStr,
                        TextStyle(
                            fontFamily = if (style == ClockStyle.CAMILLA_SCRIPT) JetBrainsMonoFontFamily else family,
                            fontWeight = FontWeight.Medium,
                            fontSize = if (compact) 11.sp else 16.sp,
                            letterSpacing = 2.sp,
                            color = color.copy(alpha = 0.68f)
                        )
                    )
                }
                if (showAmPm && time.amPm.isNotEmpty()) {
                    Text(
                        text = time.amPm,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = if (compact) 9.sp else 13.sp,
                        letterSpacing = 1.5.sp,
                        color = color.copy(alpha = 0.54f)
                    )
                }
            }
        }
    }
}

@Composable
private fun AnalogWithVerticalDigits(
    time: TimeParts,
    color: Color,
    showSeconds: Boolean,
    showAmPm: Boolean,
    compact: Boolean,
    isDot: Boolean
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(modifier = Modifier.size(if (compact) 64.dp else 132.dp)) {
            if (isDot) {
                DotAnalogClock(time, color, showSeconds, showAmPm = false, compact = compact)
            } else {
                MinimalAnalogClock(time, color, showSeconds, compact = compact)
            }
        }
        Spacer(modifier = Modifier.height(if (compact) 4.dp else 10.dp))
        Text(
            text = "${time.hourStr}:${time.minuteStr}",
            fontFamily = if (isDot) DotoFontFamily else SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = if (compact) 13.sp else 24.sp,
            letterSpacing = 1.5.sp,
            color = color.copy(alpha = 0.88f)
        )
        if (showAmPm && time.amPm.isNotEmpty()) {
            Text(
                text = time.amPm,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = if (compact) 8.sp else 11.sp,
                letterSpacing = 1.5.sp,
                color = color.copy(alpha = 0.58f)
            )
        }
    }
}

@Composable
internal fun AnimatedUnitText(
    value: String,
    style: TextStyle,
    modifier: Modifier = Modifier
) {
    AnimatedContent(
        targetState = value,
        transitionSpec = {
            (fadeIn(tween(240)) + slideInVertically(tween(240)) { it / 3 })
                .togetherWith(fadeOut(tween(180)) + slideOutVertically(tween(180)) { -it / 3 })
                .using(SizeTransform(clip = false))
        },
        label = "digit_tick",
        modifier = modifier
    ) { v ->
        Text(text = v, style = style, maxLines = 1)
    }
}
