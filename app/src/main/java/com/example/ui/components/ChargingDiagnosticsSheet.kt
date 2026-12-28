package com.example.ui.components

import android.app.NotificationManager
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.NoxApplication
import com.example.standby.StandbyActivity
import com.example.system.ChargingDiagnostics
import com.example.system.ChargingReceiver
import com.example.system.DiagnosticOutcome
import com.example.system.NoxAppLifecycle
import com.example.system.StandbyActivationScheduler
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NType82FontFamily
import com.example.ui.theme.NothingRed
import com.example.ui.theme.PresetGreen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun formatDiagTime(millis: Long): String {
    if (millis <= 0L) return "NEVER"
    return SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(millis))
}

private fun formatChannelImportance(importance: Int): String = when (importance) {
    NotificationManager.IMPORTANCE_HIGH -> "HIGH"
    NotificationManager.IMPORTANCE_DEFAULT -> "DEFAULT"
    NotificationManager.IMPORTANCE_LOW -> "LOW"
    NotificationManager.IMPORTANCE_MIN -> "MIN"
    NotificationManager.IMPORTANCE_NONE -> "MUTED"
    else -> "LEVEL $importance"
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ChargingDiagnosticsSheet(
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val haptics = rememberNoxHaptics()
    val lifecycleOwner = LocalLifecycleOwner.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val batteryMonitor = (context.applicationContext as? NoxApplication)?.container?.batteryMonitor
    val liveBattery by (batteryMonitor?.state?.collectAsStateWithLifecycle()
        ?: remember { androidx.compose.runtime.mutableStateOf(com.example.system.BatteryState()) })
    val liveEvents by ChargingDiagnostics.events.collectAsStateWithLifecycle()
    val pendingActivation by StandbyActivationScheduler.pending.collectAsStateWithLifecycle()

    var refreshTick by remember { mutableIntStateOf(0) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                batteryMonitor?.refreshNow()
                refreshTick += 1
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val snapshot = remember(refreshTick, liveBattery, liveEvents, pendingActivation) {
        ChargingDiagnostics.captureSnapshot(context, liveBattery)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.background,
        contentColor = cs.onBackground,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (snapshot.battery.isCharging) PresetGreen else NothingRed)
                    )
                    Text(
                        text = "CHARGING DIAGNOSTICS",
                        fontFamily = NType82FontFamily,
                        fontSize = 18.sp,
                        letterSpacing = 1.2.sp,
                        color = cs.onBackground
                    )
                }
                IconButton(
                    onClick = {
                        haptics.tap()
                        onDismiss()
                    },
                    modifier = Modifier.testTag("diagnostics_close")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close diagnostics", tint = cs.onSurface)
                }
            }

            // Quick test actions
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DiagActionChip(
                    label = "REFRESH",
                    tag = "diag_refresh_btn",
                    onClick = {
                        batteryMonitor?.refreshNow()
                        refreshTick += 1
                    }
                )
                DiagActionChip(
                    label = "TEST STANDBY",
                    tag = "diag_test_standby_btn",
                    onClick = {
                        StandbyActivationScheduler.cancel(context, "MANUAL_TEST_STANDBY")
                        NoxAppLifecycle.autoLaunchSuppressedForCurrentCharge = false
                        val res = runCatching {
                            context.startActivity(ChargingReceiver.buildStandbyIntent(context, fromNewTask = false))
                        }
                        if (res.isFailure) {
                            ChargingDiagnostics.record(
                                context,
                                "DIAGNOSTIC",
                                "Manual Standby test failed: ${res.exceptionOrNull()?.message}",
                                DiagnosticOutcome.ERROR
                            )
                        }
                        refreshTick += 1
                    }
                )
                DiagActionChip(
                    label = "TEST NOTIFICATION",
                    tag = "diag_test_notif_btn",
                    onClick = {
                        val (ok, reason) = ChargingReceiver.postStandbyNotificationFallback(
                            context,
                            isWireless = snapshot.battery.isWireless
                        )
                        if (ok) {
                            ChargingDiagnostics.record(
                                context,
                                "DIAGNOSTIC",
                                "Test fallback notification posted",
                                DiagnosticOutcome.FALLBACK
                            )
                            Toast.makeText(context, "Fallback notification sent", Toast.LENGTH_SHORT).show()
                        } else {
                            ChargingDiagnostics.record(
                                context,
                                "DIAGNOSTIC",
                                "Test notification blocked: $reason",
                                DiagnosticOutcome.ERROR
                            )
                            Toast.makeText(context, reason, Toast.LENGTH_LONG).show()
                        }
                        refreshTick += 1
                    }
                )
                DiagActionChip(
                    label = "PREVIEW DREAM",
                    tag = "diag_preview_dream_btn",
                    onClick = {
                        StandbyActivationScheduler.cancel(context, "MANUAL_PREVIEW_DREAM")
                        NoxAppLifecycle.autoLaunchSuppressedForCurrentCharge = false
                        val previewIntent = ChargingReceiver.buildStandbyIntent(context, fromNewTask = false).apply {
                            putExtra(StandbyActivity.EXTRA_DREAM_PREVIEW, true)
                        }
                        runCatching { context.startActivity(previewIntent) }
                    }
                )
                DiagActionChip(
                    label = "SCREENSAVER SETUP",
                    tag = "diag_dream_settings_btn",
                    onClick = {
                        runCatching { context.startActivity(Intent(Settings.ACTION_DREAM_SETTINGS)) }
                    }
                )
            }

            // Battery & Charging
            NoxSectionHeader(title = "Battery & Power", accentDot = true)
            NoxCard {
                DiagRow("Level", "${snapshot.battery.level}%", cs.onSurface)
                NoxHairlineDivider()
                DiagRow(
                    "Plugged / Charging",
                    if (snapshot.battery.isCharging) "YES (${snapshot.battery.chargeSource})" else "NO",
                    if (snapshot.battery.isCharging) PresetGreen else cs.onSurfaceVariant
                )
                NoxHairlineDivider()
                DiagRow("Battery Status", snapshot.battery.statusLabel, cs.onSurface)
                NoxHairlineDivider()
                DiagRow(
                    "BatteryManager.isCharging",
                    if (snapshot.battery.bmIsCharging) "TRUE" else "FALSE",
                    if (snapshot.battery.bmIsCharging) PresetGreen else cs.onSurfaceVariant
                )
                NoxHairlineDivider()
                DiagRow("Wireless", if (snapshot.battery.isWireless) "YES" else "NO", cs.onSurface)
                NoxHairlineDivider()
                DiagRow("Raw Plugged Bitmask", "${snapshot.battery.rawPlugged}", cs.onSurfaceVariant)
            }

            // Receivers & Lifecycle
            NoxSectionHeader(title = "Receivers & Lifecycle")
            NoxCard {
                DiagRow(
                    "Manifest ChargingReceiver",
                    if (snapshot.manifestReceiverEnabled) "ENABLED" else "DISABLED",
                    if (snapshot.manifestReceiverEnabled) PresetGreen else NothingRed
                )
                NoxHairlineDivider()
                DiagRow(
                    "Dynamic Power Receiver",
                    if (snapshot.dynamicReceiverRegistered) "REGISTERED" else "STOPPED",
                    if (snapshot.dynamicReceiverRegistered) PresetGreen else NothingRed
                )
                NoxHairlineDivider()
                DiagRow("Last BATTERY_CHANGED", formatDiagTime(snapshot.lastBatteryBroadcastAt), cs.onSurfaceVariant)
                NoxHairlineDivider()
                DiagRow("Last POWER_CONNECTED", formatDiagTime(snapshot.lastPowerConnectedAt), cs.onSurfaceVariant)
                NoxHairlineDivider()
                DiagRow("Last POWER_DISCONNECTED", formatDiagTime(snapshot.lastPowerDisconnectedAt), cs.onSurfaceVariant)
                NoxHairlineDivider()
                DiagRow(
                    "Screen Unlocked",
                    if (snapshot.screenInteractiveAndUnlocked) "YES" else "LOCKED / OFF",
                    if (snapshot.screenInteractiveAndUnlocked) PresetGreen else NothingRed
                )
                NoxHairlineDivider()
                DiagRow(
                    "Suppressed (Manual Exit)",
                    if (snapshot.suppressedForCharge) "YES (UNTIL UNPLUG)" else "NO",
                    if (snapshot.suppressedForCharge) NothingRed else PresetGreen
                )
                NoxHairlineDivider()
                DiagRow(
                    "Pending Activation",
                    if (pendingActivation.isPending) {
                        "IN ${pendingActivation.remainingSeconds}S (${pendingActivation.chargeSource})"
                    } else {
                        "NONE"
                    },
                    if (pendingActivation.isPending) PresetGreen else cs.onSurfaceVariant
                )
                NoxHairlineDivider()
                DiagRow(
                    "Monitor Service (specialUse)",
                    if (snapshot.monitorServiceRunning) "RUNNING" else "STOPPED",
                    if (snapshot.monitorServiceRunning) PresetGreen else cs.onSurfaceVariant
                )
                NoxHairlineDivider()
                DiagRow(
                    "Overlay BAL (Optional)",
                    if (snapshot.overlayPermissionGranted) "GRANTED" else "OFF",
                    if (snapshot.overlayPermissionGranted) PresetGreen else cs.onSurfaceVariant
                )
                NoxHairlineDivider()
                DiagRow(
                    "Battery Optimization",
                    if (snapshot.ignoringBatteryOptimizations) "UNRESTRICTED" else "OPTIMIZED",
                    if (snapshot.ignoringBatteryOptimizations) PresetGreen else cs.onSurfaceVariant
                )
                NoxHairlineDivider()
                Text(
                    text = "Recent Apps swipe stays alive with Monitor Service; OS process kill may restart (START_STICKY); Force Stop blocks all activation until reopened.",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    lineHeight = 14.sp,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }

            // DreamService (System-managed charging standby)
            NoxSectionHeader(title = "DreamService (Screensaver)")
            NoxCard {
                val ds = snapshot.dreamStatus
                DiagRow(
                    "Manifest Registered",
                    if (ds.manifestRegistered) "OK" else "MISSING",
                    if (ds.manifestRegistered) PresetGreen else NothingRed
                )
                NoxHairlineDivider()
                DiagRow(
                    "Selected as Screensaver",
                    if (ds.isNoxSelected) "YES" else "NO",
                    if (ds.isNoxSelected) PresetGreen else NothingRed
                )
                NoxHairlineDivider()
                DiagRow(
                    "System Screensaver Toggle",
                    when (ds.screensaverEnabled) {
                        true -> "ON"
                        false -> "OFF"
                        null -> "UNKNOWN"
                    },
                    if (ds.screensaverEnabled == true) PresetGreen else cs.onSurfaceVariant
                )
                NoxHairlineDivider()
                DiagRow(
                    "Start While Charging / Sleep",
                    when (ds.activateOnSleep) {
                        true -> "ON"
                        false -> "OFF"
                        null -> "UNKNOWN"
                    },
                    if (ds.activateOnSleep == true) PresetGreen else cs.onSurfaceVariant
                )
                NoxHairlineDivider()
                DiagRow(
                    "Start While Docked",
                    when (ds.activateOnDock) {
                        true -> "ON"
                        false -> "OFF"
                        null -> "UNKNOWN"
                    },
                    if (ds.activateOnDock == true) PresetGreen else cs.onSurfaceVariant
                )
            }

            // Notification Fallback
            NoxSectionHeader(title = "Notification Fallback")
            NoxCard {
                val ns = snapshot.notificationStatus
                DiagRow(
                    "POST_NOTIFICATIONS",
                    if (ns.permissionGranted) "GRANTED" else "DENIED",
                    if (ns.permissionGranted) PresetGreen else NothingRed
                )
                NoxHairlineDivider()
                DiagRow(
                    "App Notifications",
                    if (ns.appEnabled) "ENABLED" else "DISABLED",
                    if (ns.appEnabled) PresetGreen else NothingRed
                )
                NoxHairlineDivider()
                DiagRow(
                    "Standby Channel",
                    if (ns.channelEnabled) formatChannelImportance(ns.channelImportance) else "MUTED / MISSING",
                    if (ns.channelEnabled) PresetGreen else NothingRed
                )
            }

            // Recent Event Log
            NoxSectionHeader(
                title = "Event Log (${snapshot.events.size})",
                trailing = {
                    if (snapshot.events.isNotEmpty()) {
                        Surface(
                            shape = CircleShape,
                            color = cs.surfaceContainerHigh,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable {
                                    haptics.tap()
                                    ChargingDiagnostics.clearLog(context)
                                    refreshTick += 1
                                }
                                .testTag("diag_clear_log_btn")
                        ) {
                            Text(
                                text = "CLEAR",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 9.sp,
                                color = cs.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            )
            NoxCard {
                if (snapshot.events.isEmpty()) {
                    Text(
                        text = "No power or activation events recorded yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                } else {
                    snapshot.events.forEachIndexed { idx, event ->
                        if (idx > 0) NoxHairlineDivider()
                        val outcomeColor = when (event.outcome) {
                            DiagnosticOutcome.OK -> PresetGreen
                            DiagnosticOutcome.FALLBACK -> cs.onSurface
                            DiagnosticOutcome.SKIPPED -> cs.onSurfaceVariant
                            DiagnosticOutcome.ERROR -> NothingRed
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${event.formattedTime()} · ${event.source}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.sp,
                                    color = cs.onSurfaceVariant
                                )
                                Text(
                                    text = event.outcome.label,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    color = outcomeColor
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = event.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurface,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DiagRow(label: String, value: String, valueColor: Color) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = cs.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = valueColor
        )
    }
}

@Composable
private fun DiagActionChip(label: String, tag: String, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val haptics = rememberNoxHaptics()
    Surface(
        shape = CircleShape,
        color = cs.surfaceContainerHigh,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .height(38.dp)
            .clip(CircleShape)
            .clickable {
                haptics.click()
                onClick()
            }
            .testTag(tag)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 0.8.sp,
                color = cs.onSurface
            )
        }
    }
}
