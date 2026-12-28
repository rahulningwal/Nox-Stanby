package com.example.system

import com.example.model.NoxPreferences
import java.time.LocalTime

object NightModeScheduleHelper {
    fun isWithinSchedule(
        now: LocalTime,
        startHour: Int,
        startMinute: Int,
        endHour: Int,
        endMinute: Int
    ): Boolean {
        val nowMinutes = now.hour * 60 + now.minute
        val startMinutes = startHour * 60 + startMinute
        val endMinutes = endHour * 60 + endMinute
        if (startMinutes == endMinutes) return false
        return if (startMinutes < endMinutes) {
            nowMinutes in startMinutes until endMinutes
        } else {
            // Wraps past midnight (e.g., 22:00 to 07:00)
            nowMinutes >= startMinutes || nowMinutes < endMinutes
        }
    }

    fun isNightModeActive(
        prefs: NoxPreferences,
        now: LocalTime = LocalTime.now(),
        ambientLux: Float? = null
    ): Boolean {
        if (prefs.nightModeEnabled) return true
        if (prefs.nightModeAmbientAuto && ambientLux != null && ambientLux <= prefs.nightModeAmbientThresholdLux) {
            return true
        }
        if (prefs.nightModeScheduled && isWithinSchedule(
                now = now,
                startHour = prefs.nightModeStartHour,
                startMinute = prefs.nightModeStartMinute,
                endHour = prefs.nightModeEndHour,
                endMinute = prefs.nightModeEndMinute
            )
        ) {
            return true
        }
        return false
    }
}
