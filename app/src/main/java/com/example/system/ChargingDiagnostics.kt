package com.example.system

import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.service.dreams.DreamService
import androidx.core.app.NotificationManagerCompat
import com.example.standby.NoxDreamService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class DiagnosticOutcome(val label: String) {
    OK("OK"),
    FALLBACK("FALLBACK"),
    SKIPPED("SKIPPED"),
    ERROR("ERROR")
}

data class DiagnosticEvent(
    val timestampMillis: Long,
    val source: String,
    val message: String,
    val outcome: DiagnosticOutcome
) {
    fun formattedTime(): String {
        val fmt = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        return fmt.format(Date(timestampMillis))
    }

    fun serialize(): String = "$timestampMillis|$source|${outcome.name}|${message.replace('|', '/').replace('\n', ' ')}"

    companion object {
        fun deserialize(raw: String): DiagnosticEvent? {
            val parts = raw.split('|', limit = 4)
            if (parts.size < 4) return null
            val ts = parts[0].toLongOrNull() ?: return null
            val outcome = DiagnosticOutcome.entries.firstOrNull { it.name == parts[2] } ?: DiagnosticOutcome.OK
            return DiagnosticEvent(ts, parts[1], parts[3], outcome)
        }
    }
}

data class DreamSystemStatus(
    val manifestRegistered: Boolean = false,
    val permissionProtected: Boolean = false,
    val selectedComponent: String = "",
    val isNoxSelected: Boolean = false,
    val screensaverEnabled: Boolean? = null,
    val activateOnSleep: Boolean? = null,
    val activateOnDock: Boolean? = null
) {
    val fullyReady: Boolean
        get() = manifestRegistered && isNoxSelected &&
            (screensaverEnabled == true) &&
            (activateOnSleep == true || activateOnDock == true)
}

data class NotificationSystemStatus(
    val permissionGranted: Boolean = false,
    val appEnabled: Boolean = false,
    val channelExists: Boolean = false,
    val channelImportance: Int = NotificationManager.IMPORTANCE_NONE,
    val channelEnabled: Boolean = false
)

data class ChargingDiagnosticSnapshot(
    val battery: BatteryState = BatteryState(),
    val dynamicReceiverRegistered: Boolean = false,
    val manifestReceiverEnabled: Boolean = false,
    val lastBatteryBroadcastAt: Long = 0L,
    val lastPowerConnectedAt: Long = 0L,
    val lastPowerDisconnectedAt: Long = 0L,
    val mainStarted: Boolean = false,
    val standbyActive: Boolean = false,
    val dreamActive: Boolean = false,
    val suppressedForCharge: Boolean = false,
    val screenInteractiveAndUnlocked: Boolean = true,
    val monitorServiceRunning: Boolean = false,
    val overlayPermissionGranted: Boolean = false,
    val ignoringBatteryOptimizations: Boolean = false,
    val pendingActivation: PendingActivationState = PendingActivationState(),
    val dreamStatus: DreamSystemStatus = DreamSystemStatus(),
    val notificationStatus: NotificationSystemStatus = NotificationSystemStatus(),
    val events: List<DiagnosticEvent> = emptyList()
)

object ChargingDiagnostics {
    private const val PREFS_NAME = "nox_diagnostics_prefs"
    private const val KEY_EVENTS = "events_log"
    private const val KEY_LAST_POWER_CONNECTED = "last_power_connected"
    private const val KEY_LAST_POWER_DISCONNECTED = "last_power_disconnected"
    private const val KEY_LAST_BATTERY_BROADCAST = "last_battery_broadcast"
    private const val MAX_EVENTS = 25

    private val lock = Any()
    private val _events = MutableStateFlow<List<DiagnosticEvent>>(emptyList())
    val events: StateFlow<List<DiagnosticEvent>> = _events.asStateFlow()

    @Volatile
    private var loadedFromPrefs = false

    @Volatile
    var dynamicReceiverRegistered: Boolean = false

    @Volatile
    var lastPowerConnectedAt: Long = 0L

    @Volatile
    var lastPowerDisconnectedAt: Long = 0L

    @Volatile
    var lastBatteryBroadcastAt: Long = 0L

    fun ensureLoaded(context: Context) {
        if (loadedFromPrefs) return
        synchronized(lock) {
            if (loadedFromPrefs) return
            val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val rawList = sp.getString(KEY_EVENTS, "").orEmpty()
            val parsed = rawList.lines()
                .filter { it.isNotBlank() }
                .mapNotNull { DiagnosticEvent.deserialize(it) }
                .take(MAX_EVENTS)
            _events.value = parsed
            lastPowerConnectedAt = sp.getLong(KEY_LAST_POWER_CONNECTED, 0L)
            lastPowerDisconnectedAt = sp.getLong(KEY_LAST_POWER_DISCONNECTED, 0L)
            lastBatteryBroadcastAt = sp.getLong(KEY_LAST_BATTERY_BROADCAST, 0L)
            loadedFromPrefs = true
        }
    }

    const val LOG_TAG = "NoxStandby"

    fun record(context: Context, source: String, message: String, outcome: DiagnosticOutcome) {
        ensureLoaded(context)
        when (outcome) {
            DiagnosticOutcome.ERROR -> android.util.Log.e(LOG_TAG, "[$source] $message")
            DiagnosticOutcome.FALLBACK, DiagnosticOutcome.SKIPPED -> android.util.Log.w(LOG_TAG, "[$source] $message")
            DiagnosticOutcome.OK -> android.util.Log.d(LOG_TAG, "[$source] $message")
        }
        val entry = DiagnosticEvent(
            timestampMillis = System.currentTimeMillis(),
            source = source,
            message = message,
            outcome = outcome
        )
        synchronized(lock) {
            val updated = (listOf(entry) + _events.value).take(MAX_EVENTS)
            _events.value = updated
            val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            sp.edit()
                .putString(KEY_EVENTS, updated.joinToString("\n") { it.serialize() })
                .apply()
        }
    }

    fun markPowerConnected(context: Context) {
        ensureLoaded(context)
        val ts = System.currentTimeMillis()
        lastPowerConnectedAt = ts
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putLong(KEY_LAST_POWER_CONNECTED, ts).apply()
    }

    fun markPowerDisconnected(context: Context) {
        ensureLoaded(context)
        val ts = System.currentTimeMillis()
        lastPowerDisconnectedAt = ts
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putLong(KEY_LAST_POWER_DISCONNECTED, ts).apply()
    }

    fun markBatteryBroadcast(context: Context) {
        ensureLoaded(context)
        val ts = System.currentTimeMillis()
        lastBatteryBroadcastAt = ts
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putLong(KEY_LAST_BATTERY_BROADCAST, ts).apply()
    }

    fun clearLog(context: Context) {
        synchronized(lock) {
            _events.value = emptyList()
            lastPowerConnectedAt = 0L
            lastPowerDisconnectedAt = 0L
            lastBatteryBroadcastAt = 0L
            loadedFromPrefs = true
            context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit().clear().apply()
        }
    }

    fun inspectDreamStatus(context: Context): DreamSystemStatus {
        val intent = Intent(DreamService.SERVICE_INTERFACE)
        val resolved = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.queryIntentServices(
                    intent,
                    PackageManager.ResolveInfoFlags.of(PackageManager.GET_META_DATA.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.queryIntentServices(intent, PackageManager.GET_META_DATA)
            }
        }.getOrDefault(emptyList())

        val dreamInfo = resolved.firstOrNull {
            it.serviceInfo?.packageName == context.packageName &&
                it.serviceInfo?.name == NoxDreamService::class.java.name
        }?.serviceInfo

        val selected = runCatching {
            Settings.Secure.getString(context.contentResolver, "screensaver_components").orEmpty()
        }.getOrDefault("")

        val isSelected = selected.contains(context.packageName) &&
            selected.contains(NoxDreamService::class.java.simpleName)

        fun readSecureBool(key: String): Boolean? = runCatching {
            Settings.Secure.getInt(context.contentResolver, key) == 1
        }.getOrNull()

        return DreamSystemStatus(
            manifestRegistered = dreamInfo != null,
            permissionProtected = dreamInfo?.permission == android.Manifest.permission.BIND_DREAM_SERVICE,
            selectedComponent = selected.ifBlank { "None" },
            isNoxSelected = isSelected,
            screensaverEnabled = readSecureBool("screensaver_enabled"),
            activateOnSleep = readSecureBool("screensaver_activate_on_sleep"),
            activateOnDock = readSecureBool("screensaver_activate_on_dock")
        )
    }

    fun inspectManifestReceiverEnabled(context: Context): Boolean {
        return runCatching {
            val cn = ComponentName(context, ChargingReceiver::class.java)
            val setting = context.packageManager.getComponentEnabledSetting(cn)
            val enabledBySetting = setting == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT ||
                setting == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getReceiverInfo(cn, PackageManager.ComponentInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getReceiverInfo(cn, 0)
            }
            enabledBySetting && info.enabled
        }.getOrDefault(false)
    }

    fun inspectNotificationStatus(context: Context): NotificationSystemStatus {
        ChargingReceiver.ensureNotificationChannel(context)
        val permGranted = ChargingReceiver.hasNotificationPermission(context)
        val appEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        val channel = manager?.getNotificationChannel(ChargingReceiver.CHANNEL_ID)
        val importance = channel?.importance ?: NotificationManager.IMPORTANCE_NONE
        return NotificationSystemStatus(
            permissionGranted = permGranted,
            appEnabled = appEnabled,
            channelExists = channel != null,
            channelImportance = importance,
            channelEnabled = channel != null && importance != NotificationManager.IMPORTANCE_NONE
        )
    }

    fun captureSnapshot(context: Context, batteryState: BatteryState): ChargingDiagnosticSnapshot {
        ensureLoaded(context)
        val liveRegistered = (context.applicationContext as? com.example.NoxApplication)
            ?.container?.batteryMonitor?.isRegistered
            ?: dynamicReceiverRegistered
        return ChargingDiagnosticSnapshot(
            battery = batteryState,
            dynamicReceiverRegistered = liveRegistered,
            manifestReceiverEnabled = inspectManifestReceiverEnabled(context),
            lastBatteryBroadcastAt = lastBatteryBroadcastAt,
            lastPowerConnectedAt = lastPowerConnectedAt,
            lastPowerDisconnectedAt = lastPowerDisconnectedAt,
            mainStarted = NoxAppLifecycle.mainStarted,
            standbyActive = NoxAppLifecycle.standbyActive,
            dreamActive = NoxAppLifecycle.dreamActive,
            suppressedForCharge = NoxAppLifecycle.autoLaunchSuppressedForCurrentCharge,
            screenInteractiveAndUnlocked = NoxAppLifecycle.isScreenInteractiveAndUnlocked(context),
            monitorServiceRunning = ChargingMonitorService.isRunning,
            overlayPermissionGranted = ChargingReceiver.hasOverlayPermission(context),
            ignoringBatteryOptimizations = ChargingReceiver.isIgnoringBatteryOptimizations(context),
            pendingActivation = StandbyActivationScheduler.pending.value,
            dreamStatus = inspectDreamStatus(context),
            notificationStatus = inspectNotificationStatus(context),
            events = _events.value
        )
    }
}
