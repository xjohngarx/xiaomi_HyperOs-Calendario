package com.hypercal.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.util.SizeF
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import kotlin.math.abs
import kotlin.math.ceil

/** Dibuja en un Canvas de Android lo que WidgetPainter describe en dp. */
private class AndroidGfx(private val c: Canvas, private val s: Float) : Gfx {
    private val tp = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG)
    private val fp = Paint(Paint.ANTI_ALIAS_FLAG)
    private val reg = Typeface.create(Typeface.DEFAULT, 400, false)
    private val med = Typeface.create(Typeface.DEFAULT, 500, false)

    private fun setup(size: Float, weight: Int) {
        tp.typeface = if (weight >= 500) med else reg
        tp.textSize = size * s
    }

    override fun measure(text: String, size: Float, weight: Int): Float {
        setup(size, weight)
        tp.textAlign = Paint.Align.LEFT
        return tp.measureText(text) / s
    }

    override fun text(text: String, x: Float, baseline: Float, size: Float, weight: Int, color: Int, align: Int) {
        setup(size, weight)
        tp.color = color
        tp.textAlign = when (align) {
            1 -> Paint.Align.CENTER
            2 -> Paint.Align.RIGHT
            else -> Paint.Align.LEFT
        }
        c.drawText(text, x * s, baseline * s, tp)
    }

    override fun rrect(x: Float, y: Float, w: Float, h: Float, r: Float, color: Int) {
        fp.color = color
        c.drawRoundRect(x * s, y * s, (x + w) * s, (y + h) * s, r * s, r * s, fp)
    }

    override fun circle(cx: Float, cy: Float, r: Float, color: Int) {
        fp.color = color
        c.drawCircle(cx * s, cy * s, r * s, fp)
    }
}

object WidgetRenderer {

    const val ACTION_TOGGLE = "com.hypercal.widget.TOGGLE"
    const val ACTION_REFRESH = "com.hypercal.widget.REFRESH"

    private val DAY_ZONES = intArrayOf(R.id.z_d0, R.id.z_d1, R.id.z_d2, R.id.z_d3, R.id.z_d4, R.id.z_d5, R.id.z_d6)
    private val ITEM_ZONES = intArrayOf(R.id.z_e0, R.id.z_e1, R.id.z_e2, R.id.z_e3, R.id.z_e4, R.id.z_e5, R.id.z_e6, R.id.z_e7)

    fun updateAll(ctx: Context) {
        val mgr = AppWidgetManager.getInstance(ctx)
        val ids = mgr.getAppWidgetIds(ComponentName(ctx, CalendarWidgetProvider::class.java))
        if (ids.isEmpty()) return

        val p = Prefs(ctx)
        val now = System.currentTimeMillis()
        val settings = WSettings(
            showPast = p.showPast,
            showHolidays = p.showHolidays,
            madridCapital = p.madridCapital,
            showSanto = p.showSanto,
            showLocation = p.showLocation,
            rollingWeek = p.weekType == "rolling",
            is24h = android.text.format.DateFormat.is24HourFormat(ctx),
        )
        val permission = CalendarRepo.hasPermission(ctx)
        val (from, to) = ModelBuilder.fetchRange(now, settings.rollingWeek)
        val events = if (permission) CalendarRepo.events(ctx, from, to, p) else emptyList()
        val model = ModelBuilder.build(now, events, settings, permission)

        for (id in ids) {
            try {
                mgr.updateAppWidget(id, build(ctx, mgr, id, p, model))
            } catch (_: Exception) {
            }
        }

        // Próximo refresco: medianoche o cuando empieza/termina algún evento.
        var next = ModelBuilder.addDays(ModelBuilder.dayStart(now), 1) + 5_000
        for (e in events) {
            if (e.begin > now) next = minOf(next, e.begin)
            if (e.end > now) next = minOf(next, e.end)
        }
        UpdateScheduler.scheduleRefresh(ctx, next)
    }

    private fun build(ctx: Context, mgr: AppWidgetManager, id: Int, p: Prefs, model: WModel): RemoteViews {
        val (wDp, hDp) = sizeDp(mgr, id)
        val style = p.styleFor(id)
        val ts = p.textScale / 100f
        val alpha = p.opacity.coerceIn(0, 100) * 255 / 100

        val radius = try {
            ctx.resources.getDimension(android.R.dimen.system_app_widget_background_radius) /
                ctx.resources.displayMetrics.density
        } catch (_: Exception) {
            24f
        }.let { if (it <= 0f) 24f else it }

        val (accL, accD) = Pal.accentPair(
            p.accent,
            ctx.getColor(android.R.color.system_accent1_600),
            ctx.getColor(android.R.color.system_accent1_200),
        )

        // Escala de píxeles por dp, limitada para no superar el tamaño máximo de un widget.
        val themes = if (p.theme == "auto") 2 else 1
        var s = ctx.resources.displayMetrics.density
        while (wDp * s * hDp * s * 4f * themes > 9_000_000f && s > 1f) s *= 0.9f

        fun render(pal: Pal): Pair<Bitmap, List<Zone>> {
            val bmp = Bitmap.createBitmap(ceil(wDp * s).toInt().coerceAtLeast(1), ceil(hDp * s).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
            val painter = WidgetPainter(AndroidGfx(Canvas(bmp), s), model, pal, ts, wDp, hDp)
            painter.paint(style, radius, alpha)
            return bmp to painter.zones
        }

        val rv = RemoteViews(ctx.packageName, R.layout.widget_root)
        val zones: List<Zone>
        when (p.theme) {
            "light" -> {
                val (b, z) = render(Pal.light(accL))
                rv.setImageViewBitmap(R.id.img_light, b)
                rv.setImageViewBitmap(R.id.img_dark, b)
                zones = z
            }
            "dark" -> {
                val (b, z) = render(Pal.dark(accD))
                rv.setImageViewBitmap(R.id.img_light, b)
                rv.setImageViewBitmap(R.id.img_dark, b)
                zones = z
            }
            else -> {
                val (bl, z) = render(Pal.light(accL))
                val (bd, _) = render(Pal.dark(accD))
                rv.setImageViewBitmap(R.id.img_light, bl)
                rv.setImageViewBitmap(R.id.img_dark, bd)
                zones = z
            }
        }
        rv.setContentDescription(R.id.img_light, "Calendario")
        rv.setContentDescription(R.id.img_dark, "Calendario")

        // Zonas táctiles
        val openToday = openPI(ctx, id * 32, model.now, -1L, 0L, 0L)
        val settingsPI = PendingIntent.getActivity(
            ctx, id * 32 + 31, Intent(ctx, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        rv.setOnClickPendingIntent(android.R.id.background, if (model.permission) openToday else settingsPI)

        rv.setViewVisibility(R.id.z_h, View.GONE)
        DAY_ZONES.forEach { rv.setViewVisibility(it, View.GONE) }
        ITEM_ZONES.forEach { rv.setViewVisibility(it, View.GONE) }

        var di = 0
        var ii = 0
        for (z in zones) {
            when (z.kind) {
                Zone.HEADER -> {
                    place(rv, R.id.z_h, z)
                    val pi = when {
                        !model.permission -> settingsPI
                        p.headerToggles -> togglePI(ctx, id)
                        else -> openToday
                    }
                    rv.setOnClickPendingIntent(R.id.z_h, pi)
                }
                Zone.DAY -> if (di < DAY_ZONES.size) {
                    val v = DAY_ZONES[di]
                    place(rv, v, z)
                    rv.setOnClickPendingIntent(v, openPI(ctx, id * 32 + 1 + di, z.day + 9 * 3_600_000L, -1L, 0L, 0L))
                    di++
                }
                Zone.ITEM -> if (ii < ITEM_ZONES.size) {
                    val v = ITEM_ZONES[ii]
                    val it = z.item
                    place(rv, v, z)
                    val pi = if (it == null || it.eventId <= 0) {
                        openPI(ctx, id * 32 + 10 + ii, z.day + 9 * 3_600_000L, -1L, 0L, 0L)
                    } else {
                        openPI(ctx, id * 32 + 10 + ii, if (it.allDay) z.day + 9 * 3_600_000L else it.begin, it.eventId, it.rawBegin, it.rawEnd)
                    }
                    rv.setOnClickPendingIntent(v, pi)
                    ii++
                }
            }
        }
        return rv
    }

    private fun place(rv: RemoteViews, viewId: Int, z: Zone) {
        val u = TypedValue.COMPLEX_UNIT_DIP
        rv.setViewVisibility(viewId, View.VISIBLE)
        rv.setViewLayoutMargin(viewId, RemoteViews.MARGIN_LEFT, maxOf(0f, z.x), u)
        rv.setViewLayoutMargin(viewId, RemoteViews.MARGIN_TOP, maxOf(0f, z.y), u)
        rv.setViewLayoutWidth(viewId, maxOf(1f, z.w), u)
        rv.setViewLayoutHeight(viewId, maxOf(1f, z.h), u)
    }

    /** Tamaño real del widget en dp (orientación vertical). */
    @Suppress("DEPRECATION")
    private fun sizeDp(mgr: AppWidgetManager, id: Int): Pair<Float, Float> {
        val o = mgr.getAppWidgetOptions(id)
        val pw = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0).toFloat()
        val ph = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0).toFloat()
        val sizes: ArrayList<SizeF>? = try {
            o.getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES)
        } catch (_: Exception) {
            null
        }
        val valid = sizes?.filter { it.width > 0 && it.height > 0 }.orEmpty()
        if (valid.isNotEmpty()) {
            val best = if (pw > 0 && ph > 0) valid.minByOrNull { abs(it.width - pw) + abs(it.height - ph) }!! else valid[0]
            return best.width to best.height
        }
        if (pw > 0 && ph > 0) return pw to ph
        return 170f to 170f
    }

    private fun openPI(ctx: Context, requestCode: Int, time: Long, eventId: Long, begin: Long, end: Long): PendingIntent =
        PendingIntent.getActivity(
            ctx,
            requestCode,
            Intent(ctx, LaunchActivity::class.java)
                .setAction("open_$requestCode")
                .putExtra(LaunchActivity.EXTRA_TIME, time)
                .putExtra(LaunchActivity.EXTRA_EVENT_ID, eventId)
                .putExtra(LaunchActivity.EXTRA_BEGIN, if (begin > 0) begin else time)
                .putExtra(LaunchActivity.EXTRA_END, if (end > 0) end else time),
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
