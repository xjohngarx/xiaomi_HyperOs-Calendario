package com.hypercal.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.RelativeSizeSpan
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Colores al estilo HyperOS: tarjeta blanca / grafito, texto casi negro / casi blanco y un acento. */
internal class Palette(
    val bgL: Int, val bgD: Int,
    val textL: Int, val textD: Int,
    val subL: Int, val subD: Int,
    val accL: Int, val accD: Int,
) {
    companion object {
        private fun c(v: Long) = v.toInt()

        fun from(ctx: Context, p: Prefs): Palette {
            val (aL, aD) = when (p.accent) {
                "system" -> ctx.getColor(android.R.color.system_accent1_600) to
                    ctx.getColor(android.R.color.system_accent1_200)
                "orange" -> c(0xFFFF8A00) to c(0xFFFFA234)
                "red" -> c(0xFFFF3B30) to c(0xFFFF5F57)
                "green" -> c(0xFF1FB25A) to c(0xFF3DD07A)
                "purple" -> c(0xFF7B61FF) to c(0xFF9D8BFF)
                else -> c(0xFF3482FF) to c(0xFF4D94FF) // azul HyperOS
            }
            return Palette(
                bgL = c(0xFFFFFFFF), bgD = c(0xFF242424),
                textL = c(0xE6000000), textD = c(0xF2FFFFFF),
                subL = c(0x8C000000), subD = c(0x99FFFFFF),
                accL = aL, accD = aD,
            )
        }
    }
}

object WidgetRenderer {

    const val ACTION_TOGGLE = "com.hypercal.widget.TOGGLE"
    const val ACTION_REFRESH = "com.hypercal.widget.REFRESH"

    private val CELLS = intArrayOf(R.id.wc0, R.id.wc1, R.id.wc2, R.id.wc3, R.id.wc4, R.id.wc5, R.id.wc6)
    private val PILLS = intArrayOf(R.id.wp0, R.id.wp1, R.id.wp2, R.id.wp3, R.id.wp4, R.id.wp5, R.id.wp6)
    private val LETTERS = intArrayOf(R.id.wl0, R.id.wl1, R.id.wl2, R.id.wl3, R.id.wl4, R.id.wl5, R.id.wl6)
    private val NUMS = intArrayOf(R.id.wn0, R.id.wn1, R.id.wn2, R.id.wn3, R.id.wn4, R.id.wn5, R.id.wn6)
    private val DOTS = intArrayOf(R.id.wd0, R.id.wd1, R.id.wd2, R.id.wd3, R.id.wd4, R.id.wd5, R.id.wd6)

    private class Result(val views: RemoteViews, val nextRefresh: Long)

    fun updateAll(ctx: Context) {
        val mgr = AppWidgetManager.getInstance(ctx)
        val ids = mgr.getAppWidgetIds(ComponentName(ctx, CalendarWidgetProvider::class.java))
        if (ids.isEmpty()) return
        var next = CalendarRepo.addDays(CalendarRepo.dayStart(System.currentTimeMillis()), 1) + 5_000
        for (id in ids) {
            try {
                val r = build(ctx, id)
                mgr.updateAppWidget(id, r.views)
                next = minOf(next, r.nextRefresh)
            } catch (_: Exception) {
            }
        }
        UpdateScheduler.scheduleRefresh(ctx, next)
    }

    private fun build(ctx: Context, widgetId: Int): Result {
        val p = Prefs(ctx)
        val pal = Palette.from(ctx, p)
        val theme = p.theme
        val scale = p.textScale / 100f
        val week = p.modeFor(widgetId) == Prefs.MODE_WEEK
        val locale = Locale.getDefault()
        val now = System.currentTimeMillis()
        val today = CalendarRepo.dayStart(now)
        val tomorrow = CalendarRepo.addDays(today, 1)

        val rv = RemoteViews(ctx.packageName, R.layout.widget_calendar)

        // Fondo
        rv.col(R.id.bg, "setColorFilter", pal.bgL, pal.bgD, theme)
        rv.setInt(R.id.bg, "setImageAlpha", (p.opacity.coerceIn(0, 100) * 255) / 100)

        // Colores de texto de la cabecera
        rv.col(R.id.header_top, "setTextColor", pal.accL, pal.accD, theme)
        rv.col(R.id.header_big, "setTextColor", pal.textL, pal.textD, theme)
        rv.col(R.id.empty_text, "setTextColor", pal.subL, pal.subD, theme)
        rv.setTextViewTextSize(R.id.header_top, TypedValue.COMPLEX_UNIT_SP, 11f * scale)
        rv.setTextViewTextSize(R.id.empty_text, TypedValue.COMPLEX_UNIT_SP, 12f * scale)

        // Chip de modo (pulsar = cambiar entre Día y Semana)
        rv.col(R.id.chip_bg, "setColorFilter", pal.accL, pal.accD, theme)
        rv.setInt(R.id.chip_bg, "setImageAlpha", 38)
        rv.col(R.id.chip_txt, "setTextColor", pal.accL, pal.accD, theme)
        rv.setTextViewTextSize(R.id.chip_txt, TypedValue.COMPLEX_UNIT_SP, 11f * scale)
        rv.setOnClickPendingIntent(R.id.chip, togglePI(ctx, widgetId))

        // Pulsar la cabecera o el hueco vacío abre el Calendario de Xiaomi en hoy
        val openToday = openPI(ctx, widgetId * 16, now)
        rv.setOnClickPendingIntent(R.id.header, openToday)
        rv.setOnClickPendingIntent(android.R.id.background, openToday)
        rv.setOnClickPendingIntent(R.id.empty_text, openToday)

        // Sin permiso: pedirlo
        if (!CalendarRepo.hasPermission(ctx)) {
            fillHeaderDay(rv, today, locale, scale)
            rv.setTextViewText(R.id.chip_txt, if (week) "Semana" else "Hoy")
            rv.setViewVisibility(R.id.week_strip, View.GONE)
            rv.setViewVisibility(R.id.events_list, View.GONE)
            rv.setViewVisibility(R.id.empty_text, View.VISIBLE)
            rv.setTextViewText(R.id.empty_text, "Toca para permitir el acceso al calendario")
            val settings = PendingIntent.getActivity(
                ctx, widgetId * 16 + 9, Intent(ctx, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            rv.setOnClickPendingIntent(R.id.empty_text, settings)
            return Result(rv, Long.MAX_VALUE)
        }

        // Rango
        val rangeStart: Long
        val rangeEnd: Long
        if (week) {
            if (p.weekType == "rolling") {
                rangeStart = today
            } else {
                val c = Calendar.getInstance().apply { timeInMillis = today }
                while (c.get(Calendar.DAY_OF_WEEK) != c.firstDayOfWeek) c.add(Calendar.DAY_OF_MONTH, -1)
                rangeStart = c.timeInMillis
            }
            rangeEnd = CalendarRepo.addDays(rangeStart, 7)
        } else {
            rangeStart = today
            rangeEnd = tomorrow
        }

        val all = CalendarRepo.events(ctx, rangeStart, rangeEnd, p.hiddenCalendars, p.showAllDay)
        val shown = if (p.showPast) all else all.filter { it.end > now || (it.allDay && it.end >= today && it.end > now) }

        // Cabecera
        if (week) {
            val last = CalendarRepo.addDays(rangeStart, 6)
            val cs = Calendar.getInstance().apply { timeInMillis = rangeStart }
            val ce = Calendar.getInstance().apply { timeInMillis = last }
            val wk = Calendar.getInstance().apply { timeInMillis = today }.get(Calendar.WEEK_OF_YEAR)
            rv.setTextViewText(R.id.header_top, "SEMANA $wk")
            val mon = SimpleDateFormat("MMM", locale)
            val monthTxt = if (cs.get(Calendar.MONTH) == ce.get(Calendar.MONTH)) {
                clean(mon.format(Date(rangeStart)))
            } else {
                clean(mon.format(Date(rangeStart))) + "–" + clean(mon.format(Date(last)))
            }
            rv.setTextViewText(
                R.id.header_big,
                bigWithSmall("${cs.get(Calendar.DAY_OF_MONTH)}–${ce.get(Calendar.DAY_OF_MONTH)}", " $monthTxt"),
            )
            rv.setTextViewTextSize(R.id.header_big, TypedValue.COMPLEX_UNIT_SP, 24f * scale)
            rv.setTextViewText(R.id.chip_txt, "Semana")
            fillWeekStrip(ctx, rv, widgetId, pal, theme, p, rangeStart, today, all, locale, scale)
        } else {
            fillHeaderDay(rv, today, locale, scale)
            rv.setTextViewText(R.id.chip_txt, "Hoy")
            rv.setViewVisibility(R.id.week_strip, View.GONE)
        }

        // Lista de eventos
        val itemsBuilder = RemoteViews.RemoteCollectionItems.Builder()
            .setHasStableIds(true)
            .setViewTypeCount(1)
        val tf = timeFormat(ctx, locale)
        shown.forEachIndexed { index, ev ->
            itemsBuilder.addItem(
                ev.id * 31 + index,
                buildItem(ctx, ev, week, pal, theme, p, scale, now, today, tomorrow, rangeStart, tf, locale),
            )
        }
        rv.setRemoteAdapter(R.id.events_list, itemsBuilder.build())
        rv.setEmptyView(R.id.events_list, R.id.empty_text)
        rv.setViewVisibility(R.id.events_list, View.VISIBLE)
        rv.setTextViewText(
            R.id.empty_text,
            when {
                week -> "Semana libre"
                all.isNotEmpty() -> "Nada más por hoy"
                else -> "Sin eventos hoy"
            },
        )
        val template = PendingIntent.getActivity(
            ctx,
            widgetId * 16 + 8,
            Intent(ctx, LaunchActivity::class.java).setAction("open_item_$widgetId"),
            PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        rv.setPendingIntentTemplate(R.id.events_list, template)

        // Siguiente momento en que algo cambia (un evento empieza o termina)
        var next = Long.MAX_VALUE
        for (ev in all) {
            if (ev.begin > now) next = minOf(next, ev.begin)
            if (ev.end > now) next = minOf(next, ev.end)
        }
        return Result(rv, next)
    }

    private fun fillHeaderDay(rv: RemoteViews, today: Long, locale: Locale, scale: Float) {
        val d = Date(today)
        rv.setTextViewText(R.id.header_top, clean(SimpleDateFormat("EEEE", locale).format(d)).uppercase(locale))
        val c = Calendar.getInstance().apply { timeInMillis = today }
        rv.setTextViewText(
            R.id.header_big,
            bigWithSmall(c.get(Calendar.DAY_OF_MONTH).toString(), " " + clean(SimpleDateFormat("MMM", locale).format(d))),
        )
        rv.setTextViewTextSize(R.id.header_big, TypedValue.COMPLEX_UNIT_SP, 30f * scale)
    }

    private fun fillWeekStrip(
        ctx: Context, rv: RemoteViews, widgetId: Int, pal: Palette, theme: String, p: Prefs,
        start: Long, today: Long, events: List<CalEvent>, locale: Locale, scale: Float,
    ) {
        if (!p.showWeekStrip) {
            rv.setViewVisibility(R.id.week_strip, View.GONE)
            return
        }
        rv.setViewVisibility(R.id.week_strip, View.VISIBLE)
        val letterFmt = SimpleDateFormat("EEEEE", locale)
        for (i in 0 until 7) {
            val ds = CalendarRepo.addDays(start, i)
            val de = CalendarRepo.addDays(start, i + 1)
            val c = Calendar.getInstance().apply { timeInMillis = ds }
            val isToday = ds == today
            val hasEvents = events.any { ev ->
                if (ev.end == ev.begin) ev.begin in ds until de else ev.end > ds && ev.begin < de
            }

            rv.setTextViewText(LETTERS[i], clean(letterFmt.format(Date(ds))).uppercase(locale))
            rv.setTextViewText(NUMS[i], c.get(Calendar.DAY_OF_MONTH).toString())
            rv.setTextViewTextSize(LETTERS[i], TypedValue.COMPLEX_UNIT_SP, 9f * scale)
            rv.setTextViewTextSize(NUMS[i], TypedValue.COMPLEX_UNIT_SP, 12f * scale)

            if (isToday) {
                rv.setViewVisibility(PILLS[i], View.VISIBLE)
                rv.col(PILLS[i], "setColorFilter", pal.accL, pal.accD, theme)
                rv.setInt(LETTERS[i], "setTextColor", 0xFFFFFFFF.toInt())
                rv.setInt(NUMS[i], "setTextColor", 0xFFFFFFFF.toInt())
                rv.setInt(DOTS[i], "setColorFilter", 0xFFFFFFFF.toInt())
            } else {
                rv.setViewVisibility(PILLS[i], View.INVISIBLE)
                rv.col(LETTERS[i], "setTextColor", pal.subL, pal.subD, theme)
                if (ds < today) {
                    rv.col(NUMS[i], "setTextColor", pal.subL, pal.subD, theme)
                } else {
                    rv.col(NUMS[i], "setTextColor", pal.textL, pal.textD, theme)
                }
                rv.col(DOTS[i], "setColorFilter", pal.accL, pal.accD, theme)
            }
            rv.setViewVisibility(DOTS[i], if (hasEvents) View.VISIBLE else View.INVISIBLE)
            rv.setOnClickPendingIntent(CELLS[i], openPI(ctx, widgetId * 16 + 1 + i, ds + 9 * 3_600_000L))
        }
    }

    private fun buildItem(
        ctx: Context, ev: CalEvent, week: Boolean, pal: Palette, theme: String, p: Prefs, scale: Float,
        now: Long, today: Long, tomorrow: Long, rangeStart: Long, tf: SimpleDateFormat, locale: Locale,
    ): RemoteViews {
        val item = RemoteViews(ctx.packageName, R.layout.item_event)
        val ongoing = !ev.allDay && ev.begin <= now && ev.end > now
        val finished = ev.end <= now

        val sb = StringBuilder()
        if (week) {
            val day = CalendarRepo.dayStart(maxOf(ev.begin, rangeStart))
            sb.append(
                when (day) {
                    today -> "Hoy"
                    tomorrow -> "Mañana"
                    else -> clean(SimpleDateFormat("EEE d", locale).format(Date(day))).replaceFirstChar { it.titlecase(locale) }
                },
            )
            sb.append(" · ")
            when {
                ev.allDay -> sb.append("Todo el día")
                ongoing -> sb.append("Ahora")
                else -> sb.append(tf.format(Date(ev.begin)))
            }
        } else {
            when {
                ev.allDay -> sb.append("Todo el día")
                ongoing -> sb.append("Ahora · hasta ").append(tf.format(Date(ev.end)))
                ev.begin < today -> sb.append("Hasta las ").append(tf.format(Date(ev.end)))
                ev.end > tomorrow -> sb.append(tf.format(Date(ev.begin)))
                else -> sb.append(tf.format(Date(ev.begin))).append(" – ").append(tf.format(Date(ev.end)))
            }
        }
        if (p.showLocation && ev.location != null) sb.append(" · ").append(ev.location)

        item.setTextViewText(R.id.item_title, ev.title)
        item.setTextViewText(R.id.item_sub, sb.toString())
        item.setTextViewTextSize(R.id.item_title, TypedValue.COMPLEX_UNIT_SP, 13f * scale)
        item.setTextViewTextSize(R.id.item_sub, TypedValue.COMPLEX_UNIT_SP, 11f * scale)

        if (finished) {
            item.col(R.id.item_title, "setTextColor", pal.subL, pal.subD, theme)
        } else {
            item.col(R.id.item_title, "setTextColor", pal.textL, pal.textD, theme)
        }
        if (ongoing) {
            item.col(R.id.item_sub, "setTextColor", pal.accL, pal.accD, theme)
        } else {
            item.col(R.id.item_sub, "setTextColor", pal.subL, pal.subD, theme)
        }
        item.setInt(R.id.item_bar, "setColorFilter", ev.color)
        item.setInt(R.id.item_bar, "setImageAlpha", if (finished) 90 else 255)

        val fill = Intent()
            .putExtra(LaunchActivity.EXTRA_EVENT_ID, ev.id)
            .putExtra(LaunchActivity.EXTRA_BEGIN, ev.rawBegin)
            .putExtra(LaunchActivity.EXTRA_END, ev.rawEnd)
            .putExtra(LaunchActivity.EXTRA_TIME, if (ev.allDay) ev.begin + 9 * 3_600_000L else ev.begin)
        item.setOnClickFillInIntent(R.id.item_root, fill)
        return item
    }

    // ---- utilidades ----

    /** Color que sigue el modo claro/oscuro del sistema (auto) o fijo. */
    private fun RemoteViews.col(id: Int, method: String, light: Int, dark: Int, theme: String) {
        when (theme) {
            "light" -> setInt(id, method, light)
            "dark" -> setInt(id, method, dark)
            else -> setColorInt(id, method, light, dark)
        }
    }

    private fun bigWithSmall(big: String, small: String): CharSequence {
        val sb = SpannableStringBuilder(big)
        val s = sb.length
        sb.append(small)
        sb.setSpan(RelativeSizeSpan(0.5f), s, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        return sb
    }

    private fun clean(s: String) = s.replace(".", "").trim()

    private fun timeFormat(ctx: Context, locale: Locale): SimpleDateFormat =
        if (android.text.format.DateFormat.is24HourFormat(ctx)) SimpleDateFormat("HH:mm", locale)
        else SimpleDateFormat("h:mm a", locale)

    private fun openPI(ctx: Context, requestCode: Int, time: Long): PendingIntent = PendingIntent.getActivity(
        ctx,
        requestCode,
        Intent(ctx, LaunchActivity::class.java)
            .setAction("open_$requestCode")
            .putExtra(LaunchActivity.EXTRA_TIME, time),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun togglePI(ctx: Context, widgetId: Int): PendingIntent = PendingIntent.getBroadcast(
        ctx,
        widgetId,
        Intent(ctx, CalendarWidgetProvider::class.java)
            .setAction(ACTION_TOGGLE)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
}
