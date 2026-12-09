package com.hypercal.widget

// Dibujo del widget. Sin clases de Android: trabaja en dp sobre una superficie abstracta (Gfx).

const val W_REG = 400
const val W_MED = 500

interface Gfx {
    /** Ancho del texto en dp. size en dp. */
    fun measure(text: String, size: Float, weight: Int): Float
    /** align: 0 izquierda, 1 centro, 2 derecha. */
    fun text(text: String, x: Float, baseline: Float, size: Float, weight: Int, color: Int, align: Int)
    fun rrect(x: Float, y: Float, w: Float, h: Float, r: Float, color: Int)
    fun circle(cx: Float, cy: Float, r: Float, color: Int)
}

class Pal(val bg: Int, val text: Int, val sub: Int, val acc: Int, val red: Int) {
    companion object {
        private fun c(v: Long) = v.toInt()

        fun accentPair(name: String, systemLight: Int, systemDark: Int): Pair<Int, Int> = when (name) {
            "system" -> systemLight to systemDark
            "orange" -> c(0xFFFF8A00) to c(0xFFFFA234)
            "red" -> c(0xFFFF3B30) to c(0xFFFF5F57)
            "green" -> c(0xFF1FB25A) to c(0xFF3DD07A)
            "purple" -> c(0xFF7B61FF) to c(0xFF9D8BFF)
            else -> c(0xFF3482FF) to c(0xFF4D94FF)
        }

        fun light(acc: Int) = Pal(c(0xFFFFFFFF), c(0xE6000000), c(0x80000000), acc, c(0xFFE5484D))
        fun dark(acc: Int) = Pal(c(0xFF262626), c(0xF0FFFFFF), c(0x8CFFFFFF), acc, c(0xFFFF6369))
    }
}

class Zone(val x: Float, val y: Float, val w: Float, val h: Float, val kind: Int, val day: Long, val item: WItem?) {
    companion object {
        const val HEADER = 0
        const val DAY = 1
        const val ITEM = 2
    }
}

/** Desplaza todo el dibujo a la posición de la tarjeta dentro de la celda. */
private class OffsetGfx(private val g: Gfx, private val ox: Float, private val oy: Float) : Gfx {
    override fun measure(text: String, size: Float, weight: Int) = g.measure(text, size, weight)
    override fun text(text: String, x: Float, baseline: Float, size: Float, weight: Int, color: Int, align: Int) =
        g.text(text, x + ox, baseline + oy, size, weight, color, align)
    override fun rrect(x: Float, y: Float, w: Float, h: Float, r: Float, color: Int) = g.rrect(x + ox, y + oy, w, h, r, color)
    override fun circle(cx: Float, cy: Float, r: Float, color: Int) = g.circle(cx + ox, cy + oy, r, color)
}

class WidgetPainter(
    base: Gfx,
    private val m: WModel,
    private val pal: Pal,
    private val ts: Float,
    cellW: Float,
    cellH: Float,
) {
    /** Zonas táctiles en coordenadas de la celda completa. */
    val zones = ArrayList<Zone>()

    // Como los widgets de HyperOS: la tarjeta no ocupa toda la celda si esta es más alta que ancha;
    // 2×2 es cuadrada y 4×2 mide de alto la mitad del ancho. Queda alineada abajo.
    private val W = cellW
    private val H = when {
        cellH / cellW in 1.0f..1.35f -> cellW
        cellW / cellH >= 1.55f -> minOf(cellH, cellW / 2f + 4f)
        else -> cellH
    }
    private val oy = cellH - H
    private val g: Gfx = OffsetGfx(base, 0f, oy)
    private val radius = minOf(W, H) * 0.215f

    private val pad = (minOf(W, H) * 0.105f).coerceIn(14f, 20f)
    private val white = 0xFFFFFFFF.toInt()

    private fun sp(v: Float) = v * ts
    private val rowH get() = sp(12.5f) + 4f + sp(11f) + sp(3f)

    fun paint(style: String, bgAlpha: Int) {
        val bg = (pal.bg and 0x00FFFFFF) or (bgAlpha.coerceIn(0, 255) shl 24)
        g.rrect(0f, 0f, W, H, radius, bg)
        if (!m.permission) {
            noPermission()
        } else {
            draw(style)
        }
        // Pasar zonas a coordenadas de la celda
        val local = ArrayList(zones)
        zones.clear()
        local.forEach { zones += Zone(it.x, it.y + oy, it.w, it.h, it.kind, it.day, it.item) }
    }

    private fun draw(style: String) {
        val wide = W / H >= 1.55f
        when {
            wide && style == Styles.DAY -> dayWide()
            wide -> weekWide()
            style == Styles.AGENDA -> agenda()
            style == Styles.DAYS -> daysOnly()
            style == Styles.COMPACT -> compact()
            else -> daySquare()
        }
    }

    // ---------- vistas ----------

    private fun daySquare() {
        val numBase = dateBlock()
        val top = numBase + 14f
        val bottom = H - pad + 2f
        val n = rowsBottom(m.dayItems, pad, top, W - 2 * pad, bottom, 8f) { sub(it, it.dayKey != m.today, it.dayKey == m.today) }
        if (n == 0) empty(if (m.dayTodayOnly) "Hoy no hay eventos" else "Sin eventos próximos", W / 2f, top, bottom)
    }

    private fun compact() {
        val numBase = dateBlock()
        val h = stripHeight(false, (W - 2 * pad) / 7f)
        val stripY = H - pad - h + 4f
        strip(pad, stripY, W - 2 * pad, numbers = false)
        val top = numBase + 10f
        val bottom = stripY - 8f
        val items = m.weekItems.filter { !it.holiday }
        val n = minOf(fitCount(items.size, bottom - top, 6f), if (H < 230f) 1 else 3)
        if (n == 0) {
            empty("Semana libre", W / 2f, top, bottom)
            return
        }
        val total = n * rowH + (n - 1) * 6f
        var y = top + (bottom - top - total) / 2f
        for (i in 0 until n) {
            row(items[i], pad, y, W - 2 * pad, sub(items[i], withDay = true, range = false))
            y += rowH + 6f
        }
    }

    private fun agenda() {
        val hb = pad + sp(12.5f)
        txt("Semana ${m.weekNumber}", pad, hb, 13f, W_MED, pal.acc, W * 0.6f)
        txt(m.weekRangeLabel, W - pad, hb, 11f, W_REG, pal.sub, W * 0.4f, align = 2)
        zones += Zone(0f, 0f, W, hb + 6f, Zone.HEADER, m.today, null)

        val items = m.weekItems
        val top = hb + 10f
        val bottom = H - pad + 2f
        if (items.isEmpty()) {
            empty("Semana libre", W / 2f, top, bottom)
            return
        }
        val labelH = sp(11f) + 5f
        val moreH = sp(11f) + 6f
        var y = top
        var i = 0
        var lastKey = Long.MIN_VALUE
        while (i < items.size) {
            val it = items[i]
            val newGroup = it.dayKey != lastKey
            val lead = if (newGroup) (if (lastKey == Long.MIN_VALUE) 0f else 8f) + labelH else 6f
            if (y + lead + rowH > bottom) break
            if (newGroup) {
                if (lastKey != Long.MIN_VALUE) y += 8f
                txt(it.dayLabelLong, pad, y + sp(10f), 11f, W_REG, pal.sub, W - 2 * pad)
                y += labelH
                lastKey = it.dayKey
            } else {
                y += 6f
            }
            row(it, pad, y, W - 2 * pad, sub(it, withDay = false, range = true))
            y += rowH
            i++
        }
        if (i < items.size && y + moreH <= bottom + 2f) {
            txt("+${items.size - i} más esta semana", pad, y + 4f + sp(11f), 11f, W_REG, pal.sub, W - 2 * pad)
        }
    }

    private fun daysOnly() {
        val tb = pad + sp(14f)
        txt(m.monthName, pad, tb, 15f, W_MED, pal.text, W - 2 * pad)
        val n = m.weekEventCount
        val count = when (n) {
            0 -> " · sin eventos"
            1 -> " · 1 evento"
            else -> " · $n eventos"
        }
        val sb = tb + 5f + sp(11f)
        txt("Semana ${m.weekNumber}$count", pad, sb, 11f, W_REG, pal.sub, W - 2 * pad)
        zones += Zone(0f, 0f, W, sb + 6f, Zone.HEADER, m.today, null)
        val cw = (W - 2 * pad) / 7f
        val h = stripHeight(true, cw)
        val top = sb + 8f
        val bottom = H - pad
        strip(pad, top + (bottom - top - h) / 2f, W - 2 * pad, numbers = true)
    }

    private fun dayWide() {
        val colW = (W - 2 * pad) * 0.36f
        leftColumn(colW)
        val x0 = pad + colW + 14f
        val w = W - pad - x0
        val n = rowsTop(m.dayItems, x0, pad - 1f, w, H - pad + 2f, 8f) { sub(it, it.dayKey != m.today, true) }
        if (n == 0) empty(if (m.dayTodayOnly) "Hoy no hay eventos" else "Sin eventos próximos", x0 + w / 2f, pad, H - pad)
    }

    private fun weekWide() {
        val colW = (W - 2 * pad) * 0.36f
        leftColumn(colW)
        val x0 = pad + colW + 14f
        val w = W - pad - x0
        val sh = strip(x0, pad - 3f, w, numbers = true)
        val top = pad + sh + 6f
        val n = rowsBottom(m.weekItems, x0, top, w, H - pad + 2f, 6f) { sub(it, withDay = true, range = true) }
        if (n == 0) empty("Semana libre", x0 + w / 2f, top, H - pad)
    }

    private fun noPermission() {
        val numBase = dateBlock()
        empty("Toca para permitir el acceso al calendario", W / 2f, numBase + 8f, H - pad)
        zones.clear()
        zones += Zone(0f, 0f, W, H, Zone.HEADER, m.today, null)
    }

    // ---------- piezas ----------

    /** Número grande + día de la semana + línea 2. Devuelve la línea base del número. */
    private fun dateBlock(nextEventLine: Boolean = false): Float {
        val numBase = pad + sp(46f) * 0.72f
        val nw = txt(m.dayOfMonth.toString(), pad - 1f, numBase, 46f, W_MED, pal.text)
        val x2 = pad + nw + 7f
        val mw = W - pad - x2
        val l2Base = numBase - 1f
        val l1Base = l2Base - sp(11f) - 5f
        txt(m.weekdayName, x2, l1Base, 13f, W_MED, pal.acc, mw)

        val next = if (nextEventLine) m.dayItems.firstOrNull { !it.holiday } else null
        val line: Pair<String, Int> = when {
            next != null -> {
                val t = if (next.dayKey == m.today) sub(next, false, false) else "${next.dayLabel} ${next.beginLabel}"
                "${next.title} · $t" to pal.sub
            }
            else -> secondLine() ?: (m.monthName to pal.sub)
        }
        txt(line.first, x2, l2Base, 11f, W_REG, line.second, mw)
        zones += Zone(0f, 0f, W, numBase + 8f, Zone.HEADER, m.today, null)
        return numBase
    }

    private fun leftColumn(colW: Float) {
        val l1 = pad + sp(12.5f)
        txt(m.weekdayName, pad, l1, 13f, W_MED, pal.acc, colW)
        val nb = l1 + 6f + sp(46f) * 0.72f
        txt(m.dayOfMonth.toString(), pad - 1f, nb, 46f, W_MED, pal.text)
        txt("${m.monthName} · Sem. ${m.weekNumber}", pad, nb + 7f + sp(11f), 11f, W_REG, pal.sub, colW)
        secondLine()?.let { txt(it.first, pad, H - pad, 11f, W_REG, it.second, colW) }
        zones += Zone(0f, 0f, pad + colW + 7f, H, Zone.HEADER, m.today, null)
    }

    /** Festivo de hoy (rojo si no se trabaja) o santo del día. */
    private fun secondLine(): Pair<String, Int>? {
        val h = m.headerHoliday
        if (h != null) return h.name to (if (h.dayOff) pal.red else pal.sub)
        val s = m.santo ?: return null
        return s to pal.sub
    }

    private fun stripRadius(cw: Float) = minOf(cw * 0.42f, sp(12f))

    private fun stripHeight(numbers: Boolean, cw: Float) =
        if (numbers) sp(11f) + 5f + 2 * stripRadius(cw) + 9f else sp(11f) + 10f

    private fun strip(x: Float, y: Float, w: Float, numbers: Boolean): Float {
        val cw = w / 7f
        val r = stripRadius(cw)
        val h = stripHeight(numbers, cw)
        for ((i, d) in m.week.withIndex()) {
            val cx = x + cw * i + cw / 2f
            val lb = y + sp(10f)
            val todayLetter = !numbers && d.isToday
            txt(d.letter, cx, lb, 11f, if (todayLetter) W_MED else W_REG, if (todayLetter) pal.acc else pal.sub, cw, align = 1)
            val dotY: Float
            if (numbers) {
                val cy = y + sp(11f) + 5f + r
                if (d.isToday) g.circle(cx, cy, r, pal.acc)
                val nc = when {
                    d.isToday -> white
                    d.holidayOff -> pal.red
                    d.isPast -> pal.sub
                    else -> pal.text
                }
                txt(d.dayOfMonth.toString(), cx, cy + sp(13f) * 0.36f, 13f, W_MED, nc, cw, align = 1)
                dotY = cy + r + 5f
            } else {
                dotY = lb + 6f
            }
            val dot = when {
                d.holidayOff -> pal.red
                d.hasEvents -> pal.acc
                else -> 0
            }
            if (dot != 0) g.circle(cx, dotY, 2f, dot)
            zones += Zone(x + cw * i, y - 4f, cw, h + 8f, Zone.DAY, d.start, null)
        }
        return h
    }

    private fun row(it: WItem, x: Float, y: Float, w: Float, subText: String) {
        val bar = when {
            it.holiday && it.dayOff -> pal.red
            it.color == null -> pal.sub
            else -> it.color
        }
        g.rrect(x, y + 1f, 3f, rowH - 2f, 1.5f, bar)
        val tx = x + 11f
        val tw = w - 11f
        val titleBase = y + sp(12.5f)
        val finished = !it.allDay && it.end <= m.now
        val ongoing = !it.allDay && it.begin <= m.now && it.end > m.now
        txt(it.title, tx, titleBase, 13f, W_MED, if (finished) pal.sub else pal.text, tw)
        txt(subText, tx, titleBase + 4f + sp(11f), 11f, W_REG, if (ongoing) pal.acc else pal.sub, tw)
        zones += Zone(x - 4f, y - 3f, w + 8f, rowH + 6f, Zone.ITEM, it.dayKey, it)
    }

    private fun sub(it: WItem, withDay: Boolean, range: Boolean): String {
        val ongoing = !it.allDay && it.begin <= m.now && it.end > m.now
        val time = when {
            it.holiday -> if (it.dayOff) "Festivo" else "Celebración"
            it.allDay -> "Todo el día"
            ongoing -> if (range && it.endLabel != null) "Ahora · hasta ${it.endLabel}" else "Ahora"
            range && it.endLabel != null -> "${it.beginLabel} – ${it.endLabel}"
            else -> it.beginLabel
        }
        val s = if (withDay) "${it.dayLabel} · $time" else time
        return if (m.showLocation && it.location != null) "$s · ${it.location}" else s
    }

    private fun rowsBottom(items: List<WItem>, x: Float, top: Float, w: Float, bottom: Float, gap: Float, sub: (WItem) -> String): Int {
        val n = fitCount(items.size, bottom - top, gap)
        if (n == 0) return 0
        var y = bottom - (n * rowH + (n - 1) * gap)
        for (i in 0 until n) {
            row(items[i], x, y, w, sub(items[i]))
            y += rowH + gap
        }
        return n
    }

    private fun rowsTop(items: List<WItem>, x: Float, top: Float, w: Float, bottom: Float, gap: Float, sub: (WItem) -> String): Int {
        val n = fitCount(items.size, bottom - top, gap)
        var y = top
        for (i in 0 until n) {
            row(items[i], x, y, w, sub(items[i]))
            y += rowH + gap
        }
        return n
    }

    private fun fitCount(size: Int, avail: Float, gap: Float): Int =
        minOf(size, ((avail + gap) / (rowH + gap)).toInt().coerceAtLeast(0))

    private fun empty(text: String, cx: Float, top: Float, bottom: Float) {
        txt(text, cx, (top + bottom) / 2f + sp(4f), 12f, W_REG, pal.sub, W - 2 * pad, align = 1)
    }

    private fun fit(t: String, size: Float, weight: Int, maxW: Float): String {
        if (maxW <= 4f) return ""
        if (g.measure(t, size, weight) <= maxW) return t
        var s = t
        while (s.isNotEmpty() && g.measure(s.trimEnd() + "…", size, weight) > maxW) s = s.dropLast(1)
        return if (s.isBlank()) "" else s.trimEnd() + "…"
    }

    /** Dibuja texto (tamaño en sp sin escalar). Devuelve el ancho en dp. */
    private fun txt(
        t: String, x: Float, base: Float, size: Float, weight: Int, color: Int,
        maxW: Float = 100000f, align: Int = 0,
    ): Float {
        val sz = sp(size)
        val s = fit(t, sz, weight, maxW)
        if (s.isEmpty()) return 0f
        g.text(s, x, base, sz, weight, color, align)
        return g.measure(s, sz, weight)
    }
}
