package com.example.system

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

data class UpcomingCalendarEvent(
    val id: Long,
    val title: String,
    val startTimeFormatted: String,
    val isAllDay: Boolean
)

object CalendarMonitor {
    fun hasPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
            PackageManager.PERMISSION_GRANTED

    fun loadUpcomingEvents(context: Context, is24Hour: Boolean, limit: Int = 3): List<UpcomingCalendarEvent> {
        if (!hasPermission(context)) return emptyList()
        val now = System.currentTimeMillis()
        val end = now + 7L * 24L * 60L * 60L * 1000L
        val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(builder, now)
        ContentUris.appendId(builder, end)

        val projection = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.ALL_DAY
        )

        val events = mutableListOf<UpcomingCalendarEvent>()
        try {
            context.contentResolver.query(
                builder.build(),
                projection,
                null,
                null,
                "${CalendarContract.Instances.BEGIN} ASC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.EVENT_ID)
                val titleIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.TITLE)
                val beginIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.BEGIN)
                val allDayIdx = cursor.getColumnIndexOrThrow(CalendarContract.Instances.ALL_DAY)
                val formatter = DateTimeFormatter.ofPattern(
                    if (is24Hour) "EEE HH:mm" else "EEE h:mm a",
                    Locale.getDefault()
                )
                while (cursor.moveToNext() && events.size < limit) {
                    val id = cursor.getLong(idIdx)
                    val title = cursor.getString(titleIdx)?.trim().takeUnless { it.isNullOrEmpty() } ?: "Untitled Event"
                    val begin = cursor.getLong(beginIdx)
                    val allDay = cursor.getInt(allDayIdx) == 1
                    val zone = if (allDay) ZoneOffset.UTC else ZoneId.systemDefault()
                    val ldt = LocalDateTime.ofInstant(Instant.ofEpochMilli(begin), zone)
                    val timeLabel = if (allDay) {
                        ldt.format(DateTimeFormatter.ofPattern("EEE dd MMM", Locale.getDefault())).uppercase()
                    } else {
                        ldt.format(formatter).uppercase()
                    }
                    events.add(UpcomingCalendarEvent(id, title, timeLabel, allDay))
                }
            }
        } catch (_: SecurityException) {
            return emptyList()
        } catch (_: Exception) {
            return emptyList()
        }
        return events
    }
}
