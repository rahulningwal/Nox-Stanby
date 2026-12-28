package com.example.system

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.NoxApplication
import com.example.R
import com.example.data.PreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Optional, user-enabled persistent charging-monitoring foreground service (specialUse).
 *
 * Reuses the centralized [BatteryMonitor] owned by [NoxApplication] so no duplicate broadcast
 * receivers are registered. Runs strictly event-driven with zero polling loops or wake locks.
 * Survives Recent Apps removal (`stopWithTask="false"` + `START_STICKY`), while honoring
 * Android's system behavior for process termination and explicit Force Stop.
 */
class ChargingMonitorService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var collectorJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureMonitorChannel(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        if (action == ACTION_STOP_MONITOR) {
            handleStopRequested()
            return START_NOT_STICKY
        }

        if (!promoteToForeground()) {
            stopSelf()
            return START_NOT_STICKY
        }

        val wasAlreadyRunning = isRunning
        isRunning = true

        val appContainer = (application as? NoxApplication)?.container
        val prefsRepo = appContainer?.preferencesRepository ?: PreferencesRepository(applicationContext)
        val batteryMonitor = appContainer?.batteryMonitor

        // Validate persisted opt-in before staying active (e.g. after START_STICKY process restart)
        serviceScope.launch {
            val prefs = prefsRepo.preferencesFlow.first()
            if (!prefs.backgroundMonitorEnabled || !prefs.standbyEnabled || !prefs.launchOnCharging) {
                ChargingDiagnostics.record(
                    applicationContext,
                    "MONITOR_SVC",
                    "Stopping service: monitor=${prefs.backgroundMonitorEnabled}, standby=${prefs.standbyEnabled}, launchOnCharging=${prefs.launchOnCharging}",
                    DiagnosticOutcome.SKIPPED
                )
                stopForegroundCompat()
                isRunning = false
                stopSelf()
                return@launch
            }

            if (batteryMonitor == null) {
                ChargingDiagnostics.record(
                    applicationContext,
                    "MONITOR_SVC",
                    "BatteryMonitor unavailable — stopping monitor service",
                    DiagnosticOutcome.ERROR
                )
                stopForegroundCompat()
                isRunning = false
                stopSelf()
                return@launch
            }

            batteryMonitor.start()
            ensurePowerEventCollector(batteryMonitor, prefsRepo)

            if (!wasAlreadyRunning) {
                ChargingDiagnostics.record(
                    applicationContext,
                    "MONITOR_SVC",
                    "ChargingMonitorService started (specialUse, START_STICKY, stopWithTask=false)",
                    DiagnosticOutcome.OK
                )
            } else {
                ChargingDiagnostics.record(
                    applicationContext,
                    "MONITOR_SVC",
                    "ChargingMonitorService already running — duplicate start ignored",
                    DiagnosticOutcome.SKIPPED
                )
            }
        }

        return START_STICKY
    }

    private fun ensurePowerEventCollector(
        batteryMonitor: BatteryMonitor,
        prefsRepo: PreferencesRepository
    ) {
        if (collectorJob?.isActive == true) return
        collectorJob = serviceScope.launch {
            batteryMonitor.powerEvents.collect { event ->
                val prefs = prefsRepo.preferencesFlow.first()
                when (event) {
                    is PowerEvent.Connected -> {
                        StandbyActivationScheduler.scheduleOrExecute(
                            context = applicationContext,
                            prefs = prefs,
                            source = event.state.chargeSource,
                            isWireless = event.state.isWireless,
                            origin = "MONITOR_SVC"
                        )
                    }

                    is PowerEvent.Disconnected -> {
                        StandbyActivationScheduler.cancel(applicationContext, "POWER_DISCONNECTED")
                        ChargingReceiver.handlePowerDisconnectedEvent(
                            context = applicationContext,
                            prefs = prefs,
                            origin = "MONITOR_SVC"
                        )
                    }
                }
            }
        }
    }

    private fun handleStopRequested() {
        val appContainer = (application as? NoxApplication)?.container
        val prefsRepo = appContainer?.preferencesRepository ?: PreferencesRepository(applicationContext)
        isRunning = false
        collectorJob?.cancel()
        collectorJob = null
        serviceScope.launch {
            runCatching { prefsRepo.setBackgroundMonitorEnabled(false) }
            ChargingDiagnostics.record(
                applicationContext,
                "MONITOR_SVC",
                "ChargingMonitorService stopped via notification Stop action",
                DiagnosticOutcome.OK
            )
            stopForegroundCompat()
            stopSelf()
        }
    }

    private fun promoteToForeground(): Boolean {
        ensureMonitorChannel(this)
        val notification = buildNotification(this)
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    MONITOR_NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(MONITOR_NOTIFICATION_ID, notification)
            }
            true
        }.getOrElse { err ->
            ChargingDiagnostics.record(
                applicationContext,
                "MONITOR_SVC",
                "startForeground failed: ${err.javaClass.simpleName}: ${err.message}",
                DiagnosticOutcome.ERROR
            )
            false
        }
    }

    private fun stopForegroundCompat() {
        runCatching {
            stopForeground(STOP_FOREGROUND_REMOVE)
        }
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        ChargingDiagnostics.record(
            applicationContext,
            "MONITOR_SVC",
            "Task removed from Recent Apps — service stays active (START_STICKY, running=$isRunning)",
            DiagnosticOutcome.OK
        )
    }

    override fun onDestroy() {
        isRunning = false
        collectorJob?.cancel()
        collectorJob = null
        serviceScope.cancel()
        ChargingDiagnostics.record(
            applicationContext,
            "MONITOR_SVC",
            "ChargingMonitorService destroyed",
            DiagnosticOutcome.OK
        )
        super.onDestroy()
    }

    companion object {
        const val MONITOR_CHANNEL_ID = "nox_monitor_channel"
        const val MONITOR_NOTIFICATION_ID = 4202
        const val ACTION_START_MONITOR = "com.noxstanby.app.ACTION_START_MONITOR"
        const val ACTION_STOP_MONITOR = "com.noxstanby.app.ACTION_STOP_MONITOR"

        @Volatile
        var isRunning: Boolean = false
            internal set

        fun ensureMonitorChannel(context: Context) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (manager.getNotificationChannel(MONITOR_CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    MONITOR_CHANNEL_ID,
                    context.getString(R.string.channel_monitor_name),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = context.getString(R.string.channel_monitor_desc)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                    setShowBadge(false)
                    setSound(null, null)
                    enableVibration(false)
                }
                manager.createNotificationChannel(channel)
            }
        }

        fun buildNotification(context: Context): Notification {
            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPending = PendingIntent.getActivity(
                context,
                10,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val stopIntent = Intent(context, ChargingMonitorService::class.java).apply {
                action = ACTION_STOP_MONITOR
            }
            val stopPending = PendingIntent.getService(
                context,
                11,
                stopIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            return NotificationCompat.Builder(context, MONITOR_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher_monochrome)
                .setContentTitle(context.getString(R.string.notif_monitor_title))
                .setContentText(context.getString(R.string.notif_monitor_body))
                .setContentIntent(openPending)
                .setOngoing(true)
                .setSilent(true)
                .setOnlyAlertOnce(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setCategory(NotificationCompat.CATEGORY_SERVICE)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .addAction(0, context.getString(R.string.action_stop), stopPending)
                .build()
        }

        /**
         * Starts the optional persistent charging monitor foreground service safely.
         * Guards against Android 12-16 background FGS start restrictions.
         */
        fun start(context: Context): Boolean {
            ensureMonitorChannel(context)
            val intent = Intent(context, ChargingMonitorService::class.java).apply {
                action = ACTION_START_MONITOR
            }
            return runCatching {
                ContextCompat.startForegroundService(context, intent)
                true
            }.getOrElse { err ->
                ChargingDiagnostics.record(
                    context,
                    "MONITOR_SVC",
                    "Could not start ChargingMonitorService: ${err.javaClass.simpleName}: ${err.message}",
                    DiagnosticOutcome.ERROR
                )
                false
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, ChargingMonitorService::class.java))
            }
        }
    }
}
