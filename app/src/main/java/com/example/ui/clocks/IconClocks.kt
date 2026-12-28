package com.example.ui.clocks

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NType82FontFamily
import com.example.ui.theme.NothingRed
import kotlin.math.cos
import kotlin.math.sin

/**
 * SVG-style vector sonar/radar clock with concentric rings, crosshair axes,
 * animated sweeping wedge synced to seconds, and crisp digital time readout.
 */
@Composable
fun RadarSweepClock(
    time: TimeParts,
    color: Color,
    showSeconds: Boolean,
    showAmPm: Boolean,
    compact: Boolean,
    vertical: Boolean = false,
    extraSpacingSp: Float = 0f,
    modifier: Modifier = Modifier
) {
    val scaled = if (compact) extraSpacingSp * 0.45f else extraSpacingSp
    val secAngleDeg by animateFloatAsState(
        targetValue = time.second * 6f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 220f),
        label = "radar_sec"
    )
    val accent = if (color == Color.White) NothingRed else color
    val dialSize = if (compact) {
        if (vertical) 56.dp else 68.dp
    } else {
        if (vertical) 136.dp else 168.dp
    }

    val dial: @Composable () -> Unit = {
        Box(modifier = Modifier.size(dialSize), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f
                val c = Offset(size.width / 2f, size.height / 2f)
                val strokeW = (r * 0.025f).coerceAtLeast(1.2f)

                // Concentric vector rings
                listOf(0.94f, 0.68f, 0.42f).forEachIndexed { idx, frac ->
                    drawCircle(
                        color = color.copy(alpha = if (idx == 0) 0.48f else 0.18f),
                        radius = r * frac,
                        center = c,
                        style = Stroke(width = strokeW)
                    )
                }

                // Crosshair ticks
                drawLine(color.copy(alpha = 0.16f), Offset(c.x - r * 0.94f, c.y), Offset(c.x + r * 0.94f, c.y), strokeW)
                drawLine(color.copy(alpha = 0.16f), Offset(c.x, c.y - r * 0.94f), Offset(c.x, c.y + r * 0.94f), strokeW)

                // Cardinal icon notches
                for (i in 0 until 12) {
                    val ang = Math.toRadians(i * 30.0 - 90.0)
                    val inner = r * if (i % 3 == 0) 0.82f else 0.88f
                    drawLine(
                        color = color.copy(alpha = if (i % 3 == 0) 0.85f else 0.35f),
                        start = Offset(c.x + (inner * cos(ang)).toFloat(), c.y + (inner * sin(ang)).toFloat()),
                        end = Offset(c.x + (r * 0.94f * cos(ang)).toFloat(), c.y + (r * 0.94f * sin(ang)).toFloat()),
                        strokeWidth = if (i % 3 == 0) strokeW * 1.8f else strokeW,
                        cap = StrokeCap.Round
                    )
                }

                // Sweep wedge synced to seconds
                val sweepStart = secAngleDeg - 90f - 42f
                drawArc(
                    brush = Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.05f), accent.copy(alpha = 0.32f)),
                        center = c,
                        radius = r * 0.92f
                    ),
                    startAngle = sweepStart,
                    sweepAngle = 42f,
                    useCenter = true,
                    topLeft = Offset(c.x - r * 0.92f, c.y - r * 0.92f),
                    size = Size(r * 1.84f, r * 1.84f)
                )

                // Active sweep ray & ping blip
                val rad = Math.toRadians(secAngleDeg - 90.0)
                val tipX = c.x + (r * 0.92f * cos(rad)).toFloat()
                val tipY = c.y + (r * 0.92f * sin(rad)).toFloat()
                drawLine(color = accent, start = c, end = Offset(tipX, tipY), strokeWidth = strokeW * 1.6f, cap = StrokeCap.Round)
                drawCircle(color = accent, radius = (r * 0.075f).coerceAtLeast(2.5f), center = Offset(tipX, tipY))

                // Hour dot marker on inner ring
                val hourRad = Math.toRadians(((time.hour24 % 12) + time.minute / 60.0) * 30.0 - 90.0)
                drawCircle(
                    color = color,
                    radius = (r * 0.068f).coerceAtLeast(2.5f),
                    center = Offset(c.x + (r * 0.42f * cos(hourRad)).toFloat(), c.y + (r * 0.42f * sin(hourRad)).toFloat())
                )

                // Minute dot marker on middle ring
                val minRad = Math.toRadians((time.minute + time.second / 60.0) * 6.0 - 90.0)
                drawCircle(
                    color = color.copy(alpha = 0.9f),
                    radius = (r * 0.055f).coerceAtLeast(2f),
                    center = Offset(c.x + (r * 0.68f * cos(minRad)).toFloat(), c.y + (r * 0.68f * sin(minRad)).toFloat())
                )

                drawCircle(color = color, radius = (r * 0.045f).coerceAtLeast(2f), center = c)
            }
        }
    }

    val digits: @Composable () -> Unit = {
        Column(horizontalAlignment = if (vertical) Alignment.CenterHorizontally else Alignment.Start) {
            Text(
                text = if (vertical) "${time.hourStr}\n${time.minuteStr}" else "${time.hourStr}:${time.minuteStr}",
                fontFamily = NType82FontFamily,
                fontSize = if (compact) (if (vertical) 20.sp else 28.sp) else (if (vertical) 46.sp else 54.sp),
                lineHeight = if (compact) (if (vertical) 20.sp else 30.sp) else (if (vertical) 44.sp else 56.sp),
                letterSpacing = (1f + scaled).sp,
                color = color
            )
            if (showSeconds || (showAmPm && time.amPm.isNotEmpty())) {
                Spacer(modifier = Modifier.height(if (compact) 2.dp else 6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (showSeconds) {
                        Text(
                            text = "${time.secondStr}S",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (compact) 9.sp else 13.sp,
                            letterSpacing = 1.6.sp,
                            color = accent
                        )
                    }
                    if (showAmPm && time.amPm.isNotEmpty()) {
                        Text(
                            text = time.amPm,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = if (compact) 8.sp else 12.sp,
                            letterSpacing = 1.2.sp,
                            color = color.copy(alpha = 0.6f)
                        )
                    }
                }
            }
        }
    }

    if (vertical) {
        Column(
            modifier = modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 12.dp)
        ) {
            dial()
            digits()
        }
    } else {
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 24.dp)
        ) {
            dial()
            digits()
        }
    }
}

/**
 * SVG-style concentric orbital arc clock:
 * Outer arc = Hours, Middle arc = Minutes, Inner arc = Seconds with glowing orbital nodes.
 */
@Composable
fun OrbitRingsClock(
    time: TimeParts,
    color: Color,
    showSeconds: Boolean,
    showAmPm: Boolean,
    compact: Boolean,
    vertical: Boolean = false,
    extraSpacingSp: Float = 0f,
    modifier: Modifier = Modifier
) {
    val scaled = if (compact) extraSpacingSp * 0.45f else extraSpacingSp
    val hourSweep by animateFloatAsState(
        targetValue = (((time.hour24 % 12) + time.minute / 60f) / 12f) * 360f,
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "orbit_hr"
    )
    val minSweep by animateFloatAsState(
        targetValue = ((time.minute + time.second / 60f) / 60f) * 360f,
        animationSpec = tween(360, easing = FastOutSlowInEasing),
        label = "orbit_min"
    )
    val secSweep by animateFloatAsState(
        targetValue = (time.second / 60f) * 360f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 200f),
        label = "orbit_sec"
    )
    val accent = if (color == Color.White) NothingRed else color
    val dialSize = if (compact) (if (vertical) 74.dp else 88.dp) else (if (vertical) 176.dp else 210.dp)

    Box(modifier = modifier.size(dialSize), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f
            val c = Offset(size.width / 2f, size.height / 2f)
            val strokeOuter = (r * 0.068f).coerceAtLeast(3f)
            val strokeMid = (r * 0.056f).coerceAtLeast(2.5f)
            val strokeInner = (r * 0.042f).coerceAtLeast(2f)

            fun drawOrbitRing(radiusFrac: Float, sweep: Float, strokeW: Float, ringColor: Color) {
                val rad = r * radiusFrac
                val tl = Offset(c.x - rad, c.y - rad)
                val sz = Size(rad * 2f, rad * 2f)
                drawCircle(color = ringColor.copy(alpha = 0.13f), radius = rad, center = c, style = Stroke(width = strokeW))
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = sweep.coerceAtLeast(4f),
                    useCenter = false,
                    topLeft = tl,
                    size = sz,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
                val tipRad = Math.toRadians(sweep - 90.0)
                drawCircle(
                    color = ringColor,
                    radius = strokeW * 0.72f,
                    center = Offset(c.x + (rad * cos(tipRad)).toFloat(), c.y + (rad * sin(tipRad)).toFloat())
                )
            }

            drawOrbitRing(0.90f, hourSweep, strokeOuter, color)
            drawOrbitRing(0.75f, minSweep, strokeMid, color.copy(alpha = 0.78f))
            if (showSeconds) {
                drawOrbitRing(0.61f, secSweep, strokeInner, accent)
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (vertical) "${time.hourStr}\n${time.minuteStr}" else "${time.hourStr}:${time.minuteStr}",
                fontFamily = NType82FontFamily,
                fontSize = if (compact) (if (vertical) 13.sp else 16.sp) else (if (vertical) 30.sp else 36.sp),
                lineHeight = if (compact) (if (vertical) 13.sp else 17.sp) else (if (vertical) 29.sp else 38.sp),
                letterSpacing = (0.5f + scaled * 0.35f).sp,
                color = color
            )
            if (showAmPm && time.amPm.isNotEmpty() && !compact) {
                Text(
                    text = time.amPm,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    letterSpacing = 1.6.sp,
                    color = color.copy(alpha = 0.58f)
                )
            }
        }
    }
}

/**
 * Hardware-inspired SVG/vector Binary (BCD) glyph clock.
 * Each column represents a decimal digit in 4 binary bits (8-4-2-1).
 */
@Composable
fun BinaryGlyphClock(
    time: TimeParts,
    color: Color,
    showSeconds: Boolean,
    showAmPm: Boolean,
    compact: Boolean,
    vertical: Boolean = false,
    extraSpacingSp: Float = 0f,
    modifier: Modifier = Modifier
) {
    val scaled = if (compact) extraSpacingSp * 0.45f else extraSpacingSp
    val accent = if (color == Color.White) NothingRed else color
    val digits = buildList {
        add(time.hourStr[0].digitToInt())
        add(time.hourStr[1].digitToInt())
        add(time.minuteStr[0].digitToInt())
        add(time.minuteStr[1].digitToInt())
        if (showSeconds) {
            add(time.secondStr[0].digitToInt())
            add(time.secondStr[1].digitToInt())
        }
    }
    val cellRadius = if (compact) 4.dp else 9.dp
    val gridW = if (compact) {
        if (showSeconds) 84.dp else 58.dp
    } else {
        if (showSeconds) 204.dp else 140.dp
    }
    val gridH = if (compact) 44.dp else 108.dp

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 10.dp)
    ) {
        Box(modifier = Modifier.size(width = gridW, height = gridH)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cols = digits.size
                val rows = 4
                val stepX = size.width / cols
                val stepY = size.height / rows
                val dotR = (minOf(stepX, stepY) * 0.34f).coerceAtMost(cellRadius.toPx() * 1.4f)
                val strokeW = (dotR * 0.22f).coerceAtLeast(1.2f)

                for (cIdx in 0 until cols) {
                    val value = digits[cIdx]
                    val isSecCol = showSeconds && cIdx >= 4
                    val dotColor = if (isSecCol) accent else color
                    val cx = stepX * cIdx + stepX / 2f

                    for (rIdx in 0 until rows) {
                        val bit = 1 shl (3 - rIdx)
                        val isOn = (value and bit) != 0
                        val cy = stepY * rIdx + stepY / 2f

                        if (isOn) {
                            drawCircle(color = dotColor, radius = dotR, center = Offset(cx, cy))
                        } else {
                            drawCircle(
                                color = dotColor.copy(alpha = 0.24f),
                                radius = dotR * 0.92f,
                                center = Offset(cx, cy),
                                style = Stroke(width = strokeW)
                            )
                        }
                    }

                    // Subtle vertical pair separator between HH / MM / SS
                    if (cIdx == 1 || (showSeconds && cIdx == 3)) {
                        val sx = stepX * (cIdx + 1)
                        drawLine(
                            color = color.copy(alpha = 0.14f),
                            start = Offset(sx, stepY * 0.25f),
                            end = Offset(sx, size.height - stepY * 0.25f),
                            strokeWidth = 1.2f,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }

        val labelText = buildString {
            if (vertical) append("${time.hourStr} / ${time.minuteStr}") else append("${time.hourStr}:${time.minuteStr}")
            if (showSeconds) append(":${time.secondStr}")
            if (showAmPm && time.amPm.isNotEmpty()) append(" ${time.amPm}")
        }
        Text(
            text = labelText,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = if (compact) 9.sp else 14.sp,
            letterSpacing = (2.0f + scaled * 0.5f).sp,
            color = color.copy(alpha = 0.78f),
            maxLines = 1
        )
    }
}

/**
 * Industrial SVG/vector speedometer/gauge dial arc clock spanning 240°
 * with radial tick marks, sweeping progress arc, and centered digital readout.
 */
@Composable
fun ChronoGaugeClock(
    time: TimeParts,
    color: Color,
    showSeconds: Boolean,
    showAmPm: Boolean,
    compact: Boolean,
    vertical: Boolean = false,
    extraSpacingSp: Float = 0f,
    modifier: Modifier = Modifier
) {
    val scaled = if (compact) extraSpacingSp * 0.45f else extraSpacingSp
    val progressFrac = if (showSeconds) {
        time.second / 60f
    } else {
        time.minute / 60f
    }
    val animatedFrac by animateFloatAsState(
        targetValue = progressFrac,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 210f),
        label = "gauge_sweep"
    )
    val accent = if (color == Color.White) NothingRed else color
    val dialSize = if (compact) 84.dp else 210.dp

    Box(
        modifier = modifier
            .size(dialSize)
            .aspectRatio(1f),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f
            val c = Offset(size.width / 2f, size.height / 2f)
            val arcR = r * 0.84f
            val startDeg = 150f
            val spanDeg = 240f
            val strokeW = (r * 0.068f).coerceAtLeast(3f)

            // Background gauge track
            drawArc(
                color = color.copy(alpha = 0.14f),
                startAngle = startDeg,
                sweepAngle = spanDeg,
                useCenter = false,
                topLeft = Offset(c.x - arcR, c.y - arcR),
                size = Size(arcR * 2f, arcR * 2f),
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )

            // Active progress sweep
            drawArc(
                color = accent,
                startAngle = startDeg,
                sweepAngle = (spanDeg * animatedFrac).coerceAtLeast(3f),
                useCenter = false,
                topLeft = Offset(c.x - arcR, c.y - arcR),
                size = Size(arcR * 2f, arcR * 2f),
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )

            // Instrument radial tick marks
            val totalTicks = 24
            for (i in 0..totalTicks) {
                val frac = i / totalTicks.toFloat()
                val deg = startDeg + frac * spanDeg
                val rad = Math.toRadians(deg.toDouble())
                val isMajor = i % 6 == 0
                val innerR = r * if (isMajor) 0.65f else 0.70f
                val outerR = r * 0.74f
                val lit = frac <= animatedFrac
                drawLine(
                    color = if (lit) color else color.copy(alpha = 0.25f),
                    start = Offset(c.x + (innerR * cos(rad)).toFloat(), c.y + (innerR * sin(rad)).toFloat()),
                    end = Offset(c.x + (outerR * cos(rad)).toFloat(), c.y + (outerR * sin(rad)).toFloat()),
                    strokeWidth = if (isMajor) strokeW * 0.42f else strokeW * 0.22f,
                    cap = StrokeCap.Round
                )
            }

            // Indicator dot on outer tip
            val tipRad = Math.toRadians((startDeg + spanDeg * animatedFrac).toDouble())
            drawCircle(
                color = Color.White,
                radius = strokeW * 0.55f,
                center = Offset(c.x + (arcR * cos(tipRad)).toFloat(), c.y + (arcR * sin(tipRad)).toFloat())
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = if (compact) 4.dp else 10.dp)
        ) {
            Text(
                text = if (vertical) "${time.hourStr}\n${time.minuteStr}" else "${time.hourStr}:${time.minuteStr}",
                fontFamily = NType82FontFamily,
                fontSize = if (compact) (if (vertical) 15.sp else 19.sp) else (if (vertical) 36.sp else 44.sp),
                lineHeight = if (compact) (if (vertical) 15.sp else 20.sp) else (if (vertical) 35.sp else 46.sp),
                letterSpacing = (0.5f + scaled * 0.4f).sp,
                color = color
            )
            if (showSeconds || (showAmPm && time.amPm.isNotEmpty())) {
                Spacer(modifier = Modifier.height(if (compact) 1.dp else 4.dp))
                Text(
                    text = buildString {
                        if (showSeconds) append("${time.secondStr}S")
                        if (showSeconds && showAmPm && time.amPm.isNotEmpty()) append(" · ")
                        if (showAmPm && time.amPm.isNotEmpty()) append(time.amPm)
                    },
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = if (compact) 7.sp else 11.sp,
                    letterSpacing = 1.4.sp,
                    color = color.copy(alpha = 0.65f)
                )
            }
        }
    }
}
