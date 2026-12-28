package com.example.ui.screens

import android.Manifest
import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.BatterySaver
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Brightness6
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DashboardCustomize
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PowerOff
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.ScreenLockRotation
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.model.ActivationDelayOption
import com.example.model.AppThemeMode
import com.example.model.BrightnessMode
import com.example.model.NoxPreferences
import com.example.model.OrientationPreference
import com.example.system.ChargingReceiver
import com.example.system.PendingActivationState
import com.example.system.StandbyTileService
import com.example.ui.components.ChargingDiagnosticsSheet
import com.example.ui.components.NoxActionRow
import com.example.ui.components.NoxCard
import com.example.ui.components.NoxHairlineDivider
import com.example.ui.components.NoxSectionHeader
import com.example.ui.components.NoxSliderRow
import com.example.ui.components.NoxSwitchRow
import com.example.ui.components.PermissionSetupSheet
import com.example.ui.components.readNoxPermissionSnapshot
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NType82FontFamily
import com.example.ui.theme.NothingRed
import com.example.ui.theme.PresetGreen

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    prefs: NoxPreferences,
    pendingActivation: PendingActivationState,
    ambientSensorSupported: Boolean,
    ambientLux: Float?,
    onSetAppThemeMode: (AppThemeMode) -> Unit,
    onSetStandbyEnabled: (Boolean) -> Unit,
    onSetLaunchOnCharging: (Boolean) -> Unit,
    onSetActivationDelaySeconds: (Int) -> Unit,
    onSetExitOnDisconnect: (Boolean) -> Unit,
    onSetBackgroundMonitorEnabled: (Boolean) -> Unit,
    onSetAdvancedBackgroundLaunch: (Boolean) -> Unit,
    onSetKeepScreenAwake: (Boolean) -> Unit,
    onSetScreenTimeoutMinutes: (Int) -> Unit,
    onSetOrientationPreference: (OrientationPreference) -> Unit,
    onSetHapticFeedback: (Boolean) -> Unit,
    onSetTouchLockDefault: (Boolean) -> Unit,
    onSetBrightnessMode: (BrightnessMode) -> Unit,
    onSetManualBrightness: (Float) -> Unit,
    onSetInactivityDim: (Boolean) -> Unit,
    onSetNightModeEnabled: (Boolean) -> Unit,
    onSetNightModeRedMono: (Boolean) -> Unit,
    onSetNightModeBrightness: (Float) -> Unit,
    onSetNightModeScheduled: (Boolean) -> Unit,
    onSetNightModeSchedule: (Int, Int, Int, Int) -> Unit,
    onSetNightModeAmbientAuto: (Boolean) -> Unit,
    onSetBurnInProtection: (Boolean) -> Unit,
    onSetBurnInIntervalSeconds: (Int) -> Unit,
    onPermissionsChanged: () -> Unit,
    onOpenCustomize: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showLicensesDialog by remember { mutableStateOf(false) }
    var showPermissionSheet by remember { mutableStateOf(false) }
    var showDiagnosticsSheet by remember { mutableStateOf(false) }
    var showOverlayDialog by remember { mutableStateOf(false) }
    var permRefreshKey by remember { mutableIntStateOf(0) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permRefreshKey += 1
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        permRefreshKey += 1
        onPermissionsChanged()
    }

    val permSnapshot = remember(permRefreshKey) { readNoxPermissionSnapshot(context) }
    val overlayGranted = remember(permRefreshKey) { ChargingReceiver.hasOverlayPermission(context) }
    val batteryUnrestricted = remember(permRefreshKey) { ChargingReceiver.isIgnoringBatteryOptimizations(context) }

    if (showOverlayDialog) {
        AlertDialog(
            onDismissRequest = { showOverlayDialog = false },
            containerColor = cs.surfaceContainer,
            titleContentColor = cs.onSurface,
            textContentColor = cs.onSurfaceVariant,
            title = { Text("ADVANCED BACKGROUND LAUNCH", fontFamily = JetBrainsMonoFontFamily, fontSize = 13.sp) },
            text = {
                Text(
                    "Android blocks background activity launches on locked screens and after closing the app. " +
                        "Optionally allowing \"Display over other apps\" lets Nox Stanby open Standby directly when charging starts. " +
                        "No overlays are drawn, and your secure lock screen is never bypassed. If declined, tap-to-launch notifications are used."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showOverlayDialog = false
                        onSetAdvancedBackgroundLaunch(true)
                        val pkgIntent = Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:${context.packageName}")
                        )
                        runCatching { context.startActivity(pkgIntent) }.onFailure {
                            runCatching { context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)) }
                        }
                    }
                ) {
                    Text("OPEN SETTINGS", fontFamily = JetBrainsMonoFontFamily, color = cs.onSurface)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showOverlayDialog = false
                        onSetAdvancedBackgroundLaunch(false)
                    }
                ) {
                    Text("CANCEL", fontFamily = JetBrainsMonoFontFamily, color = cs.onSurfaceVariant)
                }
            }
        )
    }

    if (showPermissionSheet) {
        PermissionSetupSheet(
            onPermissionsChanged = {
                permRefreshKey += 1
                onPermissionsChanged()
            },
            onDismiss = { showPermissionSheet = false }
        )
    }

    if (showDiagnosticsSheet) {
        ChargingDiagnosticsSheet(onDismiss = { showDiagnosticsSheet = false })
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            containerColor = cs.surfaceContainer,
            titleContentColor = cs.onSurface,
            textContentColor = cs.onSurfaceVariant,
            title = { Text("PRIVACY POLICY", fontFamily = JetBrainsMonoFontFamily, fontSize = 14.sp) },
            text = {
                Text(
                    "All preferences stay locally on your device. No accounts, analytics, or ads. " +
                        "Optional network access fetches Open-Meteo weather for your selected city."
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) {
                    Text("CLOSE", fontFamily = JetBrainsMonoFontFamily, color = cs.onSurface)
                }
            }
        )
    }

    if (showLicensesDialog) {
        AlertDialog(
            onDismissRequest = { showLicensesDialog = false },
            containerColor = cs.surfaceContainer,
            titleContentColor = cs.onSurface,
            textContentColor = cs.onSurfaceVariant,
            title = { Text("OPEN-SOURCE LICENSES", fontFamily = JetBrainsMonoFontFamily, fontSize = 14.sp) },
            text = {
                Text(
                    "• Jetpack Compose, Material 3, DataStore, Room — Apache 2.0\n" +
                        "• Kotlin Coroutines — Apache 2.0\n" +
                        "• Retrofit, OkHttp, Moshi — Apache 2.0\n" +
                        "• Doto, Space Grotesk, JetBrains Mono, Inter — SIL OFL\n" +
                        "• Weather data by Open-Meteo (CC BY 4.0)"
                )
            },
            confirmButton = {
                TextButton(onClick = { showLicensesDialog = false }) {
                    Text("CLOSE", fontFamily = JetBrainsMonoFontFamily, color = cs.onSurface)
                }
            }
        )
    }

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
            Text(
                text = "SETTINGS",
                fontFamily = NType82FontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 24.sp,
                letterSpacing = 1.4.sp,
                color = cs.onBackground
            )

            // APPEARANCE (with Light / Dark / System theme mode)
            NoxSectionHeader(title = "Appearance", accentDot = true)
            NoxCard {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Outlined.Contrast, contentDescription = null, tint = cs.onSurface, modifier = Modifier.size(18.dp))
                        Text("Theme", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppThemeMode.entries.forEach { mode ->
                            SelectablePill(
                                label = mode.label.uppercase(),
                                selected = prefs.appThemeMode == mode,
                                onClick = { onSetAppThemeMode(mode) }
                            )
                        }
                    }
                }
                NoxHairlineDivider()
                NoxActionRow(
                    title = "Clock Style",
                    trailingText = prefs.clockStyle.displayName,
                    onClick = onOpenCustomize
                )
                NoxHairlineDivider()
                NoxSwitchRow(
                    title = "Haptic Feedback",
                    checked = prefs.hapticFeedback,
                    onCheckedChange = onSetHapticFeedback,
                    icon = Icons.Outlined.Vibration
                )
            }

            // GENERAL
            NoxSectionHeader(title = "General")
            NoxCard {
                NoxSwitchRow(
                    title = "Standby Mode",
                    checked = prefs.standbyEnabled,
                    onCheckedChange = onSetStandbyEnabled
                )
                NoxHairlineDivider()
                NoxSwitchRow(
                    title = "Launch on Charging",
                    checked = prefs.launchOnCharging,
                    onCheckedChange = { enabled ->
                        onSetLaunchOnCharging(enabled)
                        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            val granted = ChargingReceiver.hasNotificationPermission(context)
                            if (!granted) {
                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }
                    },
                    icon = Icons.Outlined.BatteryChargingFull
                )
                NoxHairlineDivider()
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Outlined.Timer,
                                contentDescription = null,
                                tint = cs.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                "Activation Delay",
                                style = MaterialTheme.typography.titleMedium,
                                color = cs.onSurface
                            )
                        }
                        Text(
                            text = if (pendingActivation.isPending) {
                                "${pendingActivation.remainingSeconds}S LEFT"
                            } else {
                                ActivationDelayOption.fromSeconds(prefs.activationDelaySeconds).label.uppercase()
                            },
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            color = if (pendingActivation.isPending) PresetGreen else cs.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ActivationDelayOption.entries.forEach { option ->
                            SelectablePill(
                                label = option.label.uppercase(),
                                selected = prefs.activationDelaySeconds == option.seconds,
                                onClick = { onSetActivationDelaySeconds(option.seconds) }
                            )
                        }
                    }
                }
                NoxHairlineDivider()
                NoxSwitchRow(
                    title = "Exit on Disconnect",
                    checked = prefs.exitOnDisconnect,
                    onCheckedChange = onSetExitOnDisconnect,
                    icon = Icons.Outlined.PowerOff
                )
                NoxHairlineDivider()
                NoxSwitchRow(
                    title = "Keep Screen Awake",
                    checked = prefs.keepScreenAwake,
                    onCheckedChange = onSetKeepScreenAwake
                )
                NoxHairlineDivider()
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Outlined.ScreenLockRotation, contentDescription = null, tint = cs.onSurface, modifier = Modifier.size(18.dp))
                        Text("Orientation", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OrientationPreference.entries.forEach { mode ->
                            SelectablePill(
                                label = mode.label.uppercase(),
                                selected = prefs.orientationPreference == mode,
                                onClick = { onSetOrientationPreference(mode) }
                            )
                        }
                    }
                }
                NoxHairlineDivider()
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text("Timeout", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0 to "NEVER", 5 to "5M", 15 to "15M", 30 to "30M").forEach { (min, label) ->
                            SelectablePill(
                                label = label,
                                selected = prefs.screenTimeoutMinutes == min,
                                onClick = { onSetScreenTimeoutMinutes(min) }
                            )
                        }
                    }
                }
            }

            // BACKGROUND ACTIVATION (OPTIONAL)
            NoxSectionHeader(title = "Background Activation")
            NoxCard {
                NoxSwitchRow(
                    title = "Background Monitor",
                    checked = prefs.backgroundMonitorEnabled,
                    onCheckedChange = { enabled ->
                        onSetBackgroundMonitorEnabled(enabled)
                        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            if (!ChargingReceiver.hasNotificationPermission(context)) {
                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }
                        permRefreshKey += 1
                    },
                    icon = Icons.Outlined.NotificationsActive,
                    modifier = Modifier.testTag("settings_background_monitor_switch")
                )
                NoxHairlineDivider()
                NoxSwitchRow(
                    title = "Advanced Background Launch",
                    checked = prefs.advancedBackgroundLaunch,
                    onCheckedChange = { enabled ->
                        if (enabled) {
                            if (ChargingReceiver.hasOverlayPermission(context)) {
                                onSetAdvancedBackgroundLaunch(true)
                            } else {
                                showOverlayDialog = true
                            }
                        } else {
                            onSetAdvancedBackgroundLaunch(false)
                        }
                        permRefreshKey += 1
                    },
                    icon = Icons.Outlined.Layers,
                    modifier = Modifier.testTag("settings_advanced_bal_switch")
                )
                if (prefs.advancedBackgroundLaunch && !overlayGranted) {
                    NoxHairlineDivider()
                    NoxActionRow(
                        title = "Display Over Other Apps",
                        trailingText = "GRANT",
                        trailingColor = NothingRed,
                        onClick = { showOverlayDialog = true }
                    )
                }
                NoxHairlineDivider()
                NoxActionRow(
                    title = "Battery Optimization",
                    trailingText = if (batteryUnrestricted) "UNRESTRICTED" else "OPTIMIZED",
                    trailingColor = if (batteryUnrestricted) PresetGreen else cs.onSurfaceVariant,
                    icon = Icons.Outlined.BatterySaver,
                    modifier = Modifier.testTag("settings_battery_optimization_row"),
                    onClick = {
                        val settingsIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                        runCatching { context.startActivity(settingsIntent) }.onFailure {
                            val appDetails = Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.parse("package:${context.packageName}")
                            )
                            runCatching { context.startActivity(appDetails) }
                        }
                    }
                )
            }

            // DISPLAY & BRIGHTNESS
            NoxSectionHeader(title = "Display")
            NoxCard {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Outlined.Brightness6, contentDescription = null, tint = cs.onSurface, modifier = Modifier.size(18.dp))
                        Text("Brightness", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BrightnessMode.entries.forEach { mode ->
                            SelectablePill(
                                label = when (mode) {
                                    BrightnessMode.SYSTEM -> "SYSTEM"
                                    BrightnessMode.MANUAL -> "MANUAL"
                                    BrightnessMode.AMBIENT -> "SENSOR"
                                },
                                selected = prefs.brightnessMode == mode,
                                onClick = { onSetBrightnessMode(mode) }
                            )
                        }
                    }
                    if (prefs.brightnessMode == BrightnessMode.AMBIENT && ambientSensorSupported) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${ambientLux?.toInt() ?: "--"} lux",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
                if (prefs.brightnessMode == BrightnessMode.MANUAL) {
                    NoxHairlineDivider()
                    NoxSliderRow(
                        title = "Level",
                        valueLabel = "${(prefs.manualBrightness * 100).toInt()}%",
                        value = prefs.manualBrightness,
                        valueRange = 0.05f..1.0f,
                        onValueChange = onSetManualBrightness
                    )
                }
                NoxHairlineDivider()
                NoxSwitchRow(
                    title = "Inactivity Dim",
                    checked = prefs.inactivityDimEnabled,
                    onCheckedChange = onSetInactivityDim
                )
                NoxHairlineDivider()
                NoxSwitchRow(
                    title = "Touch Lock",
                    checked = prefs.touchLockDefault,
                    onCheckedChange = onSetTouchLockDefault,
                    icon = Icons.Outlined.Lock
                )
            }

            // NIGHT MODE
            NoxSectionHeader(title = "Night Mode")
            NoxCard {
                NoxSwitchRow(
                    title = "Night Mode",
                    checked = prefs.nightModeEnabled,
                    onCheckedChange = onSetNightModeEnabled,
                    icon = Icons.Outlined.DarkMode
                )
                NoxHairlineDivider()
                NoxSwitchRow(
                    title = "Red Monochrome",
                    checked = prefs.nightModeRedMono,
                    onCheckedChange = onSetNightModeRedMono,
                    icon = Icons.Outlined.WbTwilight
                )
                NoxHairlineDivider()
                NoxSliderRow(
                    title = "Night Brightness",
                    valueLabel = "${(prefs.nightModeBrightness * 100).toInt()}%",
                    value = prefs.nightModeBrightness,
                    valueRange = 0.03f..0.60f,
                    onValueChange = onSetNightModeBrightness
                )
                NoxHairlineDivider()
                NoxSwitchRow(
                    title = "Schedule",
                    checked = prefs.nightModeScheduled,
                    onCheckedChange = onSetNightModeScheduled
                )
                if (prefs.nightModeScheduled) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SelectablePill(
                            label = "22:00–07:00",
                            selected = prefs.nightModeStartHour == 22 && prefs.nightModeEndHour == 7,
                            onClick = { onSetNightModeSchedule(22, 0, 7, 0) }
                        )
                        SelectablePill(
                            label = "23:00–06:30",
                            selected = prefs.nightModeStartHour == 23 && prefs.nightModeEndHour == 6,
                            onClick = { onSetNightModeSchedule(23, 0, 6, 30) }
                        )
                        SelectablePill(
                            label = "21:30–07:30",
                            selected = prefs.nightModeStartHour == 21 && prefs.nightModeEndHour == 7,
                            onClick = { onSetNightModeSchedule(21, 30, 7, 30) }
                        )
                    }
                }
                NoxHairlineDivider()
                NoxSwitchRow(
                    title = "Auto Dark Sensor",
                    checked = prefs.nightModeAmbientAuto,
                    onCheckedChange = onSetNightModeAmbientAuto
                )
            }

            // BURN-IN
            NoxSectionHeader(title = "Burn-In")
            NoxCard {
                NoxSwitchRow(
                    title = "Pixel Shifting",
                    checked = prefs.burnInProtectionEnabled,
                    onCheckedChange = onSetBurnInProtection,
                    icon = Icons.Outlined.Security
                )
                if (prefs.burnInProtectionEnabled) {
                    NoxHairlineDivider()
                    NoxSliderRow(
                        title = "Interval",
                        valueLabel = "${prefs.burnInIntervalSeconds}s",
                        value = prefs.burnInIntervalSeconds.toFloat(),
                        valueRange = 15f..180f,
                        onValueChange = { onSetBurnInIntervalSeconds(it.toInt()) }
                    )
                }
            }

            // PERMISSIONS & SYSTEM
            NoxSectionHeader(title = "Permissions")
            NoxCard {
                val grantedCount = listOf(
                    permSnapshot.notificationsGranted,
                    permSnapshot.dreamActive,
                    permSnapshot.locationGranted,
                    permSnapshot.calendarGranted,
                    permSnapshot.mediaAccessGranted
                ).count { it }
                NoxActionRow(
                    title = "Permission Setup",
                    trailingText = "$grantedCount/5 ACTIVE",
                    trailingColor = if (permSnapshot.notificationsGranted || permSnapshot.dreamActive) PresetGreen else cs.onSurfaceVariant,
                    icon = Icons.Outlined.Shield,
                    modifier = Modifier.testTag("settings_permission_setup_row"),
                    onClick = { showPermissionSheet = true }
                )
                NoxHairlineDivider()
                NoxActionRow(
                    title = "Quick Tile",
                    trailingText = stringResource(R.string.action_add),
                    icon = Icons.Outlined.DashboardCustomize,
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            val sbm = context.getSystemService(StatusBarManager::class.java)
                            sbm?.requestAddTileService(
                                ComponentName(context, StandbyTileService::class.java),
                                context.getString(R.string.tile_standby_label),
                                Icon.createWithResource(context, R.drawable.ic_qs_nox_logo),
                                context.mainExecutor
                            ) { result ->
                                val msg = when (result) {
                                    StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED -> "Quick tile added"
                                    StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED -> "Quick tile already added"
                                    else -> null
                                }
                                if (msg != null) Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                        } else {
                            Toast.makeText(
                                context,
                                "Open Quick Settings → Edit to add Nox Stanby tile",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                )
                NoxHairlineDivider()
                NoxActionRow(
                    title = "Screensaver",
                    trailingText = if (permSnapshot.dreamActive) {
                        stringResource(R.string.status_active)
                    } else {
                        stringResource(R.string.action_open_settings)
                    },
                    trailingColor = if (permSnapshot.dreamActive) PresetGreen else cs.onSurfaceVariant,
                    icon = Icons.Outlined.Bedtime,
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Settings.ACTION_DREAM_SETTINGS))
                        }
                    }
                )
                NoxHairlineDivider()
                NoxActionRow(
                    title = "Charging Diagnostics",
                    trailingText = "OPEN",
                    icon = Icons.Outlined.BugReport,
                    modifier = Modifier.testTag("settings_charging_diagnostics_row"),
                    onClick = { showDiagnosticsSheet = true }
                )
            }

            // ABOUT
            NoxSectionHeader(title = "About")
            NoxCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = AmoledBlack
                    ) {
                        Image(
                            painter = painterResource(R.drawable.nox_icon_fg),
                            contentDescription = stringResource(R.string.cd_app_logo),
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.brand_wordmark),
                            fontFamily = NType82FontFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = 18.sp,
                            letterSpacing = 1.2.sp,
                            color = cs.onSurface
                        )
                        Text(
                            text = "v1.0.0",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
                NoxHairlineDivider()
                NoxActionRow(
                    title = "Privacy Policy",
                    icon = Icons.Outlined.PrivacyTip,
                    onClick = { showPrivacyDialog = true }
                )
                NoxHairlineDivider()
                NoxActionRow(
                    title = "Licenses",
                    icon = Icons.Outlined.Info,
                    onClick = { showLicensesDialog = true }
                )
                NoxHairlineDivider()
                NoxActionRow(
                    title = "Share",
                    icon = Icons.Outlined.Share,
                    onClick = {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "Nox Stanby")
                            putExtra(Intent.EXTRA_TEXT, "Nox Stanby — Minimal AMOLED dot-matrix Standby display for Android.")
                        }
                        runCatching {
                            context.startActivity(Intent.createChooser(sendIntent, "Share Nox Stanby"))
                        }
                    }
                )
            }
        }
    }
}
