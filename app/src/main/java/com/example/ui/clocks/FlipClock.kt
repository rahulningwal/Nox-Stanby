package com.example.ui.clocks

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily

@Composable
fun FlipClock(
    time: TimeParts,
    color: Color,
    showSeconds: Boolean,
    showAmPm: Boolean,
    compact: Boolean,
    vertical: Boolean = false,
    modifier: Modifier = Modifier
) {
    val cardWidth = if (compact) (if (vertical) 62.dp else 58.dp) else (if (vertical) 108.dp else 96.dp)
    val cardHeight = if (compact) (if (vertical) 48.dp else 68.dp) else (if (vertical) 84.dp else 112.dp)
    val fontSize = if (compact) (if (vertical) 26.sp else 34.sp) else (if (vertical) 48.sp else 58.sp)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (vertical) {
            FlipCard(
                value = time.hourStr,
                color = color,
                width = cardWidth,
                height = cardHeight,
                fontSize = fontSize,
                badge = if (showAmPm && time.amPm.isNotEmpty()) time.amPm else null
            )
            Spacer(modifier = Modifier.height(if (compact) 5.dp else 10.dp))
            FlipCard(
                value = time.minuteStr,
                color = color.copy(alpha = 0.88f),
                width = cardWidth,
                height = cardHeight,
                fontSize = fontSize
            )
            if (showSeconds) {
                Spacer(modifier = Modifier.height(if (compact) 4.dp else 8.dp))
                Text(
                    text = time.secondStr,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = if (compact) 10.sp else 14.sp,
                    letterSpacing = 2.sp,
                    color = color.copy(alpha = 0.68f)
                )
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                FlipCard(
                    value = time.hourStr,
                    color = color,
                    width = cardWidth,
                    height = cardHeight,
                    fontSize = fontSize,
                    badge = if (showAmPm && time.amPm.isNotEmpty()) time.amPm else null
                )
                Spacer(modifier = Modifier.width(if (compact) 6.dp else 12.dp))
                FlipCard(
                    value = time.minuteStr,
                    color = color,
                    width = cardWidth,
                    height = cardHeight,
                    fontSize = fontSize
                )
                if (showSeconds) {
                    Spacer(modifier = Modifier.width(if (compact) 6.dp else 10.dp))
                    FlipCard(
                        value = time.secondStr,
                        color = color.copy(alpha = 0.85f),
                        width = if (compact) 34.dp else 54.dp,
                        height = if (compact) 40.dp else 66.dp,
                        fontSize = if (compact) 18.sp else 30.sp,
                        modifier = Modifier.align(Alignment.Bottom)
                    )
                }
            }
        }
    }
}

@Composable
private fun FlipCard(
    value: String,
    color: Color,
    width: Dp,
    height: Dp,
    fontSize: TextUnit,
    badge: String? = null,
    modifier: Modifier = Modifier
) {
    var displayed by remember { mutableStateOf(value) }
    val flipAnim = remember { Animatable(0f) }
    val density = LocalDensity.current.density

    LaunchedEffect(value) {
        if (value != displayed) {
            flipAnim.snapTo(0f)
            flipAnim.animateTo(
                targetValue = 90f,
                animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
            )
            displayed = value
            flipAnim.snapTo(-90f)
            flipAnim.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
            )
        }
    }

    val shape = RoundedCornerShape(if (width < 50.dp) 10.dp else 16.dp)

    Box(
        modifier = modifier
            .width(width)
            .height(height)
            .graphicsLayer {
                rotationX = flipAnim.value
                cameraDistance = 12f * density
            }
            .clip(shape)
            .background(Color(0xFF0E0E0E))
            .border(1.dp, Color(0xFF232323), shape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = displayed,
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = fontSize,
            letterSpacing = (-1).sp,
            color = color
        )

        // Split-flap horizontal seam
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.5.dp)
                .background(Color(0xFF000000))
        )

        if (!badge.isNullOrEmpty()) {
            Text(
                text = badge,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = if (width < 70.dp) 8.sp else 10.sp,
                color = color.copy(alpha = 0.65f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 6.dp, top = 5.dp)
            )
        }
    }
}
