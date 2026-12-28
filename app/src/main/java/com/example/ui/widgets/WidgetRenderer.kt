package com.example.ui.widgets

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material.icons.outlined.Thunderstorm
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CachedWeatherEntity
import com.example.data.WeatherRepository
import com.example.data.WorldClockCityEntity
import com.example.model.NoxColors
import com.example.model.TemperatureUnit
import com.example.model.WidgetAlignment
import com.example.model.WidgetInstance
import com.example.model.WidgetType
import com.example.system.ActiveMediaState
import com.example.system.BatteryState
import com.example.system.NextAlarmInfo
import com.example.system.StopwatchState
import com.example.system.TimerState
import com.example.system.TimerStopwatchController
import com.example.system.UpcomingCalendarEvent
import com.example.ui.theme.DotoFontFamily
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

data class WidgetLiveData(
    val now: LocalDateTime,
    val nowMillis: Long,
    val is24Hour: Boolean,
    val battery: BatteryState,
    val weather: CachedWeatherEntity?,
    val weatherCityFallback: String,
    val temperatureUnit: TemperatureUnit,
    val alarm: NextAlarmInfo,
    val calendarEvents: List<UpcomingCalendarEvent>,
    val hasCalendarPermission: Boolean,
    val media: ActiveMediaState,
    val timer: TimerState,
    val timerRemainingMillis: Long,
    val stopwatch: StopwatchState,
    val stopwatchElapsedMillis: Long,
    val worldClocks: List<WorldClockCityEntity>
)

@Composable
fun WidgetRenderer(
    widget: WidgetInstance,
    data: WidgetLiveData,
    nightMode: Boolean,
    redMonochrome: Boolean,
    dimFactor: Float,
    interactive: Boolean,
    compact: Boolean,
    globalScale: Float = 1.0f,
    onToggleTimer: () -> Unit = {},
    onResetTimer: () -> Unit = {},
    onToggleStopwatch: () -> Unit = {},
    onResetStopwatch: () -> Unit = {},
    onMediaPrev: () -> Unit = {},
    onMediaPlayPause: () -> Unit = {},
    onMediaNext: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val baseColor = NoxColors.parseHex(widget.colorHex)
    val effectiveColor = NoxColors.applyNightTint(baseColor, nightMode, redMonochrome, dimFactor)
    val hAlign = when (widget.alignment) {
        WidgetAlignment.START -> Alignment.Start
        WidgetAlignment.CENTER -> Alignment.CenterHorizontally
        WidgetAlignment.END -> Alignment.End
    }
    val textAlign = when (widget.alignment) {
        WidgetAlignment.START -> TextAlign.Start
        WidgetAlignment.CENTER -> TextAlign.Center
        WidgetAlignment.END -> TextAlign.End
    }
    val animatedScale by animateFloatAsState(
        targetValue = (widget.scale * globalScale).coerceIn(0.45f, 1.85f),
        animationSpec = spring(dampingRatio = 0.85f),
        label = "widget_scale"
    )

    val offsetScale = if (compact) 0.55f else 1.0f
    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = animatedScale
                scaleY = animatedScale
                translationX = (widget.offsetX * offsetScale).dp.toPx()
                translationY = (widget.offsetY * offsetScale).dp.toPx()
                alpha = widget.opacity.coerceIn(0.25f, 1f)
            },
        contentAlignment = when (widget.alignment) {
            WidgetAlignment.START -> Alignment.CenterStart
            WidgetAlignment.CENTER -> Alignment.Center
            WidgetAlignment.END -> Alignment.CenterEnd
        }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = hAlign
        ) {
            when (widget.type) {
                WidgetType.DATE -> DateWidgetView(widget, data.now, effectiveColor, textAlign, compact)
                WidgetType.BATTERY -> BatteryWidgetView(data.battery, effectiveColor, hAlign, compact)
                WidgetType.WEATHER -> WeatherWidgetView(data, effectiveColor, hAlign, compact)
                WidgetType.CALENDAR -> CalendarWidgetView(data, effectiveColor, hAlign, compact)
                WidgetType.MUSIC -> MusicWidgetView(
                    media = data.media,
                    showAlbumArt = widget.showAlbumArt,
                    color = effectiveColor,
                    hAlign = hAlign,
                    compact = compact,
                    interactive = interactive,
                    onPrev = onMediaPrev,
                    onPlayPause = onMediaPlayPause,
                    onNext = onMediaNext
                )
                WidgetType.ALARM -> AlarmWidgetView(data.alarm, effectiveColor, hAlign, compact)
                WidgetType.TIMER -> TimerWidgetView(
                    timer = data.timer,
                    remainingMillis = data.timerRemainingMillis,
                    color = effectiveColor,
                    hAlign = hAlign,
                    compact = compact,
                    interactive = interactive,
                    onToggle = onToggleTimer,
                    onReset = onResetTimer
                )
                WidgetType.STOPWATCH -> StopwatchWidgetView(
                    stopwatch = data.stopwatch,
                    elapsedMillis = data.stopwatchElapsedMillis,
                    color = effectiveColor,
                    hAlign = hAlign,
                    compact = compact,
                    interactive = interactive,
                    onToggle = onToggleStopwatch,
                    onReset = onResetStopwatch
                )
                WidgetType.CUSTOM_TEXT -> CustomTextWidgetView(widget, data.now, effectiveColor, textAlign, compact)
                WidgetType.WORLD_CLOCK -> WorldClockWidgetView(data, effectiveColor, hAlign, compact)
                WidgetType.PROGRESS_BAR -> ProgressBarWidgetView(widget, data, effectiveColor, hAlign, compact)
                WidgetType.DAY_NAME -> TextBadgeWidgetView(
                    text = TextWidgetFormatter.dayName(data.now, widget.useShortLabel),
                    subtitle = if (widget.useShortLabel) null else data.now.format(DateTimeFormatter.ofPattern("dd MMM", Locale.getDefault())).uppercase(),
                    color = effectiveColor,
                    hAlign = hAlign,
                    textAlign = textAlign,
                    compact = compact
                )
                WidgetType.MONTH_NAME -> TextBadgeWidgetView(
                    text = TextWidgetFormatter.monthName(data.now, widget.useShortLabel),
                    subtitle = if (widget.useShortLabel) null else data.now.year.toString(),
                    color = effectiveColor,
                    hAlign = hAlign,
                    textAlign = textAlign,
                    compact = compact
                )
                WidgetType.GREETING -> TextBadgeWidgetView(
                    text = TextWidgetFormatter.greeting(data.now),
                    subtitle = TextWidgetFormatter.dayName(data.now, short = true) + " · " + data.now.dayOfMonth,
                    color = effectiveColor,
                    hAlign = hAlign,
                    textAlign = textAlign,
                    compact = compact
                )
                WidgetType.WEEK_INFO -> TextBadgeWidgetView(
                    text = TextWidgetFormatter.weekInfo(data.now),
                    subtitle = "DAY ${data.now.dayOfYear} / ${data.now.toLocalDate().lengthOfYear()}",
                    color = effectiveColor,
                    hAlign = hAlign,
                    textAlign = textAlign,
                    compact = compact
                )
                WidgetType.YEAR_LABEL -> TextBadgeWidgetView(
                    text = data.now.year.toString(),
                    subtitle = TextWidgetFormatter.monthName(data.now, short = true),
                    color = effectiveColor,
                    hAlign = hAlign,
                    textAlign = textAlign,
                    compact = compact
                )
            }
        }
    }
}

@Composable
private fun SoftWidgetPill(
    color: Color,
    compact: Boolean,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(if (compact) 12.dp else 18.dp))
            .background(color.copy(alpha = 0.08f))
            .padding(
                horizontal = if (compact) 9.dp else 14.dp,
                vertical = if (compact) 6.dp else 10.dp
            )
    ) {
        content()
    }
}

@Composable
private fun DateWidgetView(
    widget: WidgetInstance,
    now: LocalDateTime,
    color: Color,
    textAlign: TextAlign,
    compact: Boolean
) {
    val formatted = now.format(DateTimeFormatter.ofPattern(widget.dateFormat.pattern, Locale.getDefault())).uppercase()
    SoftWidgetPill(color = color, compact = compact) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(if (compact) 2.5.dp else 3.dp)
                    .height(if (compact) 12.dp else 16.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.75f))
            )
            AnimatedContent(
                targetState = formatted,
                transitionSpec = {
                    (fadeIn(tween(260)) + slideInVertically(tween(260)) { it / 4 })
                        .togetherWith(fadeOut(tween(180)) + slideOutVertically(tween(180)) { -it / 4 })
                },
                label = "date_text"
            ) { label ->
                Text(
                    text = label,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = if (compact) 10.sp else 14.sp,
                    letterSpacing = 1.6.sp,
                    color = color,
                    textAlign = textAlign,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun BatteryWidgetView(
    battery: BatteryState,
    color: Color,
    hAlign: Alignment.Horizontal,
    compact: Boolean
) {
    val transition = rememberInfiniteTransition(label = "charge_pulse")
    val pulse by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val fillFraction by animateFloatAsState(
        targetValue = (battery.level / 100f).coerceIn(0.04f, 1f),
        animationSpec = tween(500, easing = FastOutSlowInEasing),
        label = "battery_fill"
    )

    SoftWidgetPill(color = color, compact = compact) {
        Column(horizontalAlignment = hAlign, verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(if (compact) 6.dp else 8.dp)
                        .clip(CircleShape)
                        .background(color.copy(alpha = if (battery.isCharging) pulse else 0.72f))
                )
                Text(
                    text = "${battery.level}%",
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = if (compact) 12.sp else 19.sp,
                    color = color
                )
                if (battery.isCharging) {
                    Text(
                        text = if (battery.isWireless) "WIRELESS" else battery.chargeSource,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = if (compact) 8.sp else 10.sp,
                        letterSpacing = 1.2.sp,
                        color = color.copy(alpha = 0.72f * pulse)
                    )
                }
            }
            // Smooth soft capsule battery progress track
            Box(
                modifier = Modifier
                    .width(if (compact) 68.dp else 112.dp)
                    .height(if (compact) 4.dp else 5.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.14f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fillFraction)
                        .height(if (compact) 4.dp else 5.dp)
                        .clip(CircleShape)
                        .background(color.copy(alpha = if (battery.isCharging) 0.55f + 0.45f * pulse else 0.92f))
                )
            }
        }
    }
}

@Composable
private fun WeatherWidgetView(
    data: WidgetLiveData,
    color: Color,
    hAlign: Alignment.Horizontal,
    compact: Boolean
) {
    val cached = data.weather
    val tempText = if (cached != null) {
        val value = if (data.temperatureUnit == TemperatureUnit.FAHRENHEIT) {
            WeatherRepository.celsiusToFahrenheit(cached.temperatureCelsius)
        } else {
            cached.temperatureCelsius
        }
        "${Math.round(value)}${data.temperatureUnit.symbol}"
    } else {
        "--${data.temperatureUnit.symbol}"
    }
    val condition = cached?.conditionLabel?.uppercase() ?: "OFFLINE"
    val city = (cached?.city ?: data.weatherCityFallback).uppercase()
    val icon = weatherIcon(cached?.weatherCode ?: -1)

    val floatAnim = rememberInfiniteTransition(label = "weather_bob")
    val bobOffset by floatAnim.animateFloat(
        initialValue = -1.5f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bob"
    )

    SoftWidgetPill(color = color, compact = compact) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(if (compact) 24.dp else 36.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = condition,
                    tint = color,
                    modifier = Modifier
                        .size(if (compact) 14.dp else 20.dp)
                        .graphicsLayer { translationY = bobOffset.dp.toPx() }
                )
            }
            Column(horizontalAlignment = hAlign) {
                AnimatedContent(
                    targetState = tempText,
                    transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(180)) },
                    label = "weather_temp"
                ) { temp ->
                    Text(
                        text = temp,
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = if (compact) 13.sp else 21.sp,
                        color = color
                    )
                }
                Text(
                    text = "$city · $condition",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = if (compact) 7.5.sp else 10.sp,
                    letterSpacing = 1.sp,
                    color = color.copy(alpha = 0.65f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun weatherIcon(code: Int): ImageVector = when (code) {
    0, 1 -> Icons.Outlined.WbSunny
    2, 3, 45, 48 -> Icons.Outlined.Cloud
    51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> Icons.Outlined.WaterDrop
    71, 73, 75, 77, 85, 86 -> Icons.Outlined.AcUnit
    95, 96, 99 -> Icons.Outlined.Thunderstorm
    else -> Icons.Outlined.Cloud
}

@Composable
private fun CalendarWidgetView(
    data: WidgetLiveData,
    color: Color,
    hAlign: Alignment.Horizontal,
    compact: Boolean
) {
    val today = data.now.toLocalDate()
    val monthShort = today.format(DateTimeFormatter.ofPattern("MMM", Locale.getDefault())).uppercase()

    SoftWidgetPill(color = color, compact = compact) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)
        ) {
            // Soft rounded day badge
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(if (compact) 8.dp else 12.dp))
                    .background(color.copy(alpha = 0.14f))
                    .padding(horizontal = if (compact) 7.dp else 10.dp, vertical = if (compact) 4.dp else 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = monthShort,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = if (compact) 7.sp else 9.sp,
                    letterSpacing = 1.sp,
                    color = color.copy(alpha = 0.72f)
                )
                Text(
                    text = String.format("%02d", today.dayOfMonth),
                    fontFamily = DotoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (compact) 14.sp else 22.sp,
                    color = color
                )
            }

            Column(horizontalAlignment = hAlign, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = today.format(DateTimeFormatter.ofPattern("EEEE", Locale.getDefault())).uppercase(),
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = if (compact) 10.sp else 13.sp,
                    color = color
                )
                if (data.hasCalendarPermission && data.calendarEvents.isNotEmpty()) {
                    val ev = data.calendarEvents.first()
                    Text(
                        text = "${ev.title} · ${ev.startTimeFormatted}",
                        fontFamily = InterFontFamily,
                        fontSize = if (compact) 8.sp else 11.sp,
                        color = color.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Text(
                        text = if (data.hasCalendarPermission) "CLEAR SCHEDULE" else "CALENDAR OFF",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = if (compact) 7.5.sp else 9.5.sp,
                        letterSpacing = 0.8.sp,
                        color = color.copy(alpha = 0.55f),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun MusicWidgetView(
    media: ActiveMediaState,
    showAlbumArt: Boolean,
    color: Color,
    hAlign: Alignment.Horizontal,
    compact: Boolean,
    interactive: Boolean,
    onPrev: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit
) {
    SoftWidgetPill(color = color, compact = compact) {
        Column(horizontalAlignment = hAlign) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (showAlbumArt && media.albumArt != null) {
                    Image(
                        bitmap = media.albumArt.asImageBitmap(),
                        contentDescription = media.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(if (compact) 24.dp else 38.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(if (compact) 22.dp else 34.dp)
                            .clip(CircleShape)
                            .background(color.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (media.isPlaying) {
                            MiniEqualizer(color = color, compact = compact)
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.MusicNote,
                                contentDescription = null,
                                tint = color,
                                modifier = Modifier.size(if (compact) 11.dp else 16.dp)
                            )
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f, fill = false)) {
                    Text(
                        text = when {
                            !media.hasPermission -> "MEDIA OFF"
                            !media.hasActiveSession -> "IDLE"
                            else -> media.title
                        },
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = if (compact) 10.sp else 13.sp,
                        color = color,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (media.hasActiveSession) {
                        Text(
                            text = media.artist,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = if (compact) 7.5.sp else 10.sp,
                            color = color.copy(alpha = 0.65f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            if (interactive && media.hasActiveSession && !compact) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onPrev) {
                        Icon(Icons.Outlined.SkipPrevious, contentDescription = stringResource(R.string.cd_previous_track), tint = color)
                    }
                    IconButton(
                        onClick = onPlayPause,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(color.copy(alpha = 0.14f))
                    ) {
                        Icon(
                            if (media.isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                            contentDescription = stringResource(R.string.cd_play_pause),
                            tint = color
                        )
                    }
                    IconButton(onClick = onNext) {
                        Icon(Icons.Outlined.SkipNext, contentDescription = stringResource(R.string.cd_next_track), tint = color)
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniEqualizer(color: Color, compact: Boolean) {
    val transition = rememberInfiniteTransition(label = "eq")
    val bar1 by transition.animateFloat(0.28f, 0.95f, infiniteRepeatable(tween(460, easing = LinearEasing), RepeatMode.Reverse), label = "b1")
    val bar2 by transition.animateFloat(0.95f, 0.30f, infiniteRepeatable(tween(380, easing = LinearEasing), RepeatMode.Reverse), label = "b2")
    val bar3 by transition.animateFloat(0.45f, 0.85f, infiniteRepeatable(tween(520, easing = LinearEasing), RepeatMode.Reverse), label = "b3")
    val maxH = if (compact) 11.dp else 16.dp
    val barW = if (compact) 2.dp else 2.5.dp

    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier.height(maxH)
    ) {
        listOf(bar1, bar2, bar3).forEach { f ->
            Box(
                modifier = Modifier
                    .width(barW)
                    .height(maxH * f)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

@Composable
private fun AlarmWidgetView(
    alarm: NextAlarmInfo,
    color: Color,
    hAlign: Alignment.Horizontal,
    compact: Boolean
) {
    val pulseAnim = rememberInfiniteTransition(label = "alarm_pulse")
    val dotAlpha by pulseAnim.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1300, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "dot"
    )

    SoftWidgetPill(color = color, compact = compact) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(if (compact) 22.dp else 34.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Alarm,
                    contentDescription = null,
                    tint = color.copy(alpha = if (alarm.hasAlarm) dotAlpha else 0.55f),
                    modifier = Modifier.size(if (compact) 12.dp else 18.dp)
                )
            }
            Column(horizontalAlignment = hAlign) {
                Text(
                    text = alarm.formattedTime,
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = if (compact) 11.sp else 17.sp,
                    color = color,
                    maxLines = 1
                )
                Text(
                    text = alarm.remainingText,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = if (compact) 7.5.sp else 10.sp,
                    letterSpacing = 1.sp,
                    color = color.copy(alpha = 0.62f),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun TimerWidgetView(
    timer: TimerState,
    remainingMillis: Long,
    color: Color,
    hAlign: Alignment.Horizontal,
    compact: Boolean,
    interactive: Boolean,
    onToggle: () -> Unit,
    onReset: () -> Unit
) {
    val totalMillis = (timer.durationSeconds * 1000L).coerceAtLeast(1000L)
    val progress by animateFloatAsState(
        targetValue = (remainingMillis.toFloat() / totalMillis.toFloat()).coerceIn(0f, 1f),
        animationSpec = tween(350),
        label = "timer_prog"
    )

    SoftWidgetPill(color = color, compact = compact) {
        Column(horizontalAlignment = hAlign, verticalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (timer.isFinished) "DONE" else "TIMER",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = if (compact) 7.5.sp else 9.5.sp,
                    letterSpacing = 1.4.sp,
                    color = color.copy(alpha = 0.68f)
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = TimerStopwatchController.formatDuration(remainingMillis),
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = if (compact) 13.sp else 23.sp,
                    color = color
                )
                if (interactive && !compact) {
                    Spacer(modifier = Modifier.width(6.dp))
                    IconButton(
                        onClick = onToggle,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(color.copy(alpha = 0.14f))
                    ) {
                        Icon(
                            if (timer.isRunning) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                            contentDescription = stringResource(R.string.cd_timer_start),
                            tint = color,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onReset) {
                        Icon(
                            Icons.Outlined.Refresh,
                            contentDescription = stringResource(R.string.cd_timer_reset),
                            tint = color.copy(alpha = 0.72f),
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
            // Soft progress bar
            Box(
                modifier = Modifier
                    .width(if (compact) 68.dp else 124.dp)
                    .height(if (compact) 3.dp else 4.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.14f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(if (compact) 3.dp else 4.dp)
                        .clip(CircleShape)
                        .background(color)
                )
            }
        }
    }
}

@Composable
private fun StopwatchWidgetView(
    stopwatch: StopwatchState,
    elapsedMillis: Long,
    color: Color,
    hAlign: Alignment.Horizontal,
    compact: Boolean,
    interactive: Boolean,
    onToggle: () -> Unit,
    onReset: () -> Unit
) {
    val pulseAnim = rememberInfiniteTransition(label = "sw_pulse")
    val dotAlpha by pulseAnim.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(700, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "sw_dot"
    )

    SoftWidgetPill(color = color, compact = compact) {
        Column(horizontalAlignment = hAlign) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Box(
                    modifier = Modifier
                        .size(if (compact) 5.dp else 6.dp)
                        .clip(CircleShape)
                        .background(color.copy(alpha = if (stopwatch.isRunning) dotAlpha else 0.4f))
                )
                Text(
                    text = "STOPWATCH",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = if (compact) 7.5.sp else 9.5.sp,
                    letterSpacing = 1.4.sp,
                    color = color.copy(alpha = 0.68f)
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = TimerStopwatchController.formatDuration(elapsedMillis),
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = if (compact) 13.sp else 23.sp,
                    color = color
                )
                if (interactive && !compact) {
                    Spacer(modifier = Modifier.width(6.dp))
                    IconButton(
                        onClick = onToggle,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(color.copy(alpha = 0.14f))
                    ) {
                        Icon(
                            if (stopwatch.isRunning) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                            contentDescription = stringResource(R.string.cd_stopwatch_start),
                            tint = color,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onReset) {
                        Icon(
                            Icons.Outlined.Refresh,
                            contentDescription = stringResource(R.string.cd_stopwatch_reset),
                            tint = color.copy(alpha = 0.72f),
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomTextWidgetView(
    widget: WidgetInstance,
    now: LocalDateTime,
    color: Color,
    textAlign: TextAlign,
    compact: Boolean
) {
    val sizeSp = if (compact) (widget.customTextSizeSp * 0.66f).coerceAtLeast(10f) else widget.customTextSizeSp
    val resolved = TextWidgetFormatter.resolveTemplate(widget.customText.ifBlank { "NOX STANBY" }, now)
    SoftWidgetPill(color = color, compact = compact) {
        AnimatedContent(
            targetState = resolved,
            transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(160)) },
            label = "custom_text"
        ) { text ->
            Text(
                text = text,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = sizeSp.sp,
                letterSpacing = 1.2.sp,
                color = color,
                textAlign = textAlign,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TextBadgeWidgetView(
    text: String,
    subtitle: String?,
    color: Color,
    hAlign: Alignment.Horizontal,
    textAlign: TextAlign,
    compact: Boolean
) {
    SoftWidgetPill(color = color, compact = compact) {
        Column(horizontalAlignment = hAlign, verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 4.dp)) {
            AnimatedContent(
                targetState = text,
                transitionSpec = {
                    (fadeIn(tween(260)) + slideInVertically(tween(260)) { it / 4 })
                        .togetherWith(fadeOut(tween(180)) + slideOutVertically(tween(180)) { -it / 4 })
                },
                label = "text_badge"
            ) { label ->
                Text(
                    text = label,
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = if (compact) 11.sp else 18.sp,
                    letterSpacing = 1.8.sp,
                    color = color,
                    textAlign = textAlign,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = if (compact) 7.5.sp else 10.sp,
                    letterSpacing = 1.2.sp,
                    color = color.copy(alpha = 0.62f),
                    textAlign = textAlign,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

object TextWidgetFormatter {
    fun dayName(now: LocalDateTime, short: Boolean): String =
        now.format(DateTimeFormatter.ofPattern(if (short) "EEE" else "EEEE", Locale.getDefault())).uppercase()

    fun monthName(now: LocalDateTime, short: Boolean): String =
        now.format(DateTimeFormatter.ofPattern(if (short) "MMM" else "MMMM", Locale.getDefault())).uppercase()

    fun greeting(now: LocalDateTime): String = when (now.hour) {
        in 5..11 -> "GOOD MORNING"
        in 12..16 -> "GOOD AFTERNOON"
        in 17..20 -> "GOOD EVENING"
        else -> "GOOD NIGHT"
    }

    fun weekInfo(now: LocalDateTime): String {
        val week = now.get(java.time.temporal.WeekFields.of(Locale.getDefault()).weekOfWeekBasedYear())
        return "WEEK $week"
    }

    fun resolveTemplate(template: String, now: LocalDateTime): String {
        val week = now.get(java.time.temporal.WeekFields.of(Locale.getDefault()).weekOfWeekBasedYear())
        return template
            .replace("{day}", dayName(now, short = false), ignoreCase = true)
            .replace("{day3}", dayName(now, short = true), ignoreCase = true)
            .replace("{month}", monthName(now, short = false), ignoreCase = true)
            .replace("{month3}", monthName(now, short = true), ignoreCase = true)
            .replace("{date}", now.format(DateTimeFormatter.ofPattern("dd MMM", Locale.getDefault())).uppercase(), ignoreCase = true)
            .replace("{week}", "WK $week", ignoreCase = true)
            .replace("{year}", now.year.toString(), ignoreCase = true)
    }
}

@Composable
private fun WorldClockWidgetView(
    data: WidgetLiveData,
    color: Color,
    hAlign: Alignment.Horizontal,
    compact: Boolean
) {
    val cities = data.worldClocks.ifEmpty {
        listOf(WorldClockCityEntity(city = "UTC", zoneId = "UTC"))
    }
    val formatter = DateTimeFormatter.ofPattern(if (data.is24Hour) "HH:mm" else "h:mm a", Locale.getDefault())
    val visible = if (compact) cities.take(2) else cities.take(3)

    SoftWidgetPill(color = color, compact = compact) {
        Column(horizontalAlignment = hAlign, verticalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 5.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Icon(
                    imageVector = Icons.Outlined.Public,
                    contentDescription = null,
                    tint = color.copy(alpha = 0.68f),
                    modifier = Modifier.size(if (compact) 10.dp else 13.dp)
                )
                Text(
                    text = "WORLD",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = if (compact) 7.5.sp else 9.5.sp,
                    letterSpacing = 1.4.sp,
                    color = color.copy(alpha = 0.65f)
                )
            }
            visible.forEach { item ->
                val zonedTime = try {
                    ZonedDateTime.ofInstant(Instant.ofEpochMilli(data.nowMillis), ZoneId.of(item.zoneId))
                } catch (_: Exception) {
                    ZonedDateTime.ofInstant(Instant.ofEpochMilli(data.nowMillis), ZoneId.of("UTC"))
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = item.city,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = if (compact) 8.sp else 11.sp,
                        color = color.copy(alpha = 0.68f),
                        maxLines = 1
                    )
                    Text(
                        text = zonedTime.format(formatter).uppercase(),
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = if (compact) 10.sp else 14.sp,
                        color = color,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

object TimeProgressCalculator {
    fun dayProgress(now: LocalDateTime): Float {
        val elapsedSec = now.hour * 3600 + now.minute * 60 + now.second
        return (elapsedSec / 86400f).coerceIn(0f, 1f)
    }

    fun weekProgress(now: LocalDateTime): Float {
        val dayIndex = now.dayOfWeek.value - 1 // Monday = 0 .. Sunday = 6
        return ((dayIndex + dayProgress(now)) / 7f).coerceIn(0f, 1f)
    }

    fun monthProgress(now: LocalDateTime): Float {
        val daysInMonth = now.toLocalDate().lengthOfMonth().coerceAtLeast(1)
        val dayIndex = now.dayOfMonth - 1
        return ((dayIndex + dayProgress(now)) / daysInMonth.toFloat()).coerceIn(0f, 1f)
    }

    fun yearProgress(now: LocalDateTime): Float {
        val daysInYear = now.toLocalDate().lengthOfYear().coerceAtLeast(1)
        val dayIndex = now.dayOfYear - 1
        return ((dayIndex + dayProgress(now)) / daysInYear.toFloat()).coerceIn(0f, 1f)
    }
}

@Composable
private fun ProgressBarWidgetView(
    widget: WidgetInstance,
    data: WidgetLiveData,
    color: Color,
    hAlign: Alignment.Horizontal,
    compact: Boolean
) {
    val now = data.now
    val timeFmt = DateTimeFormatter.ofPattern(if (data.is24Hour) "HH:mm" else "h:mm a", Locale.getDefault())
    val dateFmt = DateTimeFormatter.ofPattern("EEE, dd MMM", Locale.getDefault())
    val bars = buildList {
        if (widget.showDayProgress) add("DAY" to TimeProgressCalculator.dayProgress(now))
        if (widget.showWeekProgress) add("WEEK" to TimeProgressCalculator.weekProgress(now))
        if (widget.showMonthProgress) add("MONTH" to TimeProgressCalculator.monthProgress(now))
        if (widget.showYearProgress) add("YEAR" to TimeProgressCalculator.yearProgress(now))
    }.ifEmpty {
        listOf(
            "DAY" to TimeProgressCalculator.dayProgress(now),
            "WEEK" to TimeProgressCalculator.weekProgress(now),
            "MONTH" to TimeProgressCalculator.monthProgress(now)
        )
    }
    val trackWidth = if (compact) 86.dp else 172.dp
    val trackHeight = if (compact) 4.dp else 6.dp

    SoftWidgetPill(color = color, compact = compact) {
        Column(
            horizontalAlignment = hAlign,
            verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp)
        ) {
            // Header with live Time + Date
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp)
            ) {
                Text(
                    text = now.format(timeFmt).uppercase(),
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = if (compact) 11.sp else 16.sp,
                    color = color,
                    maxLines = 1
                )
                Box(
                    modifier = Modifier
                        .size(if (compact) 3.dp else 4.dp)
                        .clip(CircleShape)
                        .background(color.copy(alpha = 0.45f))
                )
                Text(
                    text = now.format(dateFmt).uppercase(),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = if (compact) 8.sp else 11.sp,
                    letterSpacing = 1.sp,
                    color = color.copy(alpha = 0.72f),
                    maxLines = 1
                )
            }

            // Animated Day / Week / Month / Year progress bars
            bars.forEach { (label, target) ->
                val animatedFill by animateFloatAsState(
                    targetValue = target.coerceIn(0.02f, 1f),
                    animationSpec = tween(480, easing = FastOutSlowInEasing),
                    label = "prog_$label"
                )
                val pct = (target * 100f).toInt().coerceIn(0, 100)
                Column(verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 3.dp)) {
                    Row(
                        modifier = Modifier.width(trackWidth),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = label,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = if (compact) 7.sp else 9.5.sp,
                            letterSpacing = 1.2.sp,
                            color = color.copy(alpha = 0.66f),
                            maxLines = 1
                        )
                        Text(
                            text = "$pct%",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (compact) 7.sp else 9.5.sp,
                            color = color,
                            maxLines = 1
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(trackWidth)
                            .height(trackHeight)
                            .clip(CircleShape)
                            .background(color.copy(alpha = 0.14f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedFill)
                                .height(trackHeight)
                                .clip(CircleShape)
                                .background(color)
                        )
                    }
                }
            }
        }
    }
}
