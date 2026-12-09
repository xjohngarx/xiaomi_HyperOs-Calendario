package com.hypercal.widget

import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.Calendar
import java.util.Date
import java.util.Locale

// Este archivo no usa clases de Android: así se puede probar y previsualizar fuera del móvil.

object Styles {
    const val DAY = "day"
    const val AGENDA = "week_agenda"
    const val DAYS = "week_days"
    const val COMPACT = "week_compact"
}

data class CalEvent(
    val id: Long,
    val title: String,
    val begin: Long,
    val end: Long,
    val rawBegin: Long,
    val rawEnd: Long,
    val allDay: Boolean,
    val color: Int,
    val location: String?,
)

/** Algo que se pinta como fila: un evento o un festivo. */
data class WItem(
    val eventId: Long,
    val title: String,
    val begin: Long,
    val end: Long,
    val rawBegin: Long,
    val rawEnd: Long,
    val allDay: Boolean,
    /** null = color secundario (celebraciones que no son festivo). */
    val color: Int?,
    val holiday: Boolean,
    val dayOff: Boolean,
    val location: String?,
    val dayKey: Long = 0,
    val dayLabel: String = "",
    val dayLabelLong: String = "",
    val beginLabel: String = "",
    val endLabel: String? = null,
)

data class WDay(
    val start: Long,
    val dayOfMonth: Int,
    val letter: String,
    val isToday: Boolean,
    val isPast: Boolean,
    val holidayOff: Boolean,
    val hasEvents: Boolean,
)

data class WSettings(
    val showPast: Boolean,
    val showHolidays: Boolean,
    val madridCapital: Boolean,
    val showSanto: Boolean,
    val showLocation: Boolean,
    val rollingWeek: Boolean,
    val is24h: Boolean,
    val dayTodayOnly: Boolean = true,
)

class WModel(
    val permission: Boolean,
    val now: Long,
    val today: Long,
    val weekdayName: String,
    val dayOfMonth: Int,
    val monthName: String,
    val weekNumber: Int,
    val weekRangeLabel: String,
    val headerHoliday: Holiday?,
    val santo: String?,
    val week: List<WDay>,
    /** Hoy y los próximos días (vista diaria). */
    val dayItems: List<WItem>,
    /** Lo que queda de la semana (vistas semanales). */
    val weekItems: List<WItem>,
    val weekEventCount: Int,
    val showLocation: Boolean,
    val showHolidays: Boolean,
    val dayTodayOnly: Boolean,
)

object ModelBuilder {

    private val ES = Locale("es", "ES")
    private const val LOOKAHEAD_DAYS = 8

    fun weekStart(today: Long, rolling: Boolean): Long {
        if (rolling) return today
        val c = Calendar.getInstance(ES).apply { timeInMillis = today }
        while (c.get(Calendar.DAY_OF_WEEK) != c.firstDayOfWeek) c.add(Calendar.DAY_OF_MONTH, -1)
        return c.timeInMillis
    }

    /** Rango que hay que pedir al calendario. */
    fun fetchRange(now: Long, rolling: Boolean): Pair<Long, Long> {
        val today = dayStart(now)
        val ws = weekStart(today, rolling)
        val we = addDays(ws, 7)
        return minOf(ws, today) to maxOf(we, addDays(today, LOOKAHEAD_DAYS))
    }

    fun build(now: Long, events: List<CalEvent>, s: WSettings, permission: Boolean): WModel {
        val today = dayStart(now)
        val tomorrow = addDays(today, 1)
        val ws = weekStart(today, s.rollingWeek)
        val we = addDays(ws, 7)
        val (rangeStart, rangeEnd) = fetchRange(now, s.rollingWeek)
        val todayDate = toDate(today)

        val tf = SimpleDateFormat(if (s.is24h) "HH:mm" else "h:mm a", ES)
        val dShort = SimpleDateFormat("EEE d", ES)
        val dLong = SimpleDateFormat("EEEE d", ES)

        fun dayLabel(day: Long, long: Boolean) = when (day) {
            today -> "Hoy"
            tomorrow -> "Mañana"
            else -> cap(clean((if (long) dLong else dShort).format(Date(day))))
        }

        // Base: eventos + festivos
        val base = ArrayList<WItem>()
        for (e in events) {
            base += WItem(
                eventId = e.id, title = e.title, begin = e.begin, end = e.end,
                rawBegin = e.rawBegin, rawEnd = e.rawEnd, allDay = e.allDay, color = e.color,
                holiday = false, dayOff = false, location = e.location,
            )
        }
        val holidayDays = HashMap<Long, Holiday>()
        var d = rangeStart
        while (d < rangeEnd) {
            val h = Holidays.get(toDate(d), s.madridCapital)
            if (h != null) {
                holidayDays[d] = h
                if (s.showHolidays) {
                    val next = addDays(d, 1)
                    base += WItem(
                        eventId = -1, title = h.name, begin = d, end = next, rawBegin = d, rawEnd = next,
                        allDay = true, color = null, holiday = true, dayOff = h.dayOff, location = null,
                    )
                }
            }
            d = addDays(d, 1)
        }

        fun decorate(it: WItem, floor: Long): WItem {
            val key = maxOf(dayStart(it.begin), floor)
            val sameDay = it.end <= addDays(dayStart(it.begin), 1)
            return it.copy(
                dayKey = key,
                dayLabel = dayLabel(key, false),
                dayLabelLong = dayLabel(key, true),
                beginLabel = tf.format(Date(it.begin)),
                endLabel = if (sameDay) tf.format(Date(it.end)) else null,
            )
        }

        val order = compareBy<WItem> { it.dayKey }
            .thenBy { if (it.holiday) 0 else if (it.allDay) 1 else 2 }
            .thenBy { it.begin }
            .thenBy { it.title }

        val dayEnd = if (s.dayTodayOnly) tomorrow else addDays(today, LOOKAHEAD_DAYS)
        val dayItems = base
            .filter { it.begin < dayEnd && (it.end > now || (s.showPast && it.end > today)) }
            .map { decorate(it, today) }
            .sortedWith(order)

        val weekFloor = if (s.showPast) ws else today
        val weekItems = base
            .filter { it.begin < we && (if (s.showPast) it.end > ws else it.end > now) }
            .map { decorate(it, weekFloor) }
            .sortedWith(order)

        // Fila de días
        val letters = mapOf(
            Calendar.MONDAY to "L", Calendar.TUESDAY to "M", Calendar.WEDNESDAY to "X", Calendar.THURSDAY to "J",
            Calendar.FRIDAY to "V", Calendar.SATURDAY to "S", Calendar.SUNDAY to "D",
        )
        val week = (0 until 7).map { i ->
            val ds = addDays(ws, i)
            val de = addDays(ws, i + 1)
            WDay(
                start = ds,
                dayOfMonth = toDate(ds).dayOfMonth,
                letter = letters[Calendar.getInstance().apply { timeInMillis = ds }.get(Calendar.DAY_OF_WEEK)] ?: "",
                isToday = ds == today,
                isPast = ds < today,
                holidayOff = s.showHolidays && holidayDays[ds]?.dayOff == true,
                hasEvents = events.any { e -> if (e.end == e.begin) e.begin in ds until de else e.end > ds && e.begin < de },
            )
        }
        val weekEventCount = events.count { it.end > ws && it.begin < we }

        val first = toDate(ws)
        val last = toDate(addDays(ws, 6))
        val mon = SimpleDateFormat("MMM", ES)
        val range = if (first.monthValue == last.monthValue) {
            "${first.dayOfMonth}–${last.dayOfMonth} ${clean(mon.format(Date(ws)))}"
        } else {
            "${first.dayOfMonth} ${clean(mon.format(Date(ws)))}–${last.dayOfMonth} ${clean(mon.format(Date(addDays(ws, 6))))}"
        }

        val wk = Calendar.getInstance(ES).apply { timeInMillis = today }.get(Calendar.WEEK_OF_YEAR)

        return WModel(
            permission = permission,
            now = now,
            today = today,
            weekdayName = cap(clean(SimpleDateFormat("EEEE", ES).format(Date(today)))),
            dayOfMonth = todayDate.dayOfMonth,
            monthName = cap(clean(SimpleDateFormat("LLLL", ES).format(Date(today)))),
            weekNumber = wk,
            weekRangeLabel = range,
            headerHoliday = if (s.showHolidays) holidayDays[today] else null,
            santo = if (s.showSanto) Santoral.label(todayDate).takeIf { it.isNotEmpty() } else null,
            week = week,
            dayItems = dayItems,
            weekItems = weekItems,
            weekEventCount = weekEventCount,
            showLocation = s.showLocation,
            showHolidays = s.showHolidays,
            dayTodayOnly = s.dayTodayOnly,
        )
    }

    // ---- fechas ----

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

    fun toDate(t: Long): LocalDate {
        val c = Calendar.getInstance().apply { timeInMillis = t }
        return LocalDate.of(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH))
    }

    private fun clean(s: String) = s.replace(".", "").trim()
    private fun cap(s: String) = s.replaceFirstChar { it.titlecase(ES) }
}
