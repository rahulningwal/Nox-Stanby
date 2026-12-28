package com.example.ui.clocks

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AvendiskFontFamily
import com.example.ui.theme.GeniusTechnoFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NType82FontFamily
import com.example.ui.theme.RemoraCamillaFontFamily
import com.example.ui.theme.RichmondFontFamily
import com.example.ui.theme.SquarePixel7FontFamily
import com.example.ui.theme.VeiledOracleFontFamily

/**
 * Sleek futuristic disk-style clock using avendisk_regular.otf.
 * Paired with a thin hairline progress rail for seconds.
 */
@Composable
fun AvendiskClock(
    time: TimeParts,
    color: Color,
    showSeconds: Boolean,
    showAmPm: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier,
    extraSpacingSp: Float = 0f
) {
    val scaled = if (compact) extraSpacingSp * 0.45f else extraSpacingSp
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "${time.hourStr}:${time.minuteStr}",
            style = TextStyle(
                fontFamily = AvendiskFontFamily,
                fontSize = if (compact) 40.sp else 76.sp,
                lineHeight = if (compact) 42.sp else 78.sp,
                letterSpacing = (1f + scaled).sp,
                color = color
            ),
            maxLines = 1
        )
        if (showSeconds || (showAmPm && time.amPm.isNotEmpty())) {
            Spacer(modifier = Modifier.height(if (compact) 5.dp else 12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 14.dp)
            ) {
                if (showAmPm && time.amPm.isNotEmpty()) {
                    Text(
                        text = time.amPm,
                        fontFamily = AvendiskFontFamily,
                        fontSize = if (compact) 10.sp else 14.sp,
                        letterSpacing = 2.sp,
                        color = color.copy(alpha = 0.72f)
                    )
                }
                if (showSeconds) {
                    Box(
                        modifier = Modifier
                            .width(if (compact) 58.dp else 110.dp)
                            .height(2.dp)
                            .background(color.copy(alpha = 0.2f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction = (time.second / 59f).coerceIn(0.03f, 1f))
                                .height(2.dp)
                                .background(color)
                        )
                    }
                    Text(
                        text = time.secondStr,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = if (compact) 10.sp else 14.sp,
                        letterSpacing = 1.5.sp,
                        color = color.copy(alpha = 0.85f)
                    )
                }
            }
        }
    }
}

/**
 * Cyber-industrial framed clock using genius_techno_regular.ttf
 * with ultra-thin corner brackets drawn on Canvas.
 */
@Composable
fun GeniusTechnoClock(
    time: TimeParts,
    color: Color,
    showSeconds: Boolean,
    showAmPm: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier,
    extraSpacingSp: Float = 0f
) {
    val scaled = if (compact) extraSpacingSp * 0.45f else extraSpacingSp
    Box(
        modifier = modifier.padding(horizontal = if (compact) 6.dp else 14.dp, vertical = if (compact) 4.dp else 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val bracket = if (compact) 8.dp.toPx() else 16.dp.toPx()
            val stroke = if (compact) 1.5.dp.toPx() else 2.2.dp.toPx()
            val tint = color.copy(alpha = 0.55f)
            val w = size.width
            val h = size.height

            // Top-left
            drawLine(tint, Offset(0f, 0f), Offset(bracket, 0f), stroke)
            drawLine(tint, Offset(0f, 0f), Offset(0f, bracket), stroke)
            // Top-right
            drawLine(tint, Offset(w, 0f), Offset(w - bracket, 0f), stroke)
            drawLine(tint, Offset(w, 0f), Offset(w, bracket), stroke)
            // Bottom-left
            drawLine(tint, Offset(0f, h), Offset(bracket, h), stroke)
            drawLine(tint, Offset(0f, h), Offset(0f, h - bracket), stroke)
            // Bottom-right
            drawLine(tint, Offset(w, h), Offset(w - bracket, h), stroke)
            drawLine(tint, Offset(w, h), Offset(w, h - bracket), stroke)
        }

        Column(
            modifier = Modifier.padding(horizontal = if (compact) 12.dp else 28.dp, vertical = if (compact) 8.dp else 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "${time.hourStr}:${time.minuteStr}",
                    style = TextStyle(
                        fontFamily = GeniusTechnoFontFamily,
                        fontSize = if (compact) 36.sp else 70.sp,
                        lineHeight = if (compact) 38.sp else 72.sp,
                        letterSpacing = (1.5f + scaled).sp,
                        color = color
                    ),
                    maxLines = 1
                )
                if (showSeconds) {
                    Spacer(modifier = Modifier.width(if (compact) 5.dp else 10.dp))
                    Text(
                        text = time.secondStr,
                        fontFamily = GeniusTechnoFontFamily,
                        fontSize = if (compact) 14.sp else 26.sp,
                        color = color.copy(alpha = 0.72f),
                        modifier = Modifier.padding(bottom = if (compact) 4.dp else 9.dp)
                    )
                }
            }
            if (showAmPm && time.amPm.isNotEmpty()) {
                Text(
                    text = time.amPm,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = if (compact) 9.sp else 12.sp,
                    letterSpacing = 3.sp,
                    color = color.copy(alpha = 0.65f)
                )
            }
        }
    }
}

/**
 * Expressive calligraphy script clock using remora_camilla_script.otf.
 */
@Composable
fun CamillaScriptClock(
    time: TimeParts,
    color: Color,
    showSeconds: Boolean,
    showAmPm: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier,
    extraSpacingSp: Float = 0f
) {
    val scaled = if (compact) extraSpacingSp * 0.45f else extraSpacingSp
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "${time.hourStr}:${time.minuteStr}",
            style = TextStyle(
                fontFamily = RemoraCamillaFontFamily,
                fontSize = if (compact) 46.sp else 92.sp,
                lineHeight = if (compact) 52.sp else 100.sp,
                letterSpacing = scaled.sp,
                color = color
            ),
            maxLines = 1
        )
        if (showSeconds || (showAmPm && time.amPm.isNotEmpty())) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)
            ) {
                if (showAmPm && time.amPm.isNotEmpty()) {
                    Text(
                        text = time.amPm,
                        fontFamily = RemoraCamillaFontFamily,
                        fontSize = if (compact) 13.sp else 20.sp,
                        color = color.copy(alpha = 0.78f)
                    )
                }
                if (showSeconds) {
                    Text(
                        text = time.secondStr,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = if (compact) 10.sp else 14.sp,
                        letterSpacing = 2.sp,
                        color = color.copy(alpha = 0.72f)
                    )
                }
            }
        }
    }
}

/**
 * Refined classic display clock using richmond.ttf
 * with a clean hairline divider accent.
 */
@Composable
fun RichmondClock(
    time: TimeParts,
    color: Color,
    showSeconds: Boolean,
    showAmPm: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier,
    extraSpacingSp: Float = 0f
) {
    val scaled = if (compact) extraSpacingSp * 0.45f else extraSpacingSp
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "${time.hourStr} : ${time.minuteStr}",
            style = TextStyle(
                fontFamily = RichmondFontFamily,
                fontSize = if (compact) 40.sp else 80.sp,
                lineHeight = if (compact) 44.sp else 84.sp,
                letterSpacing = (1f + scaled).sp,
                color = color
            ),
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(if (compact) 4.dp else 10.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(if (compact) 22.dp else 44.dp)
                    .height(1.dp)
                    .background(color.copy(alpha = 0.45f))
            )
            if (showSeconds || (showAmPm && time.amPm.isNotEmpty())) {
                val meta = buildList {
                    if (showSeconds) add(time.secondStr)
                    if (showAmPm && time.amPm.isNotEmpty()) add(time.amPm)
                }.joinToString(" · ")
                Text(
                    text = meta,
                    fontFamily = RichmondFontFamily,
                    fontSize = if (compact) 11.sp else 16.sp,
                    letterSpacing = 2.sp,
                    color = color.copy(alpha = 0.78f)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(if (compact) 4.dp else 5.dp)
                        .clip(CircleShape)
                        .background(color.copy(alpha = 0.65f))
                )
            }
            Box(
                modifier = Modifier
                    .width(if (compact) 22.dp else 44.dp)
                    .height(1.dp)
                    .background(color.copy(alpha = 0.45f))
            )
        }
    }
}

/**
 * Retro arcade 7-pixel clock using square_pixel7_regular.ttf
 * with blinking pixel colon.
 */
@Composable
fun SquarePixelClock(
    time: TimeParts,
    color: Color,
    showSeconds: Boolean,
    showAmPm: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier,
    extraSpacingSp: Float = 0f
) {
    val scaled = if (compact) extraSpacingSp * 0.45f else extraSpacingSp
    val colonVisible = time.second % 2 == 0
    val pixelStyle = TextStyle(
        fontFamily = SquarePixel7FontFamily,
        fontSize = if (compact) 44.sp else 86.sp,
        lineHeight = if (compact) 44.sp else 84.sp,
        letterSpacing = (2f + scaled).sp,
        color = color
    )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = time.hourStr, style = pixelStyle, maxLines = 1)
            Text(
                text = ":",
                style = pixelStyle.copy(color = if (colonVisible) color else color.copy(alpha = 0.14f)),
                maxLines = 1
            )
            Text(text = time.minuteStr, style = pixelStyle, maxLines = 1)
        }
        if (showSeconds || (showAmPm && time.amPm.isNotEmpty())) {
            Spacer(modifier = Modifier.height(if (compact) 3.dp else 8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 16.dp)
            ) {
                if (showSeconds) {
                    Text(
                        text = time.secondStr,
                        fontFamily = SquarePixel7FontFamily,
                        fontSize = if (compact) 16.sp else 26.sp,
                        letterSpacing = 2.sp,
                        color = color.copy(alpha = 0.82f)
                    )
                }
                if (showAmPm && time.amPm.isNotEmpty()) {
                    Text(
                        text = time.amPm,
                        fontFamily = SquarePixel7FontFamily,
                        fontSize = if (compact) 13.sp else 20.sp,
                        letterSpacing = 2.sp,
                        color = color.copy(alpha = 0.65f)
                    )
                }
            }
        }
    }
}

/**
 * High-contrast mythic editorial clock using veiled_oracle_regular.otf
 * with diamond ornament marker and stacked right-hand metadata.
 */
@Composable
fun VeiledOracleClock(
    time: TimeParts,
    color: Color,
    showSeconds: Boolean,
    showAmPm: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier,
    extraSpacingSp: Float = 0f
) {
    val scaled = if (compact) extraSpacingSp * 0.45f else extraSpacingSp
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${time.hourStr}:${time.minuteStr}",
                style = TextStyle(
                    fontFamily = VeiledOracleFontFamily,
                    fontSize = if (compact) 40.sp else 78.sp,
                    lineHeight = if (compact) 44.sp else 82.sp,
                    letterSpacing = (0.5f + scaled).sp,
                    color = color
                ),
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(if (compact) 3.dp else 6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(if (compact) 20.dp else 36.dp)
                        .height(1.dp)
                        .background(color.copy(alpha = 0.35f))
                )
                Box(
                    modifier = Modifier
                        .size(if (compact) 5.dp else 7.dp)
                        .rotate(45f)
                        .background(color)
                )
                Box(
                    modifier = Modifier
                        .width(if (compact) 20.dp else 36.dp)
                        .height(1.dp)
                        .background(color.copy(alpha = 0.35f))
                )
            }
        }

        if (showSeconds || (showAmPm && time.amPm.isNotEmpty())) {
            Spacer(modifier = Modifier.width(if (compact) 8.dp else 14.dp))
            Column(
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.Center
            ) {
                if (showAmPm && time.amPm.isNotEmpty()) {
                    Text(
                        text = time.amPm,
                        fontFamily = VeiledOracleFontFamily,
                        fontSize = if (compact) 11.sp else 16.sp,
                        letterSpacing = 1.5.sp,
                        color = color.copy(alpha = 0.72f)
                    )
                }
                if (showSeconds) {
                    Text(
                        text = time.secondStr,
                        fontFamily = VeiledOracleFontFamily,
                        fontSize = if (compact) 15.sp else 26.sp,
                        letterSpacing = 1.sp,
                        color = color.copy(alpha = 0.88f)
                    )
                }
            }
        }
    }
}

/**
 * Nothing-style headline clock face using ntype82_regular.otf
 * with breathing colon and clean accent progress indicator.
 */
@Composable
fun NType82Clock(
    time: TimeParts,
    color: Color,
    showSeconds: Boolean,
    showAmPm: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier,
    extraSpacingSp: Float = 0f
) {
    val scaled = if (compact) extraSpacingSp * 0.45f else extraSpacingSp
    val colonAlpha by animateFloatAsState(
        targetValue = if (time.second % 2 == 0) 1f else 0.22f,
        animationSpec = tween(durationMillis = 360),
        label = "ntype82_colon"
    )
    val mainStyle = TextStyle(
        fontFamily = NType82FontFamily,
        fontSize = if (compact) 42.sp else 84.sp,
        lineHeight = if (compact) 44.sp else 86.sp,
        letterSpacing = (1f + scaled).sp,
        color = color
    )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = time.hourStr, style = mainStyle, maxLines = 1)
            Text(
                text = ":",
                style = mainStyle.copy(color = color.copy(alpha = colonAlpha)),
                maxLines = 1
            )
            Text(text = time.minuteStr, style = mainStyle, maxLines = 1)
        }
        if (showSeconds || (showAmPm && time.amPm.isNotEmpty())) {
            Spacer(modifier = Modifier.height(if (compact) 5.dp else 12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 14.dp)
            ) {
                if (showAmPm && time.amPm.isNotEmpty()) {
                    Text(
                        text = time.amPm,
                        fontFamily = NType82FontFamily,
                        fontSize = if (compact) 11.sp else 16.sp,
                        letterSpacing = 2.sp,
                        color = color.copy(alpha = 0.72f)
                    )
                }
                if (showSeconds) {
                    Box(
                        modifier = Modifier
                            .size(if (compact) 4.dp else 6.dp)
                            .clip(CircleShape)
                            .background(color.copy(alpha = colonAlpha))
                    )
                    Text(
                        text = time.secondStr,
                        fontFamily = NType82FontFamily,
                        fontSize = if (compact) 12.sp else 18.sp,
                        letterSpacing = 1.6.sp,
                        color = color.copy(alpha = 0.85f)
                    )
                }
            }
        }
    }
}

