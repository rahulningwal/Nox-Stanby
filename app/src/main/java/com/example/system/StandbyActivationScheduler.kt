package com.example.system

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.example.NoxApplication
import com.example.data.PreferencesRepository
import com.example.model.NoxPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.ceil

data class PendingActivationState(
    val isPending: Boolean = false,
    val remainingSeconds: Int = 0,
    val totalDelaySeconds: Int = 0,
    val chargeSource: String = "",
    val origin: String = "",
    val triggerElapsedRealtime: Long = 0L
)

/**
 * Centralized, thread-safe delayed Standby activation scheduler.
 *
 * Ensures foreground (`MainActivity`), background (`ChargingMonitorService`), and manifest
 * (`ChargingReceiver`) power-connected signals share a single countdown without duplicate
 * timers or duplicate launches.
 *
 * Uses a main-looper countdown for responsive in-process tracking paired with an inexact
 * `AlarmManager.setAndAllowWhileIdle` wakeup backup so locked-screen and closed-app delays
 * fire cleanly without extra alarm permissions or `goAsync()` ANR risks.
 */
object StandbyActivationScheduler {
    const val ACTION_DELAYED_ACTIVATION_FIRE = "com.noxstanby.app.ACTION_DELAYED_ACTIVATION_FIRE"
    const val EXTRA_GENERATION = "extra_generation"
    private const val ALARM_REQUEST_CODE = 4205
    private const val TICK_INTERVAL_MS = 1_000L

    private val lock = Any()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _pending = MutableStateFlow(PendingActivationState())
    val pending: StateFlow<PendingActivationState> = _pending.asStateFlow()

    @Volatile
    private var activeGeneration: Long = 0L

    @Volatile
    private var activeAppContext: Context? = null

    private var activeTickRunnable: Runnable? = null

    private data class PendingMeta(
        val generation: Long,
        val source: String,
        val isWireless: Boolean,
        val origin: String,
        val totalDelaySeconds: Int,
        val triggerElapsedRealtime: Long
    )

    @Volatile
    private var activeMeta: PendingMeta? = null

    /**
     * Schedules an automatic Standby activation after [prefs.activationDelaySeconds],
     * or executes immediately when the delay is 0s (Instant).
     *
     * If a countdown is already active for the current charge session, duplicate requests
     * from other observers (`MainActivity`, `ChargingMonitorService`, `ChargingReceiver`,
     * or `onResume`) keep the existing countdown running instead of restarting or duplicating it.
     */
    fun scheduleOrExecute(
        context: Context,
        prefs: NoxPreferences,
        source: String,
        isWireless: Boolean,
        origin: String,
        respectSessionSuppression: Boolean = false
    ) {
        val appCtx = context.applicationContext ?: context
        if (!prefs.standbyEnabled) {
            cancel(appCtx, "STANDBY_DISABLED")
            ChargingDiagnostics.record(
                appCtx,
                origin,
                "POWER_CONNECTED ($source) skipped: Standby Mode disabled",
                DiagnosticOutcome.SKIPPED
            )
            return
        }
        if (!prefs.launchOnCharging) {
            cancel(appCtx, "LAUNCH_ON_CHARGING_DISABLED")
            ChargingDiagnostics.record(
                appCtx,
                origin,
                "POWER_CONNECTED ($source) skipped: Launch on Charging disabled",
                DiagnosticOutcome.SKIPPED
            )
            return
        }
        if (NoxAppLifecycle.standbyActive || NoxAppLifecycle.dreamActive) {
            cancel(appCtx, "ALREADY_ACTIVE")
            return
        }
        if (respectSessionSuppression && NoxAppLifecycle.autoLaunchSuppressedForCurrentCharge) {
            ChargingDiagnostics.record(
                appCtx,
                origin,
                "Skipped ($source): suppressed for current charge session",
                DiagnosticOutcome.SKIPPED
            )
            return
        }

        if (!respectSessionSuppression) {
            NoxAppLifecycle.autoLaunchSuppressedForCurrentCharge = false
            ChargingDiagnostics.markPowerConnected(appCtx)
        }

        val delaySec = prefs.activationDelaySeconds.coerceAtLeast(0)
        if (delaySec == 0) {
            cancel(appCtx, "INSTANT_ACTIVATION", silent = true)
            ChargingReceiver.handlePowerConnectedEvent(
                context = appCtx,
                prefs = prefs,
                source = source,
                isWireless = isWireless,
                origin = origin
            )
            return
        }

        val shouldSchedule: Boolean
        val meta: PendingMeta
        synchronized(lock) {
            if (_pending.value.isPending && activeMeta != null) {
                ChargingDiagnostics.record(
                    appCtx,
                    origin,
                    "POWER_CONNECTED ($source): Countdown already running (${_pending.value.remainingSeconds}s left)",
                    DiagnosticOutcome.SKIPPED
                )
                return
            }

            activeAppContext = appCtx
            val generation = ++activeGeneration
            val nowElapsed = SystemClock.elapsedRealtime()
            val triggerAt = nowElapsed + (delaySec * 1_000L)
            meta = PendingMeta(
                generation = generation,
                source = source,
                isWireless = isWireless,
                origin = origin,
                totalDelaySeconds = delaySec,
                triggerElapsedRealtime = triggerAt
            )
            activeMeta = meta
            _pending.value = PendingActivationState(
                isPending = true,
                remainingSeconds = delaySec,
                totalDelaySeconds = delaySec,
                chargeSource = source,
                origin = origin,
                triggerElapsedRealtime = triggerAt
            )
            clearHandlerCallbacksLocked()
            scheduleTickLocked(generation)
            shouldSchedule = true
        }

        if (shouldSchedule) {
            scheduleBackupAlarm(appCtx, meta)
            ChargingDiagnostics.record(
                appCtx,
                origin,
                "Delayed activation scheduled: ${delaySec}s ($source)",
                DiagnosticOutcome.OK
            )
        }
    }

    /**
     * Cancels any pending countdown and backup alarm (e.g. charger disconnected, manual launch,
     * Standby opened, or setting disabled).
     */
    fun cancel(context: Context?, reason: String, silent: Boolean = false) {
        val ctx = context?.applicationContext ?: context ?: activeAppContext
        val previous: PendingActivationState
        synchronized(lock) {
            previous = _pending.value
            activeGeneration += 1
            activeMeta = null
            clearHandlerCallbacksLocked()
            _pending.value = PendingActivationState()
        }
        if (ctx != null) {
            cancelBackupAlarm(ctx)
            if (previous.isPending && !silent) {
                ChargingDiagnostics.record(
                    ctx,
                    "DELAY",
                    "Pending activation cancelled: $reason (${previous.remainingSeconds}s left)",
                    DiagnosticOutcome.SKIPPED
                )
            }
        }
    }

    /**
     * Called by [ChargingReceiver] when the backup [AlarmManager] fires after the delay.
     * Deduplicated against the in-process countdown using [generation].
     */
    fun onAlarmFired(context: Context, generation: Long) {
        val appCtx = context.applicationContext ?: context
        val meta: PendingMeta?
        synchronized(lock) {
            val current = activeMeta
            if (current != null && generation > 0L && current.generation != generation) {
                return
            }
            if (current == null && generation > 0L && generation <= activeGeneration) {
                // Already executed or cancelled in this process
                return
            }
            meta = current
            activeGeneration += 1
            activeMeta = null
            clearHandlerCallbacksLocked()
            _pending.value = PendingActivationState()
        }
        cancelBackupAlarm(appCtx)

        val resolvedSource = meta?.source ?: readCurrentChargeSource(appCtx)
        val resolvedWireless = meta?.isWireless ?: (resolvedSource == "WIRELESS")
        val resolvedOrigin = meta?.origin ?: "DELAY_ALARM"
        executeDueActivation(appCtx, resolvedSource, resolvedWireless, resolvedOrigin)
    }

    private fun scheduleTickLocked(generation: Long) {
        val runnable = object : Runnable {
            override fun run() {
                val fireMeta: PendingMeta?
                synchronized(lock) {
                    val current = activeMeta
                    if (current == null || current.generation != generation) return

                    val remainingMs = current.triggerElapsedRealtime - SystemClock.elapsedRealtime()
                    if (remainingMs <= 0L) {
                        fireMeta = current
                        activeMeta = null
                        activeTickRunnable = null
                        _pending.value = PendingActivationState()
                    } else {
                        val remainingSec = ceil(remainingMs / 1000.0).toInt().coerceAtLeast(1)
                        _pending.value = _pending.value.copy(remainingSeconds = remainingSec)
                        val nextDelayMs = remainingMs.coerceAtMost(TICK_INTERVAL_MS)
                        mainHandler.postDelayed(this, nextDelayMs)
                        fireMeta = null
                    }
                }

                if (fireMeta != null) {
                    val ctx = activeAppContext ?: return
                    cancelBackupAlarm(ctx)
                    executeDueActivation(ctx, fireMeta.source, fireMeta.isWireless, fireMeta.origin)
                }
            }
        }
        activeTickRunnable = runnable
        val initialDelayMs = (activeMeta?.triggerElapsedRealtime?.minus(SystemClock.elapsedRealtime()) ?: TICK_INTERVAL_MS)
            .coerceIn(1L, TICK_INTERVAL_MS)
        mainHandler.postDelayed(runnable, initialDelayMs)
    }

    private fun clearHandlerCallbacksLocked() {
        activeTickRunnable?.let { mainHandler.removeCallbacks(it) }
        activeTickRunnable = null
    }

    private fun executeDueActivation(
        context: Context,
        source: String,
        isWireless: Boolean,
        origin: String
    ) {
        ioScope.launch {
            executeDueActivationSuspend(context, source, isWireless, origin)
        }
    }

    internal suspend fun executeDueActivationSuspend(
        context: Context,
        source: String,
        isWireless: Boolean,
        origin: String
    ) {
        val appCtx = context.applicationContext ?: context
        val repo = (appCtx as? NoxApplication)?.container?.preferencesRepository
            ?: PreferencesRepository(appCtx)
        val prefs = repo.preferencesFlow.first()

        if (!isStillCharging(appCtx)) {
            ChargingDiagnostics.record(
                appCtx,
                "DELAY",
                "Delayed activation skipped: charger disconnected before timer elapsed",
                DiagnosticOutcome.SKIPPED
            )
            return
        }
        if (NoxAppLifecycle.autoLaunchSuppressedForCurrentCharge) {
            ChargingDiagnostics.record(
                appCtx,
                "DELAY",
                "Delayed activation skipped: suppressed for current charge session",
                DiagnosticOutcome.SKIPPED
            )
            return
        }

        ChargingDiagnostics.record(
            appCtx,
            "DELAY",
            "Activation delay elapsed — launching Standby ($source, origin=$origin)",
            DiagnosticOutcome.OK
        )
        ChargingReceiver.handlePowerConnectedEvent(
            context = appCtx,
            prefs = prefs,
            source = source,
            isWireless = isWireless,
            origin = origin
        )
    }

    private fun isStillCharging(context: Context): Boolean {
        val sticky = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        val plugged = sticky?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        if (plugged != 0) return true
        val monitorState = (context.applicationContext as? NoxApplication)
            ?.container?.batteryMonitor?.state?.value
        return monitorState?.isCharging == true || monitorState?.isPlugged == true
    }

    private fun readCurrentChargeSource(context: Context): String {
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

    private fun buildAlarmPendingIntent(context: Context, generation: Long): PendingIntent {
        val intent = Intent(context, ChargingReceiver::class.java).apply {
            action = ACTION_DELAYED_ACTIVATION_FIRE
            putExtra(EXTRA_GENERATION, generation)
        }
        return PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun scheduleBackupAlarm(context: Context, meta: PendingMeta) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pi = buildAlarmPendingIntent(context, meta.generation)
        runCatching {
            am.setAndAllowWhileIdle(
                AlarmManager.ELAPSED_REALTIME_WAKEUP,
                meta.triggerElapsedRealtime,
                pi
            )
        }
    }

    private fun cancelBackupAlarm(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pi = buildAlarmPendingIntent(context, 0L)
        runCatching {
            am.cancel(pi)
            pi.cancel()
        }
    }

    @Synchronized
    fun resetForTesting(context: Context? = null) {
        val ctx = context?.applicationContext ?: context ?: activeAppContext
        activeGeneration += 1
        activeMeta = null
        clearHandlerCallbacksLocked()
        _pending.value = PendingActivationState()
        if (ctx != null) {
            cancelBackupAlarm(ctx)
        }
        activeAppContext = null
    }
}
