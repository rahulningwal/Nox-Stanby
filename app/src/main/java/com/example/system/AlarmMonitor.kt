package com.example.system

import android.app.AlarmManager
import android.content.Context
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class NextAlarmInfo(
    val hasAlarm: Boolean,
    val formattedTime: String,
    val remainingText: String,
    val triggerTimeMillis: Long = 0L
)

object AlarmMonitor {
    fun getNextAlarm(context: Context, is24Hour: Boolean): NextAlarmInfo {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        val next = try {
            alarmManager?.nextAlarmClock
        } catch (_: SecurityException) {
            null
        }
        val trigger = next?.triggerTime ?: 0L
        if (trigger <= 0L) {
            return NextAlarmInfo(
                hasAlarm = false,
                formattedTime = "NO ALARM",
                remainingText = "NONE SET"
            )
        }
        val now = System.currentTimeMillis()
        val diffMillis = (trigger - now).coerceAtLeast(0L)
        val totalMinutes = diffMillis / 60_000L
        val days = totalMinutes / (60 * 24)
        val hours = (totalMinutes % (60 * 24)) / 60
        val minutes = totalMinutes % 60

        val remaining = when {
            days > 0 -> "IN ${days}D ${hours}H"
            hours > 0 -> "IN ${hours}H ${minutes}M"
            minutes > 0 -> "IN ${minutes}M"
            else -> "SOON"
        }

        val ldt = LocalDateTime.ofInstant(Instant.ofEpochMilli(trigger), ZoneId.systemDefault())
        val pattern = if (is24Hour) "HH:mm" else "h:mm a"
        val formatted = ldt.format(DateTimeFormatter.ofPattern(pattern, Locale.getDefault())).uppercase()

        return NextAlarmInfo(
            hasAlarm = true,
            formattedTime = formatted,
            remainingText = remaining,
            triggerTimeMillis = trigger
        )
    }
}
