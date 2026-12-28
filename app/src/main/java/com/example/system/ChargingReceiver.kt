package com.example.system

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.NoxApplication
import com.example.R
import com.example.data.PreferencesRepository
import com.example.model.NoxPreferences
import com.example.standby.StandbyActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ChargingReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val appCtx = context.applicationContext ?: context
        val pendingResult: PendingResult? = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = (appCtx as? NoxApplication)?.container?.preferencesRepository
                    ?: PreferencesRepository(appCtx)
                val prefs = repo.preferencesFlow.first()

                when (action) {
                    Intent.ACTION_POWER_CONNECTED -> {
                        val source = readChargeSource(appCtx)
                        StandbyActivationScheduler.scheduleOrExecute(
                            context = appCtx,
                            prefs = prefs,
                            source = source,
                            isWireless = source == "WIRELESS",
                            origin = "MANIFEST_RX"
                        )
                    }

                    Intent.ACTION_POWER_DISCONNECTED -> {
                        StandbyActivationScheduler.cancel(appCtx, "POWER_DISCONNECTED")
                        handlePowerDisconnectedEvent(
                            context = appCtx,
                            prefs = prefs,
                            origin = "MANIFEST_RX"
                        )
                    }

                    StandbyActivationScheduler.ACTION_DELAYED_ACTIVATION_FIRE -> {
                        val generation = intent.getLongExtra(StandbyActivationScheduler.EXTRA_GENERATION, -1L)
                        StandbyActivationScheduler.onAlarmFired(appCtx, generation)
                    }
                }
            } catch (err: Exception) {
                ChargingDiagnostics.record(
                    appCtx,
                    "MANIFEST_RX",
                    "Receiver error on $action: ${err.javaClass.simpleName}: ${err.message}",
                    DiagnosticOutcome.ERROR
                )
            } finally {
                pendingResult?.finish()
            }
        }
    }

    private fun readChargeSource(context: Context): String {
        val sticky = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        val plugged = sticky?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        return when {
            (plugged and BatteryManager.BATTERY_PLUGGED_WIRELESS) != 0 -> "WIRELESS"
            (plugged and BatteryManager.BATTERY_PLUGGED_AC) != 0 -> "AC"
            (plugged and BatteryManager.BATTERY_PLUGGED_USB) != 0 -> "USB"
            (plugged and BatteryManager.BATTERY_PLUGGED_DOCK) != 0 -> "DOCK"
            else -> "CHARGER"
        }
    }

    companion object {
        const val CHANNEL_ID = "nox_standby_channel"
        const val NOTIFICATION_ID = 4201
        const val ACTION_EXIT_STANDBY = "com.noxstanby.app.ACTION_EXIT_STANDBY"

        fun buildStandbyIntent(context: Context, fromNewTask: Boolean): Intent {
            return Intent(context, StandbyActivity::class.java).apply {
                flags = if (fromNewTask) {
                    Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                } else {
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                }
            }
        }

        fun hasOverlayPermission(context: Context): Boolean {
            return runCatching { Settings.canDrawOverlays(context) }.getOrDefault(false)
        }

        fun isIgnoringBatteryOptimizations(context: Context): Boolean {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return false
            return runCatching { pm.isIgnoringBatteryOptimizations(context.packageName) }.getOrDefault(false)
        }

        /**
         * True only when the user explicitly enabled Advanced Background Launch AND granted
         * the optional SYSTEM_ALERT_WINDOW permission in system settings.
         */
        fun canLaunchFromBackground(context: Context, prefs: NoxPreferences): Boolean {
            return prefs.advancedBackgroundLaunch && hasOverlayPermission(context)
        }

        /**
         * Shared charging-connected handler used by both ChargingReceiver and ChargingMonitorService
         * to prevent duplicate launch logic and maintain consistent diagnostics.
         */
        fun handlePowerConnectedEvent(
            context: Context,
            prefs: NoxPreferences,
            source: String,
            isWireless: Boolean,
            origin: String = "MANIFEST_RX"
        ) {
            NoxAppLifecycle.autoLaunchSuppressedForCurrentCharge = false
            ChargingDiagnostics.markPowerConnected(context)

            if (!prefs.standbyEnabled) {
                ChargingDiagnostics.record(
                    context,
                    origin,
                    "POWER_CONNECTED ($source) skipped: Standby Mode disabled",
                    DiagnosticOutcome.SKIPPED
                )
                return
            }
            if (!prefs.launchOnCharging) {
                ChargingDiagnostics.record(
                    context,
                    origin,
                    "POWER_CONNECTED ($source) skipped: Launch on Charging disabled",
                    DiagnosticOutcome.SKIPPED
                )
                return
            }
            if (NoxAppLifecycle.standbyActive || NoxAppLifecycle.dreamActive) {
                ChargingDiagnostics.record(
                    context,
                    origin,
                    "POWER_CONNECTED ($source): Standby/Dream already active",
                    DiagnosticOutcome.SKIPPED
                )
                return
            }

            val unlockedAndInteractive = NoxAppLifecycle.isScreenInteractiveAndUnlocked(context)
            val foregroundDirect = NoxAppLifecycle.isForeground && unlockedAndInteractive
            val overlayBalDirect = !foregroundDirect && canLaunchFromBackground(context, prefs)
            val launchIntent = buildStandbyIntent(context, fromNewTask = true)

            if (foregroundDirect || overlayBalDirect) {
                val modeLabel = when {
                    foregroundDirect -> "foreground"
                    unlockedAndInteractive -> "overlay BAL"
                    else -> "overlay BAL / lock screen"
                }
                if (!NoxAppLifecycle.tryAcquireStandbyLaunchSlot()) {
                    ChargingDiagnostics.record(
                        context,
                        origin,
                        "POWER_CONNECTED ($source): Launch debounced ($modeLabel)",
                        DiagnosticOutcome.SKIPPED
                    )
                    return
                }
                val result = runCatching { context.startActivity(launchIntent) }
                if (result.isSuccess) {
                    ChargingDiagnostics.record(
                        context,
                        origin,
                        "POWER_CONNECTED ($source): Launched StandbyActivity directly ($modeLabel)",
                        DiagnosticOutcome.OK
                    )
                    return
                } else {
                    NoxAppLifecycle.clearLaunchInFlight()
                    ChargingDiagnostics.record(
                        context,
                        origin,
                        "Direct launch blocked ($modeLabel): ${result.exceptionOrNull()?.javaClass?.simpleName}",
                        DiagnosticOutcome.ERROR
                    )
                }
            }

            // Background, removed from recents, locked screen, or denied/disabled overlay BAL: notification fallback.
            val reason = when {
                !unlockedAndInteractive && !prefs.advancedBackgroundLaunch -> "screen locked/off (overlay BAL off)"
                !unlockedAndInteractive -> "screen locked/off (overlay permission missing)"
                !NoxAppLifecycle.isForeground && prefs.advancedBackgroundLaunch -> "background/closed (overlay permission missing)"
                !NoxAppLifecycle.isForeground -> "app in background/closed"
                else -> "BAL fallback"
            }
            val posted = postStandbyNotificationFallback(context, isWireless = isWireless)
            if (posted.first) {
                ChargingDiagnostics.record(
                    context,
                    origin,
                    "POWER_CONNECTED ($source): Posted fallback notification ($reason)",
                    DiagnosticOutcome.FALLBACK
                )
            } else {
                ChargingDiagnostics.record(
                    context,
                    origin,
                    "POWER_CONNECTED ($source): Fallback blocked — ${posted.second} ($reason)",
                    DiagnosticOutcome.ERROR
                )
            }
        }

        /**
         * Shared charging-disconnected handler used by both ChargingReceiver and ChargingMonitorService.
         */
        fun handlePowerDisconnectedEvent(
            context: Context,
            prefs: NoxPreferences,
            origin: String = "MANIFEST_RX"
        ) {
            StandbyActivationScheduler.cancel(context, "POWER_DISCONNECTED")
            NoxAppLifecycle.autoLaunchSuppressedForCurrentCharge = false
            ChargingDiagnostics.markPowerDisconnected(context)
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
            ChargingDiagnostics.record(
                context,
                origin,
                "ACTION_POWER_DISCONNECTED (exitOnDisconnect=${prefs.exitOnDisconnect})",
                DiagnosticOutcome.OK
            )
            if (prefs.exitOnDisconnect) {
                val exitIntent = Intent(ACTION_EXIT_STANDBY).apply {
                    setPackage(context.packageName)
                }
                context.sendBroadcast(exitIntent)
            }
        }

        fun hasNotificationPermission(context: Context): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    android.Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                NotificationManagerCompat.from(context).areNotificationsEnabled()
            }
        }

        fun ensureNotificationChannel(context: Context) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.channel_standby_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = context.getString(R.string.channel_standby_desc)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                    setShowBadge(false)
                }
                manager.createNotificationChannel(channel)
            }
        }

        /**
         * Posts the public, tap-to-launch Standby fallback notification.
         * Returns Pair(success, failureReason).
         */
        fun postStandbyNotificationFallback(
            context: Context,
            isWireless: Boolean
        ): Pair<Boolean, String> {
            ensureNotificationChannel(context)
            if (!hasNotificationPermission(context)) {
                return false to "POST_NOTIFICATIONS denied"
            }
            if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) {
                return false to "App notifications disabled"
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            val channel = manager?.getNotificationChannel(CHANNEL_ID)
            if (channel != null && channel.importance == NotificationManager.IMPORTANCE_NONE) {
                return false to "Channel '${CHANNEL_ID}' muted"
            }

            val launchIntent = buildStandbyIntent(context, fromNewTask = true)
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val bodyText = if (isWireless) {
                context.getString(R.string.notif_launch_body_wireless)
            } else {
                context.getString(R.string.notif_launch_body)
            }

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher_monochrome)
                .setContentTitle(context.getString(R.string.notif_launch_title))
                .setContentText(bodyText)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .setOngoing(false)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .build()

            return runCatching {
                NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
                true to ""
            }.getOrElse { err ->
                false to "${err.javaClass.simpleName}: ${err.message}"
            }
        }
    }
}
