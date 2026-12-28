package com.example.ui.clocks

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NothingRed
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MinimalAnalogClock(
    time: TimeParts,
    color: Color,
    showSeconds: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    // Continuous animated second sweep
    val animatedSecond by animateFloatAsState(
        targetValue = time.second.toFloat(),
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 260f),
        label = "analog_sec"
    )

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .padding(if (compact) 4.dp else 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            drawCircle(
                color = color.copy(alpha = 0.22f),
                radius = radius * 0.96f,
                center = center,
                style = Stroke(width = if (compact) 1.5f else 2.5f)
            )

            for (i in 0 until 12) {
                val angle = Math.toRadians((i * 30.0) - 90.0)
                val isQuarter = i % 3 == 0
                val outer = radius * 0.90f
                val inner = radius * if (isQuarter) 0.77f else 0.83f
                drawLine(
                    color = color.copy(alpha = if (isQuarter) 0.92f else 0.36f),
                    start = Offset(center.x + (inner * cos(angle)).toFloat(), center.y + (inner * sin(angle)).toFloat()),
                    end = Offset(center.x + (outer * cos(angle)).toFloat(), center.y + (outer * sin(angle)).toFloat()),
                    strokeWidth = if (isQuarter) (radius * 0.032f) else (radius * 0.018f),
                    cap = StrokeCap.Round
                )
            }

            val hourAngle = Math.toRadians(((time.hour24 % 12) + time.minute / 60.0) * 30.0 - 90.0)
            drawLine(
                color = color,
                start = center,
                end = Offset(
                    center.x + (radius * 0.50f * cos(hourAngle)).toFloat(),
                    center.y + (radius * 0.50f * sin(hourAngle)).toFloat()
                ),
                strokeWidth = radius * 0.055f,
                cap = StrokeCap.Round
            )

            val minuteAngle = Math.toRadians((time.minute + time.second / 60.0) * 6.0 - 90.0)
            drawLine(
                color = color,
                start = center,
                end = Offset(
                    center.x + (radius * 0.72f * cos(minuteAngle)).toFloat(),
                    center.y + (radius * 0.72f * sin(minuteAngle)).toFloat()
                ),
                strokeWidth = radius * 0.036f,
                cap = StrokeCap.Round
            )

            if (showSeconds) {
                val secAngle = Math.toRadians(animatedSecond * 6.0 - 90.0)
                val accent = if (color == Color.White) NothingRed else color
                drawLine(
                    color = accent,
                    start = Offset(
                        center.x - (radius * 0.14f * cos(secAngle)).toFloat(),
                        center.y - (radius * 0.14f * sin(secAngle)).toFloat()
                    ),
                    end = Offset(
                        center.x + (radius * 0.80f * cos(secAngle)).toFloat(),
                        center.y + (radius * 0.80f * sin(secAngle)).toFloat()
                    ),
                    strokeWidth = radius * 0.018f,
                    cap = StrokeCap.Round
                )
            }

            drawCircle(color = color, radius = radius * 0.055f, center = center)
            drawCircle(color = Color.Black, radius = radius * 0.024f, center = center)
        }
    }
}

@Composable
fun DotAnalogClock(
    time: TimeParts,
    color: Color,
    showSeconds: Boolean,
    showAmPm: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val animatedMinute by animateFloatAsState(
        targetValue = (time.minute + time.second / 60f),
        animationSpec = spring(stiffness = 220f, dampingRatio = 0.8f),
        label = "dot_min"
    )

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .padding(if (compact) 4.dp else 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)
            val bezelRadius = radius * 0.88f

            for (i in 0 until 60) {
                val angle = Math.toRadians(i * 6.0 - 90.0)
                val cx = center.x + (bezelRadius * cos(angle)).toFloat()
                val cy = center.y + (bezelRadius * sin(angle)).toFloat()
                val isHourDot = i % 5 == 0
                val isElapsed = showSeconds && i <= time.second
                val dotColor = when {
                    i == 0 && color == Color.White -> NothingRed
                    isElapsed -> color
                    isHourDot -> color.copy(alpha = 0.65f)
                    else -> color.copy(alpha = 0.14f)
                }
                val dotRadius = when {
                    i == 0 -> radius * 0.042f
                    isHourDot -> radius * 0.032f
                    isElapsed && i == time.second -> radius * 0.032f
                    else -> radius * 0.018f
                }
                drawCircle(color = dotColor, radius = dotRadius, center = Offset(cx, cy))
            }

            val hourAngle = Math.toRadians(((time.hour24 % 12) + animatedMinute / 60.0) * 30.0 - 90.0)
            val minuteAngle = Math.toRadians(animatedMinute * 6.0 - 90.0)

            for (step in 1..4) {
                val r = radius * (0.12f * step)
                drawCircle(
                    color = color,
                    radius = radius * 0.040f,
                    center = Offset(center.x + (r * cos(hourAngle)).toFloat(), center.y + (r * sin(hourAngle)).toFloat())
                )
            }

            for (step in 1..6) {
                val r = radius * (0.115f * step)
                drawCircle(
                    color = color,
                    radius = radius * 0.028f,
                    center = Offset(center.x + (r * cos(minuteAngle)).toFloat(), center.y + (r * sin(minuteAngle)).toFloat())
                )
            }

            drawCircle(color = color, radius = radius * 0.055f, center = center)
        }

        if (showAmPm && time.amPm.isNotEmpty() && !compact) {
            Text(
                text = time.amPm,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = color.copy(alpha = 0.5f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 26.dp)
            )
        }
    }
}
