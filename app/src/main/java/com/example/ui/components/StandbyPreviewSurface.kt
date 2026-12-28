package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ClockAlignment
import com.example.model.ClockStyle
import com.example.model.NoxColors
import com.example.model.NoxPreferences
import com.example.model.StandbyLayoutMode
import com.example.ui.clocks.ClockRenderer
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NothingRed
import com.example.ui.theme.PureWhite
import com.example.ui.widgets.WidgetLiveData
import com.example.ui.widgets.WidgetRenderer
import kotlinx.coroutines.delay

// Subtle AMOLED burn-in shift grid (in dp)
private val SHIFT_STEPS = listOf(
    0 to 0, 4 to 2, 6 to -3, -3 to -4, -5 to 3, 2 to 5, -4 to -1, 5 to 0
)

@Composable
fun SwipeableStandbyPreview(
    clockStyle: ClockStyle,
    onCycleClock: (Int) -> Unit,
    modifier: Modifier = Modifier,
    showGestureTutorial: Boolean = false,
    onTutorialCompleted: () -> Unit = {},
    content: @Composable BoxScope.() -> Unit
) {
    val haptics = rememberNoxHaptics()
    val scope = rememberCoroutineScope()
    val dragOffset = remember { Animatable(0f) }
    val demoOffset = remember { Animatable(0f) }
    val demoAlpha = remember { Animatable(1f) }
    val indicatorOffset = remember { Animatable(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var tutorialDismissedLocal by remember { mutableStateOf(false) }
    var demoLabel by remember(clockStyle) { mutableStateOf(clockStyle.displayName) }
    var switchCounter by remember { mutableIntStateOf(0) }
    var showBadge by remember { mutableStateOf(false) }

    val tutorialVisible = showGestureTutorial && !tutorialDismissedLocal

    LaunchedEffect(switchCounter) {
        if (switchCounter > 0) {
            showBadge = true
            delay(1100L)
            showBadge = false
        }
    }

    LaunchedEffect(tutorialVisible, isDragging, clockStyle) {
        if (!tutorialVisible || isDragging) {
            demoLabel = clockStyle.displayName
            demoOffset.animateTo(0f, tween(180))
            demoAlpha.animateTo(1f, tween(180))
            indicatorOffset.animateTo(0f, tween(180))
            return@LaunchedEffect
        }
        val entries = ClockStyle.entries
        val currentIdx = entries.indexOf(clockStyle).takeIf { it >= 0 } ?: 0
        val nextName = entries[(currentIdx + 1) % entries.size].displayName
        while (true) {
            delay(650L)
            // Swipe-up demonstration with subtle clock preview transition
            launch { indicatorOffset.animateTo(-18f, tween(520, easing = FastOutSlowInEasing)) }
            launch { demoAlpha.animateTo(0.35f, tween(380, easing = FastOutSlowInEasing)) }
            demoOffset.animateTo(-32f, tween(520, easing = FastOutSlowInEasing))
            demoLabel = nextName
            demoOffset.snapTo(26f)
            launch { demoAlpha.animateTo(1f, tween(380, easing = FastOutSlowInEasing)) }
            launch { indicatorOffset.animateTo(0f, tween(420, easing = FastOutSlowInEasing)) }
            demoOffset.animateTo(0f, tween(420, easing = FastOutSlowInEasing))
            delay(950L)

            // Swipe-down demonstration returning to current clock face
            launch { indicatorOffset.animateTo(18f, tween(520, easing = FastOutSlowInEasing)) }
            launch { demoAlpha.animateTo(0.35f, tween(380, easing = FastOutSlowInEasing)) }
            demoOffset.animateTo(32f, tween(520, easing = FastOutSlowInEasing))
            demoLabel = clockStyle.displayName
            demoOffset.snapTo(-26f)
            launch { demoAlpha.animateTo(1f, tween(380, easing = FastOutSlowInEasing)) }
            launch { indicatorOffset.animateTo(0f, tween(420, easing = FastOutSlowInEasing)) }
            demoOffset.animateTo(0f, tween(420, easing = FastOutSlowInEasing))
            delay(1350L)
        }
    }

    Box(
        modifier = modifier.pointerInput(Unit) {
            val thresholdPx = 68.dp.toPx()
            var triggered = false
            var accum = 0f
            detectVerticalDragGestures(
                onDragStart = {
                    isDragging = true
                    triggered = false
                    accum = 0f
                },
                onVerticalDrag = { change, dragAmount ->
                    change.consume()
                    accum += dragAmount
                    // Give instant 1:1 rubber-band visual follow while dragging
                    val visual = (accum * 0.42f).coerceIn(-46f, 46f)
                    scope.launch { dragOffset.snapTo(visual) }

                    // Switch immediately once finger crosses threshold — zero lag waiting for finger lift
                    if (!triggered && accum < -thresholdPx) {
                        triggered = true
                        haptics.tap()
                        if (showGestureTutorial && !tutorialDismissedLocal) {
                            tutorialDismissedLocal = true
                            onTutorialCompleted()
                        }
                        onCycleClock(1)
                        switchCounter++
                        accum = 0f
                        scope.launch { dragOffset.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium)) }
                    } else if (!triggered && accum > thresholdPx) {
                        triggered = true
                        haptics.tap()
                        if (showGestureTutorial && !tutorialDismissedLocal) {
                            tutorialDismissedLocal = true
                            onTutorialCompleted()
                        }
                        onCycleClock(-1)
                        switchCounter++
                        accum = 0f
                        scope.launch { dragOffset.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium)) }
                    }
                },
                onDragEnd = {
                    isDragging = false
                    triggered = false
                    accum = 0f
                    scope.launch { dragOffset.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium)) }
                },
                onDragCancel = {
                    isDragging = false
                    triggered = false
                    accum = 0f
                    scope.launch { dragOffset.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium)) }
                }
            )
        }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationY = dragOffset.value + demoOffset.value
                    alpha = demoAlpha.value
                }
        ) {
            content()
        }

        // First-time minimal monochrome animated gesture tutorial overlay (never shown in Standby Mode)
        AnimatedVisibility(
            visible = tutorialVisible,
            enter = fadeIn(tween(360)),
            exit = fadeOut(tween(420)),
            modifier = Modifier
                .fillMaxSize()
                .testTag("swipe_gesture_tutorial")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AmoledBlack.copy(alpha = 0.48f))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val upHighlight = (-indicatorOffset.value / 18f).coerceIn(0f, 1f)
                    val downHighlight = (indicatorOffset.value / 18f).coerceIn(0f, 1f)

                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowUp,
                        contentDescription = null,
                        tint = PureWhite.copy(alpha = 0.48f + 0.52f * upHighlight),
                        modifier = Modifier
                            .size(18.dp)
                            .graphicsLayer { translationY = (indicatorOffset.value * 0.25f) }
                    )

                    Box(
                        modifier = Modifier.height(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(1.5.dp)
                                .height(26.dp)
                                .background(PureWhite.copy(alpha = 0.24f), CircleShape)
                        )
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .graphicsLayer { translationY = indicatorOffset.value }
                                .background(PureWhite, CircleShape)
                        )
                    }

                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = PureWhite.copy(alpha = 0.48f + 0.52f * downHighlight),
                        modifier = Modifier
                            .size(18.dp)
                            .graphicsLayer { translationY = (indicatorOffset.value * 0.25f) }
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = AmoledBlack.copy(alpha = 0.80f)
                    ) {
                        Text(
                            text = "Swipe up or down to change clock faces.",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 10.sp,
                            letterSpacing = 0.3.sp,
                            color = PureWhite,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }

                    AnimatedContent(
                        targetState = demoLabel.uppercase(),
                        transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
                        label = "tutorial_demo_clock"
                    ) { label ->
                        Text(
                            text = label,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 8.5.sp,
                            letterSpacing = 1.4.sp,
                            color = PureWhite.copy(alpha = 0.68f),
                            maxLines = 1
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showBadge,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(260)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = AmoledBlack.copy(alpha = 0.88f)
            ) {
                Text(
                    text = clockStyle.displayName.uppercase(),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 10.sp,
                    letterSpacing = 1.2.sp,
                    color = PureWhite,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
fun StandbyDisplayCanvas(
    prefs: NoxPreferences,
    liveData: WidgetLiveData,
    landscape: Boolean,
    nightModeActive: Boolean,
    compact: Boolean,
    interactiveWidgets: Boolean,
    onToggleTimer: () -> Unit = {},
    onResetTimer: () -> Unit = {},
    onToggleStopwatch: () -> Unit = {},
    onResetStopwatch: () -> Unit = {},
    onMediaPrev: () -> Unit = {},
    onMediaPlayPause: () -> Unit = {},
    onMediaNext: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var shiftIdx by remember { mutableIntStateOf(0) }
    LaunchedEffect(prefs.burnInProtectionEnabled, prefs.burnInIntervalSeconds, compact) {
        if (!prefs.burnInProtectionEnabled || compact) {
            shiftIdx = 0
            return@LaunchedEffect
        }
        while (true) {
            delay(prefs.burnInIntervalSeconds.coerceAtLeast(15) * 1000L)
            shiftIdx = (shiftIdx + 1) % SHIFT_STEPS.size
        }
    }

    val targetOffset = if (prefs.burnInProtectionEnabled && !compact) SHIFT_STEPS[shiftIdx] else (0 to 0)
    val burnInX by animateDpAsState(targetOffset.first.dp, tween(1400, easing = LinearEasing), label = "burn_x")
    val burnInY by animateDpAsState(targetOffset.second.dp, tween(1400, easing = LinearEasing), label = "burn_y")

    val dimFactor = if (nightModeActive) 0.52f else 1f
    val lowBatteryOverride = prefs.lowBatteryRedTint && liveData.battery.level in 0..20 && !liveData.battery.isCharging
    val rawClockColor = if (lowBatteryOverride) NothingRed else NoxColors.parseHex(prefs.clockColorHex)
    val clockColor = NoxColors.applyNightTint(rawClockColor, nightModeActive, prefs.nightModeRedMono, dimFactor * prefs.clockOpacity)
    val activeWidgets = remember(prefs.widgets, prefs.standbyLayoutMode) {
        if (prefs.standbyLayoutMode == StandbyLayoutMode.CLOCK_ONLY) emptyList()
        else prefs.widgets.filter { it.visible }.sortedBy { it.order }
    }
    val clockContentAlignment = when (prefs.clockAlignment) {
        ClockAlignment.START -> Alignment.CenterStart
        ClockAlignment.CENTER -> Alignment.Center
        ClockAlignment.END -> Alignment.CenterEnd
    }
    val widgetGap = (if (compact) prefs.widgetSpacing.compactDp else prefs.widgetSpacing.fullDp).dp
    val canvasPadding = (if (compact) (prefs.standbyPaddingDp * 0.5f).coerceAtLeast(8f) else prefs.standbyPaddingDp.toFloat()).dp
    val useSideBySide = landscape && prefs.standbyLayoutMode == StandbyLayoutMode.SPLIT
    val glowModifier = if (prefs.clockGlowEnabled) {
        Modifier.drawBehind {
            val radius = maxOf(size.width, size.height) * 0.56f
            if (radius > 0f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            clockColor.copy(alpha = if (nightModeActive) 0.16f else 0.28f),
                            clockColor.copy(alpha = if (nightModeActive) 0.05f else 0.09f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = radius
                    ),
                    radius = radius,
                    center = center
                )
            }
        }
    } else {
        Modifier
    }

    @Composable
    fun RenderClockSlot(slotModifier: Modifier, scaleMultiplier: Float) {
        Box(
            modifier = slotModifier.then(glowModifier),
            contentAlignment = clockContentAlignment
        ) {
            ClockRenderer(
                style = prefs.clockStyle,
                dateTime = liveData.now,
                is24Hour = prefs.is24Hour,
                showSeconds = prefs.showSeconds,
                showAmPm = prefs.showAmPm,
                color = clockColor,
                orientation = prefs.clockOrientation,
                scale = (if (compact) (prefs.clockScale * scaleMultiplier) else prefs.clockScale) * prefs.standbyUnifiedScale,
                offsetX = if (compact) prefs.clockOffsetX * 0.55f else prefs.clockOffsetX,
                offsetY = if (compact) prefs.clockOffsetY * 0.55f else prefs.clockOffsetY,
                letterSpacingSp = prefs.clockLetterSpacing,
                compact = compact
            )
        }
    }

    @Composable
    fun RenderWidgetsSlot(slotModifier: Modifier, horizontalAlignment: Alignment.Horizontal, verticalArrangement: Arrangement.Vertical) {
        Column(
            modifier = slotModifier,
            verticalArrangement = verticalArrangement,
            horizontalAlignment = horizontalAlignment
        ) {
            val shown = activeWidgets.take(5)
            shown.forEach { widget ->
                WidgetRenderer(
                    widget = widget,
                    data = liveData,
                    nightMode = nightModeActive,
                    redMonochrome = prefs.nightModeRedMono,
                    dimFactor = dimFactor,
                    interactive = interactiveWidgets,
                    compact = compact,
                    globalScale = prefs.standbyUnifiedScale,
                    onToggleTimer = onToggleTimer,
                    onResetTimer = onResetTimer,
                    onToggleStopwatch = onToggleStopwatch,
                    onResetStopwatch = onResetStopwatch,
                    onMediaPrev = onMediaPrev,
                    onMediaPlayPause = onMediaPlayPause,
                    onMediaNext = onMediaNext
                )
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AmoledBlack)
            .padding(canvasPadding),
        contentAlignment = Alignment.Center
    ) {
        if (useSideBySide) {
            val clockWeight = if (activeWidgets.isEmpty()) 1f else prefs.standbyClockRatio.coerceIn(0.85f, 1.75f)
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationX = burnInX.toPx()
                        translationY = burnInY.toPx()
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (prefs.swapClockWidgets && activeWidgets.isNotEmpty()) {
                    RenderWidgetsSlot(
                        slotModifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.Start,
                        verticalArrangement = Arrangement.spacedBy(widgetGap)
                    )
                    Spacer(modifier = Modifier.width(if (compact) 12.dp else 28.dp))
                    if (prefs.showStandbyDivider) {
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .fillMaxHeight(0.62f)
                                .background(Color.White.copy(alpha = if (nightModeActive) 0.06f else 0.14f))
                        )
                        Spacer(modifier = Modifier.width(if (compact) 12.dp else 28.dp))
                    }
                    RenderClockSlot(
                        slotModifier = Modifier.weight(clockWeight).fillMaxHeight(),
                        scaleMultiplier = 0.92f
                    )
                } else {
                    RenderClockSlot(
                        slotModifier = Modifier.weight(clockWeight).fillMaxHeight(),
                        scaleMultiplier = 0.92f
                    )
                    if (activeWidgets.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(if (compact) 12.dp else 28.dp))
                        if (prefs.showStandbyDivider) {
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .fillMaxHeight(0.62f)
                                    .background(Color.White.copy(alpha = if (nightModeActive) 0.06f else 0.14f))
                            )
                            Spacer(modifier = Modifier.width(if (compact) 12.dp else 28.dp))
                        }
                        RenderWidgetsSlot(
                            slotModifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.Start,
                            verticalArrangement = Arrangement.spacedBy(widgetGap)
                        )
                    }
                }
            }
        } else {
            // Portrait or Stacked layout
            val clockWeight = if (activeWidgets.isEmpty()) 1f else (prefs.standbyClockRatio * 0.92f).coerceIn(0.75f, 1.6f)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationX = burnInX.toPx()
                        translationY = burnInY.toPx()
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (prefs.swapClockWidgets && activeWidgets.isNotEmpty()) {
                    RenderWidgetsSlot(
                        slotModifier = Modifier.fillMaxWidth().weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(widgetGap, Alignment.CenterVertically)
                    )
                    Spacer(modifier = Modifier.height(if (compact) 8.dp else 20.dp))
                    if (prefs.showStandbyDivider && prefs.standbyLayoutMode == StandbyLayoutMode.STACKED) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.45f)
                                .height(1.dp)
                                .background(Color.White.copy(alpha = if (nightModeActive) 0.06f else 0.14f))
                        )
                        Spacer(modifier = Modifier.height(if (compact) 8.dp else 16.dp))
                    }
                    RenderClockSlot(
                        slotModifier = Modifier.fillMaxWidth().weight(clockWeight),
                        scaleMultiplier = 0.9f
                    )
                } else {
                    RenderClockSlot(
                        slotModifier = Modifier.fillMaxWidth().weight(clockWeight),
                        scaleMultiplier = 0.9f
                    )
                    if (activeWidgets.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(if (compact) 8.dp else 20.dp))
                        if (prefs.showStandbyDivider && prefs.standbyLayoutMode == StandbyLayoutMode.STACKED) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.45f)
                                    .height(1.dp)
                                    .background(Color.White.copy(alpha = if (nightModeActive) 0.06f else 0.14f))
                            )
                            Spacer(modifier = Modifier.height(if (compact) 8.dp else 16.dp))
                        }
                        RenderWidgetsSlot(
                            slotModifier = Modifier.fillMaxWidth().weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(widgetGap, Alignment.CenterVertically)
                        )
                    }
                }
            }
        }
    }
}
