package com.example.system

import android.app.KeyguardManager
import android.content.Context
import android.os.PowerManager

/**
 * Thread-safe in-process lifecycle tracker preventing MainActivity/StandbyActivity
 * transition races, duplicate launches, and infinite relaunch loops after manual exit while charging.
 */
object NoxAppLifecycle {
    private const val LAUNCH_DEBOUNCE_MS = 1_500L

    @Volatile
    var mainStarted: Boolean = false

    @Volatile
    var standbyActive: Boolean = false

    @Volatile
    var dreamActive: Boolean = false

    @Volatile
    var autoLaunchSuppressedForCurrentCharge: Boolean = false

    @Volatile
    private var standbyLaunchInFlight: Boolean = false

    @Volatile
    private var lastStandbyLaunchAttemptAt: Long = 0L

    val isForeground: Boolean
        get() = mainStarted || standbyActive

    @Synchronized
    fun tryAcquireStandbyLaunchSlot(nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (standbyActive || dreamActive) return false
        if (standbyLaunchInFlight && (nowMillis - lastStandbyLaunchAttemptAt) < LAUNCH_DEBOUNCE_MS) {
            return false
        }
        standbyLaunchInFlight = true
        lastStandbyLaunchAttemptAt = nowMillis
        return true
    }

    @Synchronized
    fun markStandbyStarted() {
        standbyActive = true
        standbyLaunchInFlight = false
    }

    @Synchronized
    fun markStandbyStopped() {
        standbyActive = false
        standbyLaunchInFlight = false
    }

    @Synchronized
    fun clearLaunchInFlight() {
        standbyLaunchInFlight = false
    }

    fun isScreenInteractiveAndUnlocked(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val interactive = pm?.isInteractive ?: true
        val locked = km?.isKeyguardLocked ?: false
        return interactive && !locked
    }

    @Synchronized
    fun resetForTesting() {
        mainStarted = false
        standbyActive = false
        dreamActive = false
        autoLaunchSuppressedForCurrentCharge = false
        standbyLaunchInFlight = false
        lastStandbyLaunchAttemptAt = 0L
    }
}
