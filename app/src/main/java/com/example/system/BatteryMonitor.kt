package com.example.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

data class BatteryState(
    val level: Int = 0,
    val isCharging: Boolean = false,
    val isPlugged: Boolean = false,
    val isFull: Boolean = false,
    val isWireless: Boolean = false,
    val bmIsCharging: Boolean = false,
    val rawStatus: Int = BatteryManager.BATTERY_STATUS_UNKNOWN,
    val rawPlugged: Int = 0,
    val chargeSource: String = "BATTERY",
    val statusLabel: String = "UNKNOWN"
)

sealed class PowerEvent {
    data class Connected(val state: BatteryState) : PowerEvent()
    data class Disconnected(val state: BatteryState) : PowerEvent()
}

/**
 * Centralized charging detection controller backed by application context.
 * Tracks ACTION_BATTERY_CHANGED, ACTION_POWER_CONNECTED, and ACTION_POWER_DISCONNECTED
 * independently of Activity and ViewModel lifecycles while the app process is alive.
 */
class BatteryMonitor(context: Context) {
    private val appContext = context.applicationContext ?: context
    private val _state = MutableStateFlow(readBatteryIntent(null))
    val state: StateFlow<BatteryState> = _state.asStateFlow()

    private val _powerEvents = MutableSharedFlow<PowerEvent>(extraBufferCapacity = 8)
    val powerEvents: SharedFlow<PowerEvent> = _powerEvents.asSharedFlow()

    private var activeClients = 0
    @Volatile
    private var registered = false

    val isRegistered: Boolean
        get() = registered

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            when (action) {
                Intent.ACTION_BATTERY_CHANGED -> {
                    val prev = _state.value
                    val updated = readBatteryIntent(intent)
                    _state.value = updated
                    ChargingDiagnostics.markBatteryBroadcast(appContext)
                    // Detect charging edge transitions even if OEM skips ACTION_POWER_CONNECTED/DISCONNECTED
                    if (!prev.isCharging && updated.isCharging) {
                        NoxAppLifecycle.autoLaunchSuppressedForCurrentCharge = false
                        ChargingDiagnostics.markPowerConnected(appContext)
                        ChargingDiagnostics.record(
                            context = appContext,
                            source = "BATTERY_CHANGED",
                            message = "Charging edge ON (${updated.chargeSource}, status=${updated.statusLabel}, ${updated.level}%)",
                            outcome = DiagnosticOutcome.OK
                        )
                        _powerEvents.tryEmit(PowerEvent.Connected(updated))
                    } else if (prev.isCharging && !updated.isCharging) {
                        StandbyActivationScheduler.cancel(appContext, "BATTERY_DISCONNECTED")
                        NoxAppLifecycle.autoLaunchSuppressedForCurrentCharge = false
                        ChargingDiagnostics.markPowerDisconnected(appContext)
                        ChargingDiagnostics.record(
                            context = appContext,
                            source = "BATTERY_CHANGED",
                            message = "Charging edge OFF (status=${updated.statusLabel}, ${updated.level}%)",
                            outcome = DiagnosticOutcome.OK
                        )
                        _powerEvents.tryEmit(PowerEvent.Disconnected(updated))
                    }
                }

                Intent.ACTION_POWER_CONNECTED -> {
                    val updated = readBatteryIntent(null, forcePlugged = true)
                    _state.value = updated
                    NoxAppLifecycle.autoLaunchSuppressedForCurrentCharge = false
                    ChargingDiagnostics.markPowerConnected(appContext)
                    ChargingDiagnostics.record(
                        context = appContext,
                        source = "DYNAMIC_RX",
                        message = "ACTION_POWER_CONNECTED (${updated.chargeSource}, status=${updated.statusLabel}, ${updated.level}%)",
                        outcome = DiagnosticOutcome.OK
                    )
                    _powerEvents.tryEmit(PowerEvent.Connected(updated))
                }

                Intent.ACTION_POWER_DISCONNECTED -> {
                    StandbyActivationScheduler.cancel(appContext, "POWER_DISCONNECTED")
                    val updated = readBatteryIntent(null, forceDisconnected = true)
                    _state.value = updated
                    NoxAppLifecycle.autoLaunchSuppressedForCurrentCharge = false
                    ChargingDiagnostics.markPowerDisconnected(appContext)
                    ChargingDiagnostics.record(
                        context = appContext,
                        source = "DYNAMIC_RX",
                        message = "ACTION_POWER_DISCONNECTED (${updated.level}%)",
                        outcome = DiagnosticOutcome.OK
                    )
                    _powerEvents.tryEmit(PowerEvent.Disconnected(updated))
                }
            }
        }
    }

    @Synchronized
    fun start() {
        activeClients += 1
        val latest = readBatteryIntent(null)
        _state.value = latest
        if (registered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
        }
        val sticky = try {
            val result = ContextCompat.registerReceiver(
                appContext,
                receiver,
                filter,
                ContextCompat.RECEIVER_EXPORTED
            )
            registered = true
            ChargingDiagnostics.dynamicReceiverRegistered = true
            result
        } catch (err: Exception) {
            registered = false
            ChargingDiagnostics.dynamicReceiverRegistered = false
            ChargingDiagnostics.record(
                context = appContext,
                source = "DYNAMIC_RX",
                message = "Register failed: ${err.javaClass.simpleName}: ${err.message}",
                outcome = DiagnosticOutcome.ERROR
            )
            null
        }
        if (sticky != null) {
            _state.value = readBatteryIntent(sticky)
            ChargingDiagnostics.markBatteryBroadcast(appContext)
        }
        if (registered) {
            ChargingDiagnostics.record(
                context = appContext,
                source = "DYNAMIC_RX",
                message = "Registered (charging=${_state.value.isCharging}, plugged=${_state.value.isPlugged}, src=${_state.value.chargeSource}, status=${_state.value.statusLabel}, ${_state.value.level}%)",
                outcome = DiagnosticOutcome.OK
            )
        }
    }

    @Synchronized
    fun refreshNow(): BatteryState {
        val latest = readBatteryIntent(null)
        _state.value = latest
        return latest
    }

    @Synchronized
    fun stop() {
        if (activeClients <= 0) return
        activeClients -= 1
        if (activeClients > 0 || !registered) return
        try {
            appContext.unregisterReceiver(receiver)
        } catch (_: IllegalArgumentException) {
        }
        registered = false
        ChargingDiagnostics.dynamicReceiverRegistered = false
        ChargingDiagnostics.record(
            context = appContext,
            source = "DYNAMIC_RX",
            message = "Unregistered (activeClients=0)",
            outcome = DiagnosticOutcome.OK
        )
    }

    private fun readBatteryIntent(
        intent: Intent?,
        forcePlugged: Boolean = false,
        forceDisconnected: Boolean = false
    ): BatteryState {
        val sticky = intent ?: runCatching {
            appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()

        val bm = appContext.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val bmCharging = runCatching { bm?.isCharging ?: false }.getOrDefault(false)

        val level = sticky?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = sticky?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = if (level >= 0 && scale > 0) {
            ((level * 100f) / scale).toInt().coerceIn(0, 100)
        } else {
            bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.coerceIn(0, 100) ?: 0
        }

        val status = sticky?.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
            ?: BatteryManager.BATTERY_STATUS_UNKNOWN
        val plugged = if (forceDisconnected) 0 else sticky?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0

        val isWireless = (plugged and BatteryManager.BATTERY_PLUGGED_WIRELESS) != 0
        val isPlugged = !forceDisconnected && (forcePlugged || plugged != 0)
        val isFull = status == BatteryManager.BATTERY_STATUS_FULL

        // Detect connected chargers even when FULL or paused at adaptive charge limit (e.g. 80%)
        val isCharging = !forceDisconnected && (
            forcePlugged ||
                plugged != 0 ||
                status == BatteryManager.BATTERY_STATUS_CHARGING ||
                (status == BatteryManager.BATTERY_STATUS_FULL && plugged != 0) ||
                bmCharging
            )

        val source = when {
            forceDisconnected -> "BATTERY"
            isWireless -> "WIRELESS"
            (plugged and BatteryManager.BATTERY_PLUGGED_AC) != 0 -> "AC"
            (plugged and BatteryManager.BATTERY_PLUGGED_USB) != 0 -> "USB"
            (plugged and BatteryManager.BATTERY_PLUGGED_DOCK) != 0 -> "DOCK"
            forcePlugged || bmCharging || status == BatteryManager.BATTERY_STATUS_CHARGING -> "CHARGER"
            else -> "BATTERY"
        }

        val statusLabel = when (status) {
            BatteryManager.BATTERY_STATUS_CHARGING -> "CHARGING"
            BatteryManager.BATTERY_STATUS_FULL -> "FULL"
            BatteryManager.BATTERY_STATUS_DISCHARGING -> "DISCHARGING"
            BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "NOT CHARGING"
            else -> "UNKNOWN"
        }

        return BatteryState(
            level = pct,
            isCharging = isCharging,
            isPlugged = isPlugged,
            isFull = isFull,
            isWireless = isWireless,
            bmIsCharging = bmCharging,
            rawStatus = status,
            rawPlugged = plugged,
            chargeSource = source,
            statusLabel = statusLabel
        )
    }

    companion object {
        fun isDeviceChargingOrPlugged(context: Context): Boolean {
            val sticky = runCatching {
                context.applicationContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            }.getOrNull()
            val plugged = sticky?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
            val status = sticky?.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
                ?: BatteryManager.BATTERY_STATUS_UNKNOWN
            val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
            val bmCharging = runCatching { bm?.isCharging ?: false }.getOrDefault(false)
            return plugged != 0 ||
                status == BatteryManager.BATTERY_STATUS_CHARGING ||
                (status == BatteryManager.BATTERY_STATUS_FULL && plugged != 0) ||
                bmCharging
        }
    }
}
