package com.example.standby

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ClockStyle
import com.example.model.NoxPreferences
import com.example.model.StandbyDoubleTapAction
import androidx.compose.ui.platform.LocalView
import com.example.ui.components.NoxHaptics
import com.example.ui.components.StandbyDisplayCanvas
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NothingRed
import com.example.ui.theme.PureWhite
import com.example.ui.widgets.WidgetLiveData
import kotlinx.coroutines.delay

@Composable
fun StandbyOverlayContent(
    prefs: NoxPreferences,
    liveData: WidgetLiveData,
    landscape: Boolean,
    nightModeActive: Boolean,
    touchLocked: Boolean,
    onToggleTouchLock: () -> Unit,
    onToggleNightMode: () -> Unit,
    onCycleClock: (Int) -> Unit,
    onOpenCustomize: () -> Unit,
    onExitStandby: () -> Unit,
    onUserActivity: () -> Unit,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onToggleStopwatch: () -> Unit,
    onResetStopwatch: () -> Unit,
    onMediaPrev: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    isDreamService: Boolean = false
) {
    val haptics = LocalHapticFeedback.current
    val view = LocalView.current
    val noxHaptics = remember(view, prefs.hapticFeedback) { NoxHaptics(view, prefs.hapticFeedback) }
    var showControls by remember { mutableStateOf(false) }
    var dragAccum by remember { mutableFloatStateOf(0f) }

    // Auto-hide controls overlay after 4.5s
    LaunchedEffect(showControls) {
        if (showControls) {
            delay(4500L)
            showControls = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AmoledBlack)
            .pointerInput(touchLocked, isDreamService, prefs.standbyDoubleTapAction, prefs.hapticFeedback, noxHaptics) {
                detectTapGestures(
                    onDoubleTap = {
                        onUserActivity()
                        when (prefs.standbyDoubleTapAction) {
                            StandbyDoubleTapAction.SHOW_CONTROLS -> {
                                noxHaptics.tap()
                                showControls = !showControls
                            }
                            StandbyDoubleTapAction.NIGHT_MODE -> {
                                noxHaptics.tap()
                                onToggleNightMode()
                            }
                            StandbyDoubleTapAction.NEXT_CLOCK -> if (!touchLocked) {
                                noxHaptics.softClockSwitch()
                                onCycleClock(1)
                            }
                            StandbyDoubleTapAction.LOCK_TOUCH -> {
                                noxHaptics.click()
                                onToggleTouchLock()
                            }
                        }
                    },
                    onLongPress = {
                        onUserActivity()
                        if (!touchLocked && !isDreamService) {
                            if (prefs.hapticFeedback) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onOpenCustomize()
                        }
                    },
                    onTap = {
                        onUserActivity()
                        when {
                            isDreamService -> onExitStandby()
                            prefs.standbyDoubleTapAction != StandbyDoubleTapAction.SHOW_CONTROLS -> showControls = !showControls
                        }
                    }
                )
            }
            .pointerInput(touchLocked, prefs.hapticFeedback, noxHaptics) {
                if (!touchLocked) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragAccum = 0f },
                        onHorizontalDrag = { _, dragAmount ->
                            dragAccum += dragAmount
                        },
                        onDragEnd = {
                            if (dragAccum > 140f) {
                                onUserActivity()
                                noxHaptics.softClockSwitch()
                                onCycleClock(-1)
                            } else if (dragAccum < -140f) {
                                onUserActivity()
                                noxHaptics.softClockSwitch()
                                onCycleClock(1)
                            }
                            dragAccum = 0f
                        }
                    )
                }
            }
    ) {
        StandbyDisplayCanvas(
            prefs = prefs,
            liveData = liveData,
            landscape = landscape,
            nightModeActive = nightModeActive,
            compact = false,
            interactiveWidgets = !touchLocked,
            onToggleTimer = onToggleTimer,
            onResetTimer = onResetTimer,
            onToggleStopwatch = onToggleStopwatch,
            onResetStopwatch = onResetStopwatch,
            onMediaPrev = onMediaPrev,
            onMediaPlayPause = onMediaPlayPause,
            onMediaNext = onMediaNext
        )

        // Subtle style label toast when controls appear
        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 24.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = AmoledBlack.copy(alpha = 0.88f)
            ) {
                Text(
                    text = "${prefs.clockStyle.displayName.uppercase()}  ·  SWIPE TO SWITCH",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    letterSpacing = 1.4.sp,
                    color = PureWhite,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        // Floating controls pill (hidden until double-tap; completely invisible in Standby)
        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 28.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(32.dp),
                color = AmoledBlack.copy(alpha = 0.92f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = {
                            onUserActivity()
                            onToggleTouchLock()
                        },
                        modifier = Modifier.testTag("standby_touch_lock_button")
                    ) {
                        Icon(
                            imageVector = if (touchLocked) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                            contentDescription = stringResource(R.string.cd_lock_touch),
                            tint = if (touchLocked) NothingRed else PureWhite
                        )
                    }

                    IconButton(
                        onClick = {
                            onUserActivity()
                            onToggleNightMode()
                        },
                        modifier = Modifier.testTag("standby_night_mode_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DarkMode,
                            contentDescription = stringResource(R.string.cd_night_mode),
                            tint = if (nightModeActive) NothingRed else PureWhite
                        )
                    }

                    if (!isDreamService) {
                        IconButton(
                            onClick = {
                                onUserActivity()
                                onOpenCustomize()
                            },
                            modifier = Modifier.testTag("standby_customize_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = stringResource(R.string.cd_customize_shortcut),
                                tint = PureWhite
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = PureWhite,
                        onClick = onExitStandby,
                        modifier = Modifier.testTag("standby_exit_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.action_exit_standby),
                                tint = AmoledBlack,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "EXIT",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                letterSpacing = 1.sp,
                                color = AmoledBlack
                            )
                        }
                    }
                }
            }
        }
    }
}

fun nextClockStyle(current: ClockStyle, step: Int): ClockStyle {
    val entries = ClockStyle.entries
    val idx = entries.indexOf(current).takeIf { it >= 0 } ?: 0
    val nextIdx = (idx + step + entries.size) % entries.size
    return entries[nextIdx]
}
