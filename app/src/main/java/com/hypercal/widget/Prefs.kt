package com.hypercal.widget

import android.content.Context
import android.content.SharedPreferences

/** Ajustes. La vista es por widget; el resto se comparte. */
class Prefs(context: Context) {

    private val sp: SharedPreferences =
        context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private fun str(key: String, def: String) = sp.getString(key, def) ?: def
    private fun putStr(key: String, v: String) = sp.edit().putString(key, v).apply()
    private fun putInt(key: String, v: Int) = sp.edit().putInt(key, v).apply()
    private fun putBool(key: String, v: Boolean) = sp.edit().putBoolean(key, v).apply()

    /** auto | light | dark */
    var theme: String
        get() = str("theme", "auto")
        set(v) = putStr("theme", v)

    /** hyperos | system | orange | red | green | purple */
    var accent: String
        get() = str("accent", "hyperos")
        set(v) = putStr("accent", v)

    var opacity: Int
        get() = sp.getInt("opacity", 100)
        set(v) = putInt("opacity", v)

    var textScale: Int
        get() = sp.getInt("text_scale", 100)
        set(v) = putInt("text_scale", v)

    /** Vista para widgets nuevos. */
    var defaultStyle: String
        get() = str("default_style", STYLE_DAY)
        set(v) = putStr("default_style", v)

    /** calendar (lunes a domingo) | rolling (hoy + 6 días) */
    var weekType: String
        get() = str("week_type", "calendar")
        set(v) = putStr("week_type", v)

    var showPast: Boolean
        get() = sp.getBoolean("show_past", false)
        set(v) = putBool("show_past", v)

    var showAllDay: Boolean
        get() = sp.getBoolean("show_all_day", true)
        set(v) = putBool("show_all_day", v)

    var showLocation: Boolean
        get() = sp.getBoolean("show_location", false)
        set(v) = putBool("show_location", v)

    var openEvent: Boolean
        get() = sp.getBoolean("open_event", true)
        set(v) = putBool("open_event", v)

    /** Vista diaria: añadir los próximos días cuando hoy queda hueco. */
    var dayShowUpcoming: Boolean
        get() = sp.getBoolean("day_show_upcoming", false)
        set(v) = putBool("day_show_upcoming", v)

    var showHolidays: Boolean
        get() = sp.getBoolean("show_holidays", true)
        set(v) = putBool("show_holidays", v)

    var madridCapital: Boolean
        get() = sp.getBoolean("madrid_capital", false)
        set(v) = putBool("madrid_capital", v)

    var showSanto: Boolean
        get() = sp.getBoolean("show_santo", true)
        set(v) = putBool("show_santo", v)

    /** Tocar la cabecera cambia de vista en lugar de abrir el calendario. */
    var headerToggles: Boolean
        get() = sp.getBoolean("header_toggles", false)
        set(v) = putBool("header_toggles", v)

    /** Calendarios: por defecto se muestran los que el sistema marca como visibles. */
    fun calendarEnabled(id: Long, visibleByDefault: Boolean): Boolean =
        sp.getBoolean("cal_$id", visibleByDefault)

    fun setCalendarEnabled(id: Long, enabled: Boolean) = putBool("cal_$id", enabled)

    fun styleFor(widgetId: Int): String = str("style_$widgetId", defaultStyle)

    fun setStyle(widgetId: Int, style: String) = putStr("style_$widgetId", style)

    fun cycleStyle(widgetId: Int) {
        val i = STYLES.indexOf(styleFor(widgetId))
        setStyle(widgetId, STYLES[(i + 1).mod(STYLES.size)])
    }

    fun clearStyle(widgetId: Int) = sp.edit().remove("style_$widgetId").apply()

    companion object {
        const val STYLE_DAY = Styles.DAY
        const val STYLE_AGENDA = Styles.AGENDA
        const val STYLE_DAYS = Styles.DAYS
        const val STYLE_COMPACT = Styles.COMPACT
        val STYLES = listOf(STYLE_DAY, STYLE_AGENDA, STYLE_DAYS, STYLE_COMPACT)

        fun styleName(s: String) = when (s) {
            STYLE_AGENDA -> "Semanal · Agenda"
            STYLE_DAYS -> "Semanal · Solo días"
            STYLE_COMPACT -> "Semanal · Hoy + semana"
            else -> "Diaria"
        }

        fun styleDesc(s: String) = when (s) {
            STYLE_AGENDA -> "Próximos eventos de la semana agrupados por día"
            STYLE_DAYS -> "La semana grande y despejada, con puntos en los días con eventos"
            STYLE_COMPACT -> "Fecha grande y próximo evento, con la semana en puntos"
            else -> "Fecha grande, santo o festivo, y los próximos eventos"
        }
    }
}
