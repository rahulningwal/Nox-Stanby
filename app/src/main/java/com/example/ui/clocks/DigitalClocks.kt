package com.example.ui.clocks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily

@Composable
fun MinimalDigitalClock(
    time: TimeParts,
    color: Color,
    showSeconds: Boolean,
    showAmPm: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier,
    extraSpacingSp: Float = 0f
) {
    val scaled = if (compact) extraSpacingSp * 0.45f else extraSpacingSp
    DigitalClockRow(
        time = time,
        color = color,
        showSeconds = showSeconds,
        showAmPm = showAmPm,
        compact = compact,
        style = TextStyle(
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = if (compact) 42.sp else 78.sp,
            letterSpacing = (-2f + scaled).sp,
            color = color
        ),
        modifier = modifier
    )
}

@Composable
fun MinimalThinClock(
    time: TimeParts,
    color: Color,
    showSeconds: Boolean,
    showAmPm: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier,
    extraSpacingSp: Float = 0f
) {
    val scaled = if (compact) extraSpacingSp * 0.45f else extraSpacingSp
    DigitalClockRow(
        time = time,
        color = color,
        showSeconds = showSeconds,
        showAmPm = showAmPm,
        compact = compact,
        style = TextStyle(
            fontFamily = InterFontFamily,
            fontWeight = FontWeight.Light,
            fontSize = if (compact) 44.sp else 82.sp,
            letterSpacing = (1f + scaled).sp,
            color = color
        ),
        modifier = modifier
    )
}

@Composable
fun VerticalStackedClock(
    time: TimeParts,
    color: Color,
    showSeconds: Boolean,
    showAmPm: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier,
    extraSpacingSp: Float = 0f
) {
    val mainSize = if (compact) 42.sp else 86.sp
    val mainLine = if (compact) 38.sp else 78.sp
    val scaled = if (compact) extraSpacingSp * 0.45f else extraSpacingSp

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = time.hourStr,
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = mainSize,
            lineHeight = mainLine,
            letterSpacing = (-3f + scaled).sp,
            color = color
        )
        Text(
            text = time.minuteStr,
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = mainSize,
            lineHeight = mainLine,
            letterSpacing = (-3f + scaled).sp,
            color = color.copy(alpha = 0.78f)
        )
        if (showSeconds || (showAmPm && time.amPm.isNotEmpty())) {
            Spacer(modifier = Modifier.height(if (compact) 2.dp else 6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (showSeconds) {
                    Text(
                        text = time.secondStr,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = if (compact) 11.sp else 16.sp,
                        letterSpacing = 2.sp,
                        color = color.copy(alpha = 0.6f)
                    )
                }
                if (showAmPm && time.amPm.isNotEmpty()) {
                    Text(
                        text = time.amPm,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = if (compact) 10.sp else 14.sp,
                        letterSpacing = 1.5.sp,
                        color = color.copy(alpha = 0.52f)
                    )
                }
            }
        }
    }
}

@Composable
private fun DigitalClockRow(
    time: TimeParts,
    color: Color,
    showSeconds: Boolean,
    showAmPm: Boolean,
    compact: Boolean,
    style: TextStyle,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.Center
    ) {
        Text(
            text = "${time.hourStr}:${time.minuteStr}",
            style = style,
            maxLines = 1
        )
        if (showSeconds || (showAmPm && time.amPm.isNotEmpty())) {
            Spacer(modifier = Modifier.width(if (compact) 5.dp else 10.dp))
            Column(
                modifier = Modifier.padding(bottom = if (compact) 6.dp else 12.dp),
                horizontalAlignment = Alignment.Start
            ) {
                if (showAmPm && time.amPm.isNotEmpty()) {
                    Text(
                        text = time.amPm,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = if (compact) 9.sp else 13.sp,
                        letterSpacing = 1.5.sp,
                        color = color.copy(alpha = 0.65f)
                    )
                }
                if (showSeconds) {
                    Text(
                        text = time.secondStr,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (compact) 12.sp else 20.sp,
                        letterSpacing = 1.sp,
                        color = color.copy(alpha = 0.8f)
                    )
                }
            }
        }
    }
}
