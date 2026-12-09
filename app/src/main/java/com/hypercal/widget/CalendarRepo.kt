package com.hypercal.widget

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.database.Cursor
import android.provider.CalendarContract
import java.util.Calendar
import java.util.TimeZone

data class CalInfo(val id: Long, val name: String, val account: String, val color: Int, val visible: Boolean)

/** Lee el proveedor de calendario de Android, el mismo que usa el Calendario de Xiaomi. */
object CalendarRepo {

    private const val DAY_MS = 24L * 60 * 60 * 1000
    private const val OPAQUE = -0x1000000

    fun hasPermission(ctx: Context): Boolean =
        ctx.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    /** Todos los calendarios, incluidos los ocultos. */
    fun calendars(ctx: Context): List<CalInfo> {
        if (!hasPermission(ctx)) return emptyList()
        val out = ArrayList<CalInfo>()
        try {
            ctx.contentResolver.query(
                CalendarContract.Calendars.CONTENT_URI,
                arrayOf("_id", "calendar_displayName", "account_name", "calendar_color", "visible"),
                null, null, "account_name ASC",
            )?.use { c ->
                while (c.moveToNext()) {
                    out += CalInfo(
                        id = c.getLong(0),
                        name = c.getString(1) ?: "Calendario",
                        account = c.getString(2) ?: "",
                        color = int(c, 3, 0xFF3482FF.toInt()) or OPAQUE,
                        visible = int(c, 4, 1) != 0,
                    )
                }
            }
        } catch (_: Exception) {
        }
        return out
    }

    fun events(ctx: Context, start: Long, end: Long, prefs: Prefs): List<CalEvent> {
        if (!hasPermission(ctx)) return emptyList()
        val out = ArrayList<CalEvent>()
        val projection = arrayOf(
            "event_id", "title", "begin", "end", "allDay",
            "displayColor", "eventLocation", "calendar_id", "visible", "selfAttendeeStatus",
        )
        val includeAllDay = prefs.showAllDay
        try {
            CalendarContract.Instances.query(ctx.contentResolver, projection, start - DAY_MS, end + DAY_MS)
                ?.use { c ->
                    while (c.moveToNext()) {
                        if (!prefs.calendarEnabled(c.getLong(7), int(c, 8, 1) != 0)) continue
                        if (int(c, 9, 0) == 2) continue // invitación rechazada
                        val allDay = int(c, 4, 0) == 1
                        if (allDay && !includeAllDay) continue

                        val rawBegin = c.getLong(2)
                        val rawEnd = c.getLong(3)
                        val b = if (allDay) utcToLocalMidnight(rawBegin) else rawBegin
                        var e = if (allDay) utcToLocalMidnight(rawEnd) else rawEnd
                        if (e < b) e = b
                        val overlaps = if (e == b) b in start until end else (e > start && b < end)
                        if (!overlaps) continue

                        out += CalEvent(
                            id = c.getLong(0),
                            title = c.getString(1)?.takeIf { it.isNotBlank() } ?: "(Sin título)",
                            begin = b,
                            end = e,
                            rawBegin = rawBegin,
                            rawEnd = rawEnd,
                            allDay = allDay,
                            color = int(c, 5, 0xFF3482FF.toInt()) or OPAQUE,
                            location = c.getString(6)?.takeIf { it.isNotBlank() },
                        )
                    }
                }
        } catch (_: Exception) {
        }
        return out
    }

    private fun int(c: Cursor, idx: Int, def: Int): Int = if (c.isNull(idx)) def else c.getInt(idx)

    fun utcToLocalMidnight(t: Long): Long {
        val u = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = t }
        val l = Calendar.getInstance()
        l.clear()
        l.set(u.get(Calendar.YEAR), u.get(Calendar.MONTH), u.get(Calendar.DAY_OF_MONTH), 0, 0, 0)
        return l.timeInMillis
    }

    fun dayStart(t: Long): Long {
        val c = Calendar.getInstance().apply { timeInMillis = t }
        c.set(Calendar.HOUR_OF_DAY, 0)
        c.set(Calendar.MINUTE, 0)
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        return c.timeInMillis
    }

    fun addDays(t: Long, days: Int): Long {
        val c = Calendar.getInstance().apply { timeInMillis = t }
        c.add(Calendar.DAY_OF_MONTH, days)
        return c.timeInMillis
    }
}
