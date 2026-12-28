package com.example

import android.Manifest
import android.app.Application
import android.app.KeyguardManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.BatteryManager
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import com.example.model.ActivationDelayOption
import com.example.model.NoxPreferences
import com.example.standby.NoxDreamService
import com.example.standby.StandbyActivity
import com.example.system.BatteryMonitor
import com.example.system.ChargingDiagnostics
import com.example.system.ChargingMonitorService
import com.example.system.ChargingReceiver
import com.example.system.DiagnosticOutcome
import com.example.system.NoxAppLifecycle
import com.example.system.PowerEvent
import com.example.system.StandbyActivationScheduler
import java.time.Duration
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSettings

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ChargingActivationRobolectricTest {

    private lateinit var app: Application
    private lateinit var nm: NotificationManager

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        NoxAppLifecycle.resetForTesting()
        StandbyActivationScheduler.resetForTesting(app)
        ChargingDiagnostics.clearLog(app)
        nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancelAll()
        ChargingReceiver.ensureNotificationChannel(app)
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        runBlocking {
            (app as NoxApplication).container.preferencesRepository.setActivationDelaySeconds(15)
        }
    }

    @Suppress("DEPRECATION")
    private fun sendStickyBattery(status: Int, plugged: Int, level: Int = 62) {
        val intent = Intent(Intent.ACTION_BATTERY_CHANGED).apply {
            putExtra(BatteryManager.EXTRA_STATUS, status)
            putExtra(BatteryManager.EXTRA_PLUGGED, plugged)
            putExtra(BatteryManager.EXTRA_LEVEL, level)
            putExtra(BatteryManager.EXTRA_SCALE, 100)
        }
        app.sendStickyBroadcast(intent)
        shadowOf(app.mainLooper).idle()
    }

    private fun invokeReceiverAndWait(action: String) {
        val receiver = ChargingReceiver()
        val intent = Intent(action)
        receiver.onReceive(app, intent)
        val deadline = System.currentTimeMillis() + 3_000L
        while (System.currentTimeMillis() < deadline) {
            shadowOf(app.mainLooper).idle()
            if (ChargingDiagnostics.events.value.isNotEmpty()) {
                Thread.sleep(50L)
                break
            }
            Thread.sleep(25L)
        }
        shadowOf(app.mainLooper).idle()
    }

    @Test(timeout = 10_000L)
    fun `wired AC charging and disconnect work via dynamic BatteryMonitor`() = runBlocking {
        val monitor = BatteryMonitor(app)
        monitor.start()
        try {
            assertTrue(ChargingDiagnostics.dynamicReceiverRegistered)

            val connectedDeferred = async(start = CoroutineStart.UNDISPATCHED) {
                withTimeout(3_000L) { monitor.powerEvents.first() }
            }
            sendStickyBattery(BatteryManager.BATTERY_STATUS_CHARGING, BatteryManager.BATTERY_PLUGGED_AC, 48)
            app.sendBroadcast(Intent(Intent.ACTION_POWER_CONNECTED))
            shadowOf(app.mainLooper).idle()

            val connectedEvent = connectedDeferred.await()
            assertTrue(connectedEvent is PowerEvent.Connected)
            assertTrue(monitor.state.value.isCharging)
            assertTrue(monitor.state.value.isPlugged)
            assertFalse(monitor.state.value.isWireless)
            assertEquals("AC", monitor.state.value.chargeSource)
            assertEquals(48, monitor.state.value.level)

            val disconnectedDeferred = async(start = CoroutineStart.UNDISPATCHED) {
                withTimeout(3_000L) { monitor.powerEvents.first() }
            }
            sendStickyBattery(BatteryManager.BATTERY_STATUS_DISCHARGING, 0, 48)
            app.sendBroadcast(Intent(Intent.ACTION_POWER_DISCONNECTED))
            shadowOf(app.mainLooper).idle()

            val disconnectedEvent = disconnectedDeferred.await()
            assertTrue(disconnectedEvent is PowerEvent.Disconnected)
            assertFalse(monitor.state.value.isCharging)
            assertFalse(monitor.state.value.isPlugged)
            assertEquals("BATTERY", monitor.state.value.chargeSource)
        } finally {
            monitor.stop()
            assertFalse(ChargingDiagnostics.dynamicReceiverRegistered)
        }
    }

    @Test
    fun `wireless charging and adaptive not-charging plugged states are detected`() {
        val monitor = BatteryMonitor(app)
        monitor.start()
        try {
            sendStickyBattery(BatteryManager.BATTERY_STATUS_CHARGING, BatteryManager.BATTERY_PLUGGED_WIRELESS, 73)
            assertTrue(monitor.state.value.isCharging)
            assertTrue(monitor.state.value.isWireless)
            assertEquals("WIRELESS", monitor.state.value.chargeSource)

            // Regression test for root cause: plugged into USB while status is NOT_CHARGING (e.g. 80% limit)
            sendStickyBattery(BatteryManager.BATTERY_STATUS_NOT_CHARGING, BatteryManager.BATTERY_PLUGGED_USB, 80)
            assertTrue(monitor.state.value.isPlugged)
            assertTrue(monitor.state.value.isCharging)
            assertEquals("USB", monitor.state.value.chargeSource)
            assertEquals("NOT CHARGING", monitor.state.value.statusLabel)
        } finally {
            monitor.stop()
        }
    }

    @Test
    fun `foreground unlocked power connected launches StandbyActivity directly`() = runBlocking {
        (app as NoxApplication).container.preferencesRepository.setActivationDelaySeconds(0)
        NoxAppLifecycle.mainStarted = true
        sendStickyBattery(BatteryManager.BATTERY_STATUS_CHARGING, BatteryManager.BATTERY_PLUGGED_AC, 55)

        invokeReceiverAndWait(Intent.ACTION_POWER_CONNECTED)

        val started = shadowOf(app).nextStartedActivity
        assertNotNull("Expected StandbyActivity to launch in foreground", started)
        assertEquals(StandbyActivity::class.java.name, started.component?.className)
        assertEquals(DiagnosticOutcome.OK, ChargingDiagnostics.events.value.first().outcome)
    }

    @Test
    fun `minimized or closed app posts fallback notification instead of BAL launch`() = runBlocking {
        (app as NoxApplication).container.preferencesRepository.setActivationDelaySeconds(0)
        NoxAppLifecycle.mainStarted = false
        NoxAppLifecycle.standbyActive = false
        sendStickyBattery(BatteryManager.BATTERY_STATUS_CHARGING, BatteryManager.BATTERY_PLUGGED_WIRELESS, 60)

        invokeReceiverAndWait(Intent.ACTION_POWER_CONNECTED)

        assertNull("Should not attempt background startActivity", shadowOf(app).nextStartedActivity)
        val posted = nm.activeNotifications.firstOrNull { it.id == ChargingReceiver.NOTIFICATION_ID }
        assertNotNull("Expected fallback notification to be posted", posted)
        assertEquals(
            app.getString(R.string.notif_launch_body_wireless),
            posted!!.notification.extras.getString("android.text")
        )
        assertEquals(DiagnosticOutcome.FALLBACK, ChargingDiagnostics.events.value.first().outcome)
    }

    @Test
    fun `locked screen posts notification fallback even if mainStarted is true`() = runBlocking {
        (app as NoxApplication).container.preferencesRepository.setActivationDelaySeconds(0)
        NoxAppLifecycle.mainStarted = true
        val km = app.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        shadowOf(km).setKeyguardLocked(true)
        sendStickyBattery(BatteryManager.BATTERY_STATUS_CHARGING, BatteryManager.BATTERY_PLUGGED_AC, 41)

        invokeReceiverAndWait(Intent.ACTION_POWER_CONNECTED)

        assertNull("Should not blindly startActivity over locked screen from receiver", shadowOf(app).nextStartedActivity)
        val posted = nm.activeNotifications.firstOrNull { it.id == ChargingReceiver.NOTIFICATION_ID }
        assertNotNull(posted)
        assertEquals(DiagnosticOutcome.FALLBACK, ChargingDiagnostics.events.value.first().outcome)
    }

    @Test
    fun `power disconnected clears suppression, cancels notification, and broadcasts exit`() {
        NoxAppLifecycle.autoLaunchSuppressedForCurrentCharge = true
        ChargingReceiver.postStandbyNotificationFallback(app, isWireless = false)
        assertTrue(nm.activeNotifications.any { it.id == ChargingReceiver.NOTIFICATION_ID })

        invokeReceiverAndWait(Intent.ACTION_POWER_DISCONNECTED)

        assertFalse(NoxAppLifecycle.autoLaunchSuppressedForCurrentCharge)
        assertFalse(nm.activeNotifications.any { it.id == ChargingReceiver.NOTIFICATION_ID })
        val sentExit = shadowOf(app).broadcastIntents.any { it.action == ChargingReceiver.ACTION_EXIT_STANDBY }
        assertTrue("Expected ACTION_EXIT_STANDBY broadcast", sentExit)
    }

    @Test
    fun `muted notification channel or denied permission reports explicit error`() {
        shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val deniedResult = ChargingReceiver.postStandbyNotificationFallback(app, isWireless = false)
        assertFalse(deniedResult.first)
        assertTrue(deniedResult.second.contains("POST_NOTIFICATIONS"))

        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        nm.createNotificationChannel(
            NotificationChannel(ChargingReceiver.CHANNEL_ID, "Standby", NotificationManager.IMPORTANCE_NONE)
        )
        val mutedResult = ChargingReceiver.postStandbyNotificationFallback(app, isWireless = false)
        assertFalse(mutedResult.first)
        assertTrue(mutedResult.second.contains("muted"))
    }

    @Test
    fun `activity transition race keeps isForeground true when Standby starts before Main stops`() {
        NoxAppLifecycle.mainStarted = true
        NoxAppLifecycle.standbyActive = true
        NoxAppLifecycle.mainStarted = false
        assertTrue("isForeground must stay true while StandbyActivity is visible", NoxAppLifecycle.isForeground)
        NoxAppLifecycle.standbyActive = false
        assertFalse(NoxAppLifecycle.isForeground)
    }

    @Test
    fun `manifest registers DreamService and ChargingReceiver with minimal permissions`() {
        assertTrue(ChargingDiagnostics.inspectManifestReceiverEnabled(app))

        val pkgInfo = app.packageManager.getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS)
        val perms = pkgInfo.requestedPermissions?.toSet().orEmpty()
        listOf(
            "android.permission.USE_FULL_SCREEN_INTENT",
            "android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS",
            "android.permission.READ_EXTERNAL_STORAGE",
            "android.permission.WRITE_EXTERNAL_STORAGE",
            "android.permission.READ_MEDIA_IMAGES",
            "android.permission.READ_MEDIA_VIDEO",
            "android.permission.ACCESS_FINE_LOCATION",
            "android.permission.ACCESS_BACKGROUND_LOCATION",
            "android.permission.BIND_ACCESSIBILITY_SERVICE"
        ).forEach { forbidden ->
            assertFalse("Forbidden/unnecessary permission present: $forbidden", perms.contains(forbidden))
        }
        assertTrue(perms.contains("android.permission.FOREGROUND_SERVICE"))
        assertTrue(perms.contains("android.permission.FOREGROUND_SERVICE_SPECIAL_USE"))
        assertTrue(perms.contains("android.permission.SYSTEM_ALERT_WINDOW"))

        // Verify ChargingMonitorService manifest registration (exported=false, stopWithTask=false, specialUse)
        val svcInfo = app.packageManager.getServiceInfo(
            ComponentName(app, ChargingMonitorService::class.java),
            PackageManager.ComponentInfoFlags.of(PackageManager.GET_META_DATA.toLong())
        )
        assertFalse("ChargingMonitorService must not be exported", svcInfo.exported)
        assertEquals(
            "ChargingMonitorService must use stopWithTask=false",
            0,
            svcInfo.flags and ServiceInfo.FLAG_STOP_WITH_TASK
        )
        assertEquals(
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            svcInfo.foregroundServiceType
        )

        // Verify DreamService settings detection
        Settings.Secure.putString(
            app.contentResolver,
            "screensaver_components",
            "${app.packageName}/${NoxDreamService::class.java.name}"
        )
        Settings.Secure.putInt(app.contentResolver, "screensaver_enabled", 1)
        Settings.Secure.putInt(app.contentResolver, "screensaver_activate_on_sleep", 1)
        val status = ChargingDiagnostics.inspectDreamStatus(app)
        assertTrue(status.isNoxSelected)
        assertEquals(true, status.screensaverEnabled)
        assertEquals(true, status.activateOnSleep)
        assertTrue(status.manifestRegistered)
        assertTrue(status.permissionProtected)
        assertTrue(status.fullyReady)
    }

    @Test
    fun `application startup registers centralized BatteryMonitor independently of Activity`() {
        val noxApp = app as? NoxApplication
        assertNotNull("Test application should be NoxApplication", noxApp)
        assertTrue(
            "BatteryMonitor should be registered in NoxApplication.onCreate()",
            noxApp!!.container.batteryMonitor.isRegistered
        )
        // Re-check refreshNow works cleanly
        sendStickyBattery(BatteryManager.BATTERY_STATUS_FULL, BatteryManager.BATTERY_PLUGGED_AC, 100)
        val state = noxApp.container.batteryMonitor.refreshNow()
        assertTrue("Full battery while plugged in must remain charging/plugged", state.isCharging)
        assertTrue(state.isPlugged)
        assertTrue(state.isFull)
        assertEquals("AC", state.chargeSource)
        assertEquals(100, state.level)
    }

    @Test(timeout = 10_000L)
    fun `battery changed edge transitions handle disconnect, reconnect, and dock charging`() = runBlocking {
        val monitor = BatteryMonitor(app)
        sendStickyBattery(BatteryManager.BATTERY_STATUS_DISCHARGING, 0, 50)
        monitor.start()
        try {
            val dockConnected = async(start = CoroutineStart.UNDISPATCHED) {
                withTimeout(3_000L) { monitor.powerEvents.first() }
            }
            sendStickyBattery(BatteryManager.BATTERY_STATUS_CHARGING, BatteryManager.BATTERY_PLUGGED_DOCK, 50)
            shadowOf(app.mainLooper).idle()
            val evt1 = dockConnected.await()
            assertTrue(evt1 is PowerEvent.Connected)
            assertEquals("DOCK", monitor.state.value.chargeSource)

            // User manually exits Standby while docked
            NoxAppLifecycle.autoLaunchSuppressedForCurrentCharge = true

            val disconnected = async(start = CoroutineStart.UNDISPATCHED) {
                withTimeout(3_000L) { monitor.powerEvents.first() }
            }
            sendStickyBattery(BatteryManager.BATTERY_STATUS_DISCHARGING, 0, 51)
            shadowOf(app.mainLooper).idle()
            val evt2 = disconnected.await()
            assertTrue(evt2 is PowerEvent.Disconnected)
            assertFalse(NoxAppLifecycle.autoLaunchSuppressedForCurrentCharge)

            // Reconnect via wireless pad
            val reconnected = async(start = CoroutineStart.UNDISPATCHED) {
                withTimeout(3_000L) { monitor.powerEvents.first() }
            }
            sendStickyBattery(BatteryManager.BATTERY_STATUS_CHARGING, BatteryManager.BATTERY_PLUGGED_WIRELESS, 51)
            shadowOf(app.mainLooper).idle()
            val evt3 = reconnected.await()
            assertTrue(evt3 is PowerEvent.Connected)
            assertTrue(monitor.state.value.isWireless)
        } finally {
            monitor.stop()
        }
    }

    @Test
    fun `standby launch debounce prevents duplicate launches`() {
        assertTrue(NoxAppLifecycle.tryAcquireStandbyLaunchSlot(1_000L))
        assertFalse("Second launch inside debounce window must be blocked", NoxAppLifecycle.tryAcquireStandbyLaunchSlot(1_200L))
        NoxAppLifecycle.markStandbyStarted()
        assertFalse("Launch while Standby active must be blocked", NoxAppLifecycle.tryAcquireStandbyLaunchSlot(5_000L))
        NoxAppLifecycle.markStandbyStopped()
        assertTrue("Launch after Standby stops must succeed", NoxAppLifecycle.tryAcquireStandbyLaunchSlot(6_000L))
    }

    @Test
    fun `monitor service builds silent notification with Stop action and survives task removal`() = runBlocking {
        val noxApp = app as NoxApplication
        noxApp.container.preferencesRepository.setStandbyEnabled(true)
        noxApp.container.preferencesRepository.setLaunchOnCharging(true)
        noxApp.container.preferencesRepository.setBackgroundMonitorEnabled(true)

        ChargingMonitorService.ensureMonitorChannel(app)
        val channel = nm.getNotificationChannel(ChargingMonitorService.MONITOR_CHANNEL_ID)
        assertNotNull(channel)
        assertEquals(NotificationManager.IMPORTANCE_LOW, channel.importance)

        val notif = ChargingMonitorService.buildNotification(app)
        assertNotNull(notif.actions)
        assertTrue(notif.actions.any { it.title.toString() == app.getString(R.string.action_stop) })

        val controller = Robolectric.buildService(ChargingMonitorService::class.java).create()
        val service = controller.get()
        try {
            val startResult = service.onStartCommand(
                Intent(app, ChargingMonitorService::class.java).apply {
                    action = ChargingMonitorService.ACTION_START_MONITOR
                },
                0,
                1
            )
            assertEquals(Service.START_STICKY, startResult)
            assertTrue(ChargingMonitorService.isRunning)

            // Duplicate start stays idempotent
            val dupResult = service.onStartCommand(
                Intent(app, ChargingMonitorService::class.java).apply {
                    action = ChargingMonitorService.ACTION_START_MONITOR
                },
                0,
                2
            )
            assertEquals(Service.START_STICKY, dupResult)
            assertTrue(ChargingMonitorService.isRunning)

            // Recent Apps removal keeps service alive
            service.onTaskRemoved(Intent(app, MainActivity::class.java))
            assertTrue(ChargingMonitorService.isRunning)

            // Stop action shuts service down cleanly
            val stopResult = service.onStartCommand(
                Intent(app, ChargingMonitorService::class.java).apply {
                    action = ChargingMonitorService.ACTION_STOP_MONITOR
                },
                0,
                3
            )
            assertEquals(Service.START_NOT_STICKY, stopResult)
            assertFalse(ChargingMonitorService.isRunning)
        } finally {
            controller.destroy()
            noxApp.container.preferencesRepository.setBackgroundMonitorEnabled(false)
        }
    }

    @Test
    fun `optional overlay BAL launches directly only when enabled and granted`() {
        NoxAppLifecycle.mainStarted = false
        NoxAppLifecycle.standbyActive = false
        val km = app.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        shadowOf(km).setKeyguardLocked(true)

        // 1. Default OFF (even if overlay permission is granted) -> notification fallback
        ShadowSettings.setCanDrawOverlays(true)
        ChargingReceiver.handlePowerConnectedEvent(
            context = app,
            prefs = NoxPreferences(standbyEnabled = true, launchOnCharging = true, advancedBackgroundLaunch = false),
            source = "AC",
            isWireless = false,
            origin = "MONITOR_SVC"
        )
        assertNull(shadowOf(app).nextStartedActivity)
        assertNotNull(nm.activeNotifications.firstOrNull { it.id == ChargingReceiver.NOTIFICATION_ID })

        // 2. Enabled ON but permission denied -> notification fallback
        nm.cancelAll()
        ShadowSettings.setCanDrawOverlays(false)
        ChargingReceiver.handlePowerConnectedEvent(
            context = app,
            prefs = NoxPreferences(standbyEnabled = true, launchOnCharging = true, advancedBackgroundLaunch = true),
            source = "AC",
            isWireless = false,
            origin = "MONITOR_SVC"
        )
        assertNull(shadowOf(app).nextStartedActivity)
        assertNotNull(nm.activeNotifications.firstOrNull { it.id == ChargingReceiver.NOTIFICATION_ID })

        // 3. Enabled ON AND permission granted -> direct StandbyActivity launch (secure lock respected)
        nm.cancelAll()
        ShadowSettings.setCanDrawOverlays(true)
        ChargingReceiver.handlePowerConnectedEvent(
            context = app,
            prefs = NoxPreferences(standbyEnabled = true, launchOnCharging = true, advancedBackgroundLaunch = true),
            source = "WIRELESS",
            isWireless = true,
            origin = "MONITOR_SVC"
        )
        val started = shadowOf(app).nextStartedActivity
        assertNotNull("Expected direct launch when overlay BAL is opted-in and granted", started)
        assertEquals(StandbyActivity::class.java.name, started.component?.className)
        assertEquals(DiagnosticOutcome.OK, ChargingDiagnostics.events.value.first().outcome)
    }

    @Test
    fun `default activation delay is 15 seconds and supports all options`() {
        assertEquals(15, NoxPreferences().activationDelaySeconds)
        assertEquals(
            listOf(0, 5, 10, 15, 30, 60),
            ActivationDelayOption.entries.map { it.seconds }
        )
        assertEquals(ActivationDelayOption.SEC_15, ActivationDelayOption.fromSeconds(999))
        assertEquals(ActivationDelayOption.INSTANT, ActivationDelayOption.fromSeconds(0))
        assertEquals(ActivationDelayOption.SEC_60, ActivationDelayOption.fromSeconds(60))
    }

    @Test
    fun `activation delay waits 15s, cancels on disconnect, restarts on reconnect, and deduplicates`() {
        NoxAppLifecycle.mainStarted = true
        val defaultPrefs = NoxPreferences(standbyEnabled = true, launchOnCharging = true)
        assertEquals(15, defaultPrefs.activationDelaySeconds)
        sendStickyBattery(BatteryManager.BATTERY_STATUS_CHARGING, BatteryManager.BATTERY_PLUGGED_AC, 64)

        // First trigger schedules 15s countdown; duplicate triggers from other sources do not reset or duplicate
        StandbyActivationScheduler.scheduleOrExecute(app, defaultPrefs, "AC", isWireless = false, origin = "FOREGROUND")
        assertTrue(StandbyActivationScheduler.pending.value.isPending)
        val initialTrigger = StandbyActivationScheduler.pending.value.triggerElapsedRealtime
        assertNull("Standby must not launch immediately with 15s delay", shadowOf(app).nextStartedActivity)

        shadowOf(app.mainLooper).idleFor(Duration.ofSeconds(5))
        assertTrue(StandbyActivationScheduler.pending.value.isPending)
        assertEquals(10, StandbyActivationScheduler.pending.value.remainingSeconds)
        assertNull("Standby must not launch after only 5s", shadowOf(app).nextStartedActivity)

        // Duplicate call from MONITOR_SVC must keep original trigger timestamp
        StandbyActivationScheduler.scheduleOrExecute(app, defaultPrefs, "AC", isWireless = false, origin = "MONITOR_SVC")
        assertEquals(initialTrigger, StandbyActivationScheduler.pending.value.triggerElapsedRealtime)

        // Disconnect before 15s cancels pending activation
        sendStickyBattery(BatteryManager.BATTERY_STATUS_DISCHARGING, 0, 64)
        StandbyActivationScheduler.cancel(app, "POWER_DISCONNECTED")
        assertFalse(StandbyActivationScheduler.pending.value.isPending)

        // Advance past original trigger -> nothing launches
        shadowOf(app.mainLooper).idleFor(Duration.ofSeconds(15))
        assertNull("Cancelled countdown must not launch Standby", shadowOf(app).nextStartedActivity)

        // Reconnect restarts a fresh 15s countdown
        sendStickyBattery(BatteryManager.BATTERY_STATUS_CHARGING, BatteryManager.BATTERY_PLUGGED_WIRELESS, 65)
        StandbyActivationScheduler.scheduleOrExecute(app, defaultPrefs, "WIRELESS", isWireless = true, origin = "MONITOR_SVC")
        assertTrue(StandbyActivationScheduler.pending.value.isPending)
        assertEquals(15, StandbyActivationScheduler.pending.value.remainingSeconds)

        // After 10s, still pending
        shadowOf(app.mainLooper).idleFor(Duration.ofSeconds(10))
        assertTrue(StandbyActivationScheduler.pending.value.isPending)
        assertNull("Must not launch before fresh 15s delay completes", shadowOf(app).nextStartedActivity)

        // After full 15s, countdown completes and Standby launches once
        shadowOf(app.mainLooper).idleFor(Duration.ofSeconds(6))
        val deadline = System.currentTimeMillis() + 2_000L
        while (shadowOf(app).peekNextStartedActivity() == null && System.currentTimeMillis() < deadline) {
            Thread.sleep(25L)
            shadowOf(app.mainLooper).idle()
        }
        assertFalse(StandbyActivationScheduler.pending.value.isPending)
        val launched = shadowOf(app).nextStartedActivity
        assertNotNull("Expected StandbyActivity launch after 15s delay", launched)
        assertEquals(StandbyActivity::class.java.name, launched.component?.className)
        assertNull("No duplicate Standby launch should occur", shadowOf(app).nextStartedActivity)
    }

    @Test
    fun `background and locked-screen activation wait full delay before posting fallback notification`() {
        NoxAppLifecycle.mainStarted = false
        val km = app.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        shadowOf(km).setKeyguardLocked(true)
        val prefs = NoxPreferences(standbyEnabled = true, launchOnCharging = true, activationDelaySeconds = 15)
        sendStickyBattery(BatteryManager.BATTERY_STATUS_CHARGING, BatteryManager.BATTERY_PLUGGED_AC, 45)

        StandbyActivationScheduler.scheduleOrExecute(app, prefs, "AC", isWireless = false, origin = "MANIFEST_RX")
        assertTrue(StandbyActivationScheduler.pending.value.isPending)
        assertNull(nm.activeNotifications.firstOrNull { it.id == ChargingReceiver.NOTIFICATION_ID })

        shadowOf(app.mainLooper).idleFor(Duration.ofSeconds(14))
        assertTrue(StandbyActivationScheduler.pending.value.isPending)
        assertNull(nm.activeNotifications.firstOrNull { it.id == ChargingReceiver.NOTIFICATION_ID })

        shadowOf(app.mainLooper).idleFor(Duration.ofSeconds(2))
        val deadline = System.currentTimeMillis() + 2_000L
        while (nm.activeNotifications.none { it.id == ChargingReceiver.NOTIFICATION_ID } && System.currentTimeMillis() < deadline) {
            Thread.sleep(25L)
            shadowOf(app.mainLooper).idle()
        }
        assertNotNull(
            "Expected fallback notification only after 15s delay elapsed",
            nm.activeNotifications.firstOrNull { it.id == ChargingReceiver.NOTIFICATION_ID }
        )
    }

    @Test
    fun `per-clock widget configurations persist independently across restarts and migrate legacy json`() = runBlocking {
        val repo = (app as NoxApplication).container.preferencesRepository
        repo.resetLayoutToDefault()
        repo.migrateSharedWidgetsIfNeeded()

        // Edit Dot Matrix: hide first widget, reposition and recolor
        val dotEdited = listOf(
            com.example.model.WidgetInstance(
                id = "w_dot_text",
                typeId = com.example.model.WidgetType.CUSTOM_TEXT.id,
                order = 0,
                scale = 1.25f,
                colorHex = "#FF3030",
                visible = false,
                offsetX = 12f,
                offsetY = -8f,
                customText = "DOT ONLY"
            )
        )
        repo.saveWidgets(com.example.model.ClockStyle.NOTHING_DOT_MATRIX, dotEdited)

        // Add custom widget to Veiled Oracle
        val oracleEdited = listOf(
            com.example.model.WidgetInstance(
                id = "w_oracle_day",
                typeId = com.example.model.WidgetType.DAY_NAME.id,
                order = 0,
                colorHex = "#54DB87"
            )
        )
        repo.saveWidgets(com.example.model.ClockStyle.VEILED_ORACLE, oracleEdited)

        val persisted = repo.preferencesFlow.first()
        assertEquals(19, persisted.clockWidgetOverrides.size)
        val dotSaved = persisted.clockWidgetOverrides[com.example.model.ClockStyle.NOTHING_DOT_MATRIX.id]!!
        assertEquals(1, dotSaved.size)
        assertFalse(dotSaved.first().visible)
        assertEquals(12f, dotSaved.first().offsetX, 0.01f)
        assertEquals(-8f, dotSaved.first().offsetY, 0.01f)
        assertEquals("#FF3030", dotSaved.first().colorHex)

        // Minimal Digital remains untouched with its unique default 3 widgets (Date, Battery, Weather)
        val minimalSaved = persisted.clockWidgetOverrides[com.example.model.ClockStyle.MINIMAL_DIGITAL.id]!!
        assertEquals(
            listOf(
                com.example.model.WidgetType.DATE.id,
                com.example.model.WidgetType.BATTERY.id,
                com.example.model.WidgetType.WEATHER.id
            ),
            minimalSaved.map { it.typeId }
        )

        // Radar Sweep keeps its distinct 2-widget default (Date, Battery)
        val radarSaved = persisted.clockWidgetOverrides[com.example.model.ClockStyle.RADAR_SWEEP.id]!!
        assertEquals(
            listOf(com.example.model.WidgetType.DATE.id, com.example.model.WidgetType.BATTERY.id),
            radarSaved.map { it.typeId }
        )

        // Veiled Oracle keeps its custom widget while Avendisk stays empty (time-only)
        assertEquals(1, persisted.clockWidgetOverrides[com.example.model.ClockStyle.VEILED_ORACLE.id]!!.size)
        assertTrue(persisted.clockWidgetOverrides[com.example.model.ClockStyle.AVENDISK.id]!!.isEmpty())

        // Resetting ONLY Dot Matrix restores its default 4 widgets without affecting Veiled Oracle
        repo.resetWidgetsForClock(com.example.model.ClockStyle.NOTHING_DOT_MATRIX)
        val afterReset = repo.preferencesFlow.first()
        assertEquals(
            com.example.model.DefaultWidgets.forClock(com.example.model.ClockStyle.NOTHING_DOT_MATRIX),
            afterReset.clockWidgetOverrides[com.example.model.ClockStyle.NOTHING_DOT_MATRIX.id]
        )
        assertEquals(1, afterReset.clockWidgetOverrides[com.example.model.ClockStyle.VEILED_ORACLE.id]!!.size)
        assertEquals(3, afterReset.clockWidgetOverrides[com.example.model.ClockStyle.MINIMAL_DIGITAL.id]!!.size)

        // Legacy JSON missing visible/offsetX/offsetY decodes cleanly with defaults
        val legacyJson = """[{"id":"w_old","typeId":"date","order":0,"colorHex":"#FFFFFF"}]"""
        val decoded = repo.decodeWidgets(legacyJson)
        assertEquals(1, decoded.size)
        assertTrue(decoded.first().visible)
        assertEquals(0f, decoded.first().offsetX, 0.01f)
        assertEquals(0f, decoded.first().offsetY, 0.01f)
    }

    @Test
    fun `swipe gesture tutorial defaults to uncompleted and persists permanently`() = runBlocking {
        val repo = (app as NoxApplication).container.preferencesRepository
        assertFalse(repo.preferencesFlow.first().hasCompletedSwipeTutorial)
        repo.setSwipeTutorialCompleted(true)
        assertTrue(repo.preferencesFlow.first().hasCompletedSwipeTutorial)
        // Resetting layout must never re-enable the first-time swipe tutorial
        repo.resetLayoutToDefault()
        assertTrue(repo.preferencesFlow.first().hasCompletedSwipeTutorial)
    }
}
