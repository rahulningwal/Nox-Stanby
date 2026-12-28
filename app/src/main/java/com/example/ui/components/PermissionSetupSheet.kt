package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.system.ChargingDiagnostics
import com.example.system.ChargingReceiver
import com.example.system.MediaSessionBridge
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NType82FontFamily
import com.example.ui.theme.NothingRed
import com.example.ui.theme.PresetGreen

data class NoxPermissionSnapshot(
    val notificationsGranted: Boolean,
    val dreamActive: Boolean,
    val locationGranted: Boolean,
    val calendarGranted: Boolean,
    val mediaAccessGranted: Boolean
)

fun readNoxPermissionSnapshot(context: android.content.Context): NoxPermissionSnapshot {
    val notif = ChargingReceiver.hasNotificationPermission(context)
    val loc = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_COARSE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    val cal = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.READ_CALENDAR
    ) == PackageManager.PERMISSION_GRANTED
    val media = MediaSessionBridge.isNotificationListenerEnabled(context)
    val dreamStatus = ChargingDiagnostics.inspectDreamStatus(context)
    val dream = dreamStatus.isNoxSelected && dreamStatus.screensaverEnabled != false
    return NoxPermissionSnapshot(
        notificationsGranted = notif,
        dreamActive = dream,
        locationGranted = loc,
        calendarGranted = cal,
        mediaAccessGranted = media
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermissionSetupSheet(
    onPermissionsChanged: () -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val haptics = rememberNoxHaptics()
    val lifecycleOwner = LocalLifecycleOwner.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var refreshKey by remember { mutableIntStateOf(0) }
    val snapshot = remember(refreshKey) { readNoxPermissionSnapshot(context) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshKey += 1
                onPermissionsChanged()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        refreshKey += 1
        onPermissionsChanged()
    }
    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        refreshKey += 1
        onPermissionsChanged()
    }
    val calendarLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        refreshKey += 1
        onPermissionsChanged()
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
                            .background(NothingRed)
                    )
                    Text(
                        text = stringResource(R.string.permission_setup_title),
                        fontFamily = NType82FontFamily,
                        fontSize = 19.sp,
                        letterSpacing = 1.4.sp,
                        color = cs.onBackground
                    )
                }
                IconButton(
                    onClick = {
                        haptics.tap()
                        onDismiss()
                    },
                    modifier = Modifier.testTag("permission_setup_close")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_cancel),
                        tint = cs.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Privacy summary card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = cs.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = PresetGreen,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.permission_setup_note),
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
                        lineHeight = 18.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            NoxCard {
                NoxActionRow(
                    title = "Notifications",
                    subtitle = "Charging alert fallback when locked or closed",
                    trailingText = if (snapshot.notificationsGranted) {
                        stringResource(R.string.status_granted)
                    } else {
                        stringResource(R.string.action_grant)
                    },
                    trailingColor = if (snapshot.notificationsGranted) PresetGreen else NothingRed,
                    icon = Icons.Outlined.Notifications,
                    modifier = Modifier.testTag("perm_row_notifications"),
                    onClick = {
                        if (!snapshot.notificationsGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                            }
                            runCatching { context.startActivity(intent) }
                        }
                    }
                )
                NoxHairlineDivider()
                NoxActionRow(
                    title = "Screensaver",
                    subtitle = "Auto-launch Standby natively on charge/dock",
                    trailingText = if (snapshot.dreamActive) {
                        stringResource(R.string.status_active)
                    } else {
                        stringResource(R.string.action_open_settings)
                    },
                    trailingColor = if (snapshot.dreamActive) PresetGreen else cs.onSurfaceVariant,
                    icon = Icons.Outlined.Bedtime,
                    modifier = Modifier.testTag("perm_row_screensaver"),
                    onClick = {
                        runCatching { context.startActivity(Intent(Settings.ACTION_DREAM_SETTINGS)) }
                    }
                )
                NoxHairlineDivider()
                NoxActionRow(
                    title = "Location (Coarse)",
                    subtitle = "Optional local weather by area",
                    trailingText = if (snapshot.locationGranted) {
                        stringResource(R.string.status_granted)
                    } else {
                        stringResource(R.string.status_optional)
                    },
                    trailingColor = if (snapshot.locationGranted) PresetGreen else cs.onSurfaceVariant,
                    icon = Icons.Outlined.LocationOn,
                    modifier = Modifier.testTag("perm_row_location"),
                    onClick = {
                        if (!snapshot.locationGranted) {
                            locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                        } else {
                            val intent = Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                android.net.Uri.parse("package:${context.packageName}")
                            )
                            runCatching { context.startActivity(intent) }
                        }
                    }
                )
                NoxHairlineDivider()
                NoxActionRow(
                    title = "Calendar",
                    subtitle = "Optional upcoming events widget",
                    trailingText = if (snapshot.calendarGranted) {
                        stringResource(R.string.status_granted)
                    } else {
                        stringResource(R.string.status_optional)
                    },
                    trailingColor = if (snapshot.calendarGranted) PresetGreen else cs.onSurfaceVariant,
                    icon = Icons.Outlined.CalendarMonth,
                    modifier = Modifier.testTag("perm_row_calendar"),
                    onClick = {
                        if (!snapshot.calendarGranted) {
                            calendarLauncher.launch(Manifest.permission.READ_CALENDAR)
                        } else {
                            val intent = Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                android.net.Uri.parse("package:${context.packageName}")
                            )
                            runCatching { context.startActivity(intent) }
                        }
                    }
                )
                NoxHairlineDivider()
                NoxActionRow(
                    title = "Media Access",
                    subtitle = "Optional now-playing info and controls",
                    trailingText = if (snapshot.mediaAccessGranted) {
                        stringResource(R.string.status_granted)
                    } else {
                        stringResource(R.string.action_open_settings)
                    },
                    trailingColor = if (snapshot.mediaAccessGranted) PresetGreen else cs.onSurfaceVariant,
                    icon = Icons.Outlined.MusicNote,
                    modifier = Modifier.testTag("perm_row_media"),
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Tap any granted item to review or revoke it in Android Settings.",
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 10.sp,
                color = cs.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
        }
    }
}
