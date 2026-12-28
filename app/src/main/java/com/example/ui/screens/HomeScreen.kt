package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.ScreenLockPortrait
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.NoxColors
import com.example.model.NoxPreferences
import com.example.system.BatteryState
import com.example.ui.components.NoxCard
import com.example.ui.components.StandbyDisplayCanvas
import com.example.ui.components.SwipeableStandbyPreview
import com.example.ui.components.rememberNoxHaptics
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NType82FontFamily
import com.example.ui.theme.NothingRed
import com.example.ui.theme.PresetGreen
import com.example.ui.widgets.WidgetLiveData

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    prefs: NoxPreferences,
    battery: BatteryState,
    nightModeActive: Boolean,
    liveData: WidgetLiveData,
    onTogglePreviewLandscape: (Boolean) -> Unit,
    onCycleClock: (Int) -> Unit,
    showSwipeTutorial: Boolean = false,
    onTutorialCompleted: () -> Unit = {},
    onEnableStandby: () -> Unit,
    onOpenCustomize: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val haptics = rememberNoxHaptics()
    val previewAspect by animateFloatAsState(
        targetValue = if (prefs.previewLandscape) 1.72f else 0.72f,
        label = "preview_aspect"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(cs.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(horizontal = 18.dp)
                .padding(bottom = 112.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            // Clean minimal branding header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(NothingRed)
                )
                Text(
                    text = stringResource(R.string.brand_wordmark),
                    fontFamily = NType82FontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 24.sp,
                    letterSpacing = 1.4.sp,
                    color = cs.onBackground
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Orientation toggle + live battery badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .background(cs.surfaceContainer)
                        .padding(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OrientationChip(
                        label = "LANDSCAPE",
                        icon = Icons.Outlined.ScreenRotation,
                        selected = prefs.previewLandscape,
                        onClick = {
                            haptics.tap()
                            onTogglePreviewLandscape(true)
                        },
                        testTag = "preview_landscape_button"
                    )
                    OrientationChip(
                        label = "PORTRAIT",
                        icon = Icons.Outlined.ScreenLockPortrait,
                        selected = !prefs.previewLandscape,
                        onClick = {
                            haptics.tap()
                            onTogglePreviewLandscape(false)
                        },
                        testTag = "preview_portrait_button"
                    )
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = cs.surfaceContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (battery.isCharging) Icons.Outlined.BatteryChargingFull else Icons.Outlined.BatteryStd,
                            contentDescription = stringResource(R.string.cd_charging_status),
                            tint = if (battery.isCharging) PresetGreen else cs.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${battery.level}%",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = if (battery.isCharging) PresetGreen else cs.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Live Standby preview (always pure AMOLED black)
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                SwipeableStandbyPreview(
                    clockStyle = prefs.clockStyle,
                    onCycleClock = onCycleClock,
                    showGestureTutorial = showSwipeTutorial,
                    onTutorialCompleted = onTutorialCompleted,
                    modifier = Modifier
                        .fillMaxWidth(if (prefs.previewLandscape) 1f else 0.78f)
                        .aspectRatio(previewAspect)
                        .clip(RoundedCornerShape(26.dp))
                        .background(AmoledBlack)
                        .clickable {
                            haptics.confirm()
                            onEnableStandby()
                        }
                        .testTag("standby_live_preview")
                ) {
                    StandbyDisplayCanvas(
                        prefs = prefs,
                        liveData = liveData,
                        landscape = prefs.previewLandscape,
                        nightModeActive = nightModeActive,
                        compact = true,
                        interactiveWidgets = false
                    )
                    if (nightModeActive) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = AmoledBlack.copy(alpha = 0.8f),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Outlined.DarkMode, contentDescription = null, tint = NothingRed, modifier = Modifier.size(11.dp))
                                Text(
                                    text = "NIGHT",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 9.sp,
                                    color = NothingRed
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Primary Enable Standby CTA + Quick Customize button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = {
                        haptics.confirm()
                        onEnableStandby()
                    },
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = cs.primary,
                        contentColor = cs.onPrimary
                    ),
                    contentPadding = PaddingValues(vertical = 15.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("enable_standby_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_enable_standby),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        letterSpacing = 1.6.sp
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = cs.surfaceContainer,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .clickable {
                            haptics.click()
                            onOpenCustomize()
                        }
                        .testTag("quick_customize_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = stringResource(R.string.cd_customize_shortcut),
                            tint = cs.onSurface,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Minimal active setup card (no secondary clutter text)
            NoxCard(modifier = Modifier.clickable {
                haptics.click()
                onOpenCustomize()
            }) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = prefs.clockStyle.displayName,
                            style = MaterialTheme.typography.headlineMedium,
                            color = cs.onSurface
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(NoxColors.parseHex(prefs.clockColorHex))
                            )
                            Text(
                                text = if (prefs.is24Hour) "24H" else "12H",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }

                    if (prefs.widgets.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            prefs.widgets.sortedBy { it.order }.forEach { w ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = cs.surfaceContainerHigh
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(NoxColors.parseHex(w.colorHex))
                                        )
                                        Text(
                                            text = w.type.displayName.uppercase(),
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 10.sp,
                                            letterSpacing = 0.8.sp,
                                            color = cs.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Minimal status strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatusTile(
                    label = "CHARGE",
                    value = if (prefs.launchOnCharging) "ON" else "OFF",
                    active = prefs.launchOnCharging,
                    modifier = Modifier.weight(1f)
                )
                StatusTile(
                    label = "BURN-IN",
                    value = if (prefs.burnInProtectionEnabled) "${prefs.burnInIntervalSeconds}S" else "OFF",
                    active = prefs.burnInProtectionEnabled,
                    modifier = Modifier.weight(1f)
                )
                StatusTile(
                    label = "NIGHT",
                    value = if (nightModeActive) "ON" else if (prefs.nightModeScheduled) "AUTO" else "OFF",
                    active = nightModeActive,
                    accentColor = NothingRed,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun OrientationChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .testTag(testTag)
            .height(40.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(if (selected) cs.primary else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) cs.onPrimary else cs.onSurfaceVariant,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            letterSpacing = 0.8.sp,
            color = if (selected) cs.onPrimary else cs.onSurfaceVariant
        )
    }
}

@Composable
private fun StatusTile(
    label: String,
    value: String,
    active: Boolean,
    accentColor: Color = PresetGreen,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    NoxCard(modifier = modifier) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(if (active) accentColor else cs.onSurfaceVariant.copy(alpha = 0.35f))
                )
                Text(
                    text = value,
                    fontFamily = NType82FontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 16.sp,
                    color = cs.onSurface
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 9.sp,
                letterSpacing = 0.8.sp,
                color = cs.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
