package com.example.ui.clocks

import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFontFamily

// 5x7 dot matrix bitmaps for digits 0-9
private val DOT_FONT: Map<Char, List<String>> = mapOf(
    '0' to listOf("01110", "10001", "10011", "10101", "11001", "10001", "01110"),
    '1' to listOf("00100", "01100", "00100", "00100", "00100", "00100", "01110"),
    '2' to listOf("01110", "10001", "00001", "00110", "01000", "10000", "11111"),
    '3' to listOf("11110", "00001", "00001", "01110", "00001", "00001", "11110"),
    '4' to listOf("00010", "00110", "01010", "10010", "11111", "00010", "00010"),
    '5' to listOf("11111", "10000", "11110", "00001", "00001", "10001", "01110"),
    '6' to listOf("00110", "01000", "10000", "11110", "10001", "10001", "01110"),
    '7' to listOf("11111", "00001", "00010", "00100", "01000", "01000", "01000"),
    '8' to listOf("01110", "10001", "10001", "01110", "10001", "10001", "01110"),
    '9' to listOf("01110", "10001", "10001", "01111", "00001", "00010", "01100"),
    ':' to listOf("0", "0", "1", "0", "1", "0", "0")
)

@Composable
fun NothingDotMatrixClock(
    time: TimeParts,
    color: Color,
    showSeconds: Boolean,
    showAmPm: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val text = "${time.hourStr}:${time.minuteStr}"
    val colonAlpha by animateFloatAsState(
        targetValue = if (time.second % 2 == 0) 1f else 0.14f,
        animationSpec = tween(durationMillis = 380),
        label = "dot_colon"
    )
    val inactiveDot = color.copy(alpha = 0.08f)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .aspectRatio(if (compact) 3.4f else 3.65f)
                .padding(horizontal = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val totalCols = 5 + 1 + 5 + 1 + 1 + 1 + 5 + 1 + 5 // 25 columns
                val rows = 7
                val cellW = size.width / totalCols
                val cellH = size.height / rows
                val step = minOf(cellW, cellH)
                val radius = step * 0.36f
                val startX = (size.width - totalCols * step) / 2f + step / 2f
                val startY = (size.height - rows * step) / 2f + step / 2f

                var colOffset = 0
                text.forEachIndexed { idx, ch ->
                    val glyph = DOT_FONT[ch] ?: return@forEachIndexed
                    val glyphCols = glyph[0].length
                    for (r in 0 until rows) {
                        for (c in 0 until glyphCols) {
                            val lit = glyph[r][c] == '1'
                            val cx = startX + (colOffset + c) * step
                            val cy = startY + r * step
                            val dotColor = when {
                                lit && ch == ':' -> color.copy(alpha = color.alpha * colonAlpha)
                                lit -> color
                                else -> inactiveDot
                            }
                            drawCircle(
                                color = dotColor,
                                radius = radius,
                                center = Offset(cx, cy)
                            )
                        }
                    }
                    colOffset += glyphCols + if (idx < text.lastIndex) 1 else 0
                }
            }
        }

        if (showSeconds || (showAmPm && time.amPm.isNotEmpty())) {
            Spacer(modifier = Modifier.height(if (compact) 4.dp else 10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (showAmPm && time.amPm.isNotEmpty()) {
                    Text(
                        text = time.amPm,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = if (compact) 10.sp else 14.sp,
                        letterSpacing = 2.sp,
                        color = color.copy(alpha = 0.72f)
                    )
                }
                if (showSeconds && showAmPm && time.amPm.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(if (compact) 10.dp else 16.dp))
                }
                if (showSeconds) {
                    Text(
                        text = "${time.secondStr}S",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (compact) 11.sp else 15.sp,
                        letterSpacing = 2.sp,
                        color = color.copy(alpha = 0.85f)
                    )
                }
            }
        }
    }
}

// Seven-segment masks: top, top-right, bottom-right, bottom, bottom-left, top-left, middle
private val SEGMENTS: Map<Char, BooleanArray> = mapOf(
    '0' to booleanArrayOf(true, true, true, true, true, true, false),
    '1' to booleanArrayOf(false, true, true, false, false, false, false),
    '2' to booleanArrayOf(true, true, false, true, true, false, true),
    '3' to booleanArrayOf(true, true, true, true, false, false, true),
    '4' to booleanArrayOf(false, true, true, false, false, true, true),
    '5' to booleanArrayOf(true, false, true, true, false, true, true),
    '6' to booleanArrayOf(true, false, true, true, true, true, true),
    '7' to booleanArrayOf(true, true, true, false, false, false, false),
    '8' to booleanArrayOf(true, true, true, true, true, true, true),
    '9' to booleanArrayOf(true, true, true, true, false, true, true)
)

@Composable
fun RetroLedClock(
    time: TimeParts,
    color: Color,
    showSeconds: Boolean,
    showAmPm: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val colonAlpha by animateFloatAsState(
        targetValue = if (time.second % 2 == 0) 1f else 0.12f,
        animationSpec = tween(durationMillis = 380),
        label = "led_colon"
    )
    val ghost = color.copy(alpha = 0.06f)

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .weight(1f, fill = false)
                .aspectRatio(if (showSeconds) 3.9f else 3.1f)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val mainUnits = 4 * 1.15f + 0.5f // 4 digits + colon
                val secUnits = if (showSeconds) 0.35f + 2 * 0.65f else 0f
                val totalUnits = mainUnits + secUnits
                val unitW = size.width / totalUnits
                val digitH = size.height
                val thick = (digitH * 0.115f).coerceAtLeast(2f)

                fun drawDigit(ch: Char, x: Float, y: Float, w: Float, h: Float, t: Float) {
                    val mask = SEGMENTS[ch] ?: return
                    val gap = t * 0.42f
                    val halfH = h / 2f

                    // Helper horizontal segment
                    fun hSeg(active: Boolean, sx: Float, sy: Float, sw: Float) {
                        val c = if (active) color else ghost
                        val path = Path().apply {
                            moveTo(sx + t * 0.5f, sy)
                            lineTo(sx + sw - t * 0.5f, sy)
                            lineTo(sx + sw, sy + t * 0.5f)
                            lineTo(sx + sw - t * 0.5f, sy + t)
                            lineTo(sx + t * 0.5f, sy + t)
                            lineTo(sx, sy + t * 0.5f)
                            close()
                        }
                        drawPath(path, color = c)
                    }

                    // Helper vertical segment
                    fun vSeg(active: Boolean, sx: Float, sy: Float, sh: Float) {
                        val c = if (active) color else ghost
                        val path = Path().apply {
                            moveTo(sx + t * 0.5f, sy)
                            lineTo(sx + t, sy + t * 0.5f)
                            lineTo(sx + t, sy + sh - t * 0.5f)
                            lineTo(sx + t * 0.5f, sy + sh)
                            lineTo(sx, sy + sh - t * 0.5f)
                            lineTo(sx, sy + t * 0.5f)
                            close()
                        }
                        drawPath(path, color = c)
                    }

                    val hw = w - t - gap
                    val vh = halfH - t * 0.75f - gap

                    hSeg(mask[0], x + t * 0.5f + gap * 0.5f, y, hw) // top
                    vSeg(mask[1], x + w - t, y + t * 0.5f + gap * 0.5f, vh) // top-right
                    vSeg(mask[2], x + w - t, y + halfH + gap * 0.5f, vh) // bottom-right
                    hSeg(mask[3], x + t * 0.5f + gap * 0.5f, y + h - t, hw) // bottom
                    vSeg(mask[4], x, y + halfH + gap * 0.5f, vh) // bottom-left
                    vSeg(mask[5], x, y + t * 0.5f + gap * 0.5f, vh) // top-left
                    hSeg(mask[6], x + t * 0.5f + gap * 0.5f, y + halfH - t * 0.5f, hw) // middle
                }

                var x = 0f
                val dW = unitW * 0.92f
                val dGap = unitW * 0.23f

                drawDigit(time.hourStr[0], x, 0f, dW, digitH, thick)
                x += dW + dGap
                drawDigit(time.hourStr[1], x, 0f, dW, digitH, thick)
                x += dW + dGap * 0.4f

                // Colon
                val dotS = thick * 1.05f
                val cColor = color.copy(alpha = color.alpha * colonAlpha)
                val cX = x + (unitW * 0.4f - dotS) / 2f
                drawRoundRect(cColor, Offset(cX, digitH * 0.30f), Size(dotS, dotS), CornerRadius(dotS * 0.2f))
                drawRoundRect(cColor, Offset(cX, digitH * 0.62f), Size(dotS, dotS), CornerRadius(dotS * 0.2f))
                x += unitW * 0.46f

                drawDigit(time.minuteStr[0], x, 0f, dW, digitH, thick)
                x += dW + dGap
                drawDigit(time.minuteStr[1], x, 0f, dW, digitH, thick)
                x += dW + unitW * 0.3f

                if (showSeconds) {
                    val sH = digitH * 0.52f
                    val sY = digitH - sH
                    val sW = unitW * 0.54f
                    val sGap = unitW * 0.14f
                    val sT = thick * 0.55f
                    drawDigit(time.secondStr[0], x, sY, sW, sH, sT)
                    x += sW + sGap
                    drawDigit(time.secondStr[1], x, sY, sW, sH, sT)
                }
            }
        }
        if (showAmPm && time.amPm.isNotEmpty()) {
            Spacer(modifier = Modifier.width(if (compact) 4.dp else 8.dp))
            Text(
                text = time.amPm,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = if (compact) 9.sp else 13.sp,
                fontWeight = FontWeight.Bold,
                color = color.copy(alpha = 0.72f),
                modifier = Modifier.padding(bottom = if (compact) 2.dp else 6.dp)
            )
        }
    }
}
