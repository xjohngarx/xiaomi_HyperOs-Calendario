package com.hypercal.widget

import android.content.Context
import android.content.SharedPreferences

/** Ajustes del widget (compartidos por todos los widgets, salvo el modo, que es por widget). */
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

    /** Opacidad del fondo, 0..100 */
    var opacity: Int
        get() = sp.getInt("opacity", 100)
        set(v) = putInt("opacity", v)

    /** Escala de texto en %, 80..140 */
    var textScale: Int
        get() = sp.getInt("text_scale", 100)
        set(v) = putInt("text_scale", v)

    /** day | week */
    var defaultMode: String
        get() = str("default_mode", MODE_DAY)
        set(v) = putStr("default_mode", v)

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
        get() = sp.getBoolean("show_location", true)
        set(v) = putBool("show_location", v)

    var showWeekStrip: Boolean
        get() = sp.getBoolean("show_week_strip", true)
        set(v) = putBool("show_week_strip", v)

    /** Al pulsar un evento: abrir el evento (true) o el día (false). */
    var openEvent: Boolean
        get() = sp.getBoolean("open_event", true)
        set(v) = putBool("open_event", v)

    var hiddenCalendars: Set<String>
        get() = sp.getStringSet("hidden_calendars", emptySet())?.toSet() ?: emptySet()
        set(v) = sp.edit().putStringSet("hidden_calendars", v.toSet()).apply()

    fun modeFor(widgetId: Int): String = str("mode_$widgetId", defaultMode)

    fun toggleMode(widgetId: Int) {
        putStr("mode_$widgetId", if (modeFor(widgetId) == MODE_WEEK) MODE_DAY else MODE_WEEK)
    }

    fun clearMode(widgetId: Int) = sp.edit().remove("mode_$widgetId").apply()

    fun clearAllModes() {
        val e = sp.edit()
        sp.all.keys.filter { it.startsWith("mode_") }.forEach { e.remove(it) }
        e.apply()
    }

    companion object {
        const val MODE_DAY = "day"
        const val MODE_WEEK = "week"
    }
}
