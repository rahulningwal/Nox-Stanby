package com.example.ui.components

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

val LocalNoxHapticsEnabled = compositionLocalOf { true }

class NoxHaptics(
    private val view: View,
    private val enabled: Boolean
) {
    /** Crisp subtle tick for chips, pills, tabs, switches, and swipes. */
    fun tap() {
        if (enabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    /** Soft tactile press for buttons and interactive rows. */
    fun click() {
        if (enabled) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
    }

    /** Firmer confirmation for launching Standby or starting a drag reorder. */
    fun confirm() {
        if (enabled) view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }

    /**
     * Gentle, noticeable soft haptic pulse for clock face switches in Standby mode.
     * Uses predefined EFFECT_TICK on API 29+ (smooth on Nothing/Pixel/modern linear motors)
     * with low-amplitude one-shot on API 26-28 and view haptic fallback.
     */
    fun softClockSwitch() {
        if (!enabled) return
        val fired = try {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                view.context.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                view.context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator != null && vibrator.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
                } else {
                    vibrator.vibrate(VibrationEffect.createOneShot(18L, 72))
                }
                true
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }
        if (!fired) {
            view.performHapticFeedback(
                HapticFeedbackConstants.CLOCK_TICK,
                HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING
            )
        }
    }
}

@Composable
fun rememberNoxHaptics(): NoxHaptics {
    val view = LocalView.current
    val enabled = LocalNoxHapticsEnabled.current
    return remember(view, enabled) { NoxHaptics(view, enabled) }
}
