package com.hypercal.widget

import java.time.LocalDate

data class Holiday(val name: String, val dayOff: Boolean)

/**
 * Festivos de España y de la Comunidad de Madrid.
 * 2026 y 2027 siguen los decretos oficiales (Decreto 75/2025 y Decreto 82/2026 del BOCM).
 * Para otros años se usa una regla general (festivos nacionales + Jueves Santo + 2 de mayo).
 */
object Holidays {

    private val cache = HashMap<String, Map<LocalDate, Holiday>>()

    fun get(date: LocalDate, madridCapital: Boolean): Holiday? = forYear(date.year, madridCapital)[date]

    @Synchronized
    fun forYear(year: Int, madridCapital: Boolean): Map<LocalDate, Holiday> =
        cache.getOrPut("$year-$madridCapital") { build(year, madridCapital) }

    private fun build(y: Int, capital: Boolean): Map<LocalDate, Holiday> {
        val m = LinkedHashMap<LocalDate, Holiday>()
        fun off(d: LocalDate, n: String) { m[d] = Holiday(n, true) }
        fun off(mo: Int, d: Int, n: String) = off(LocalDate.of(y, mo, d), n)
        fun cel(d: LocalDate, n: String) { if (!m.containsKey(d)) m[d] = Holiday(n, false) }
        fun cel(mo: Int, d: Int, n: String) = cel(LocalDate.of(y, mo, d), n)

        val easter = easter(y)
        when (y) {
            2026 -> {
                off(1, 1, "Año Nuevo")
                off(1, 6, "Epifanía del Señor")
                off(easter.minusDays(3), "Jueves Santo")
                off(easter.minusDays(2), "Viernes Santo")
                off(5, 1, "Fiesta del Trabajo")
                off(5, 2, "Fiesta de la Comunidad de Madrid")
                off(8, 15, "Asunción de la Virgen")
                off(10, 12, "Fiesta Nacional de España")
                cel(11, 1, "Todos los Santos")
                off(11, 2, "Traslado de Todos los Santos")
                cel(12, 6, "Día de la Constitución")
                off(12, 7, "Traslado del Día de la Constitución")
                off(12, 8, "Inmaculada Concepción")
                off(12, 25, "Navidad")
            }
            2027 -> {
                off(1, 1, "Año Nuevo")
                off(1, 6, "Epifanía del Señor")
                off(3, 19, "San José")
                off(easter.minusDays(3), "Jueves Santo")
                off(easter.minusDays(2), "Viernes Santo")
                off(5, 1, "Fiesta del Trabajo")
                cel(5, 2, "Fiesta de la Comunidad de Madrid")
                cel(8, 15, "Asunción de la Virgen")
                off(8, 16, "Traslado de la Asunción")
                off(10, 12, "Fiesta Nacional de España")
                off(11, 1, "Todos los Santos")
                off(12, 6, "Día de la Constitución")
                off(12, 8, "Inmaculada Concepción")
                off(12, 25, "Navidad")
            }
            else -> {
                off(1, 1, "Año Nuevo")
                off(1, 6, "Epifanía del Señor")
                off(easter.minusDays(3), "Jueves Santo")
                off(easter.minusDays(2), "Viernes Santo")
                off(5, 1, "Fiesta del Trabajo")
                off(5, 2, "Fiesta de la Comunidad de Madrid")
                off(8, 15, "Asunción de la Virgen")
                off(10, 12, "Fiesta Nacional de España")
                off(11, 1, "Todos los Santos")
                off(12, 6, "Día de la Constitución")
                off(12, 8, "Inmaculada Concepción")
                off(12, 25, "Navidad")
            }
        }
        if (capital) {
            off(5, 15, "San Isidro")
            off(11, 9, "Virgen de la Almudena")
        }
        cel(easter, "Domingo de Resurrección")
        cel(12, 24, "Nochebuena")
        cel(12, 31, "Nochevieja")
        return m
    }

    /** Domingo de Pascua (algoritmo gregoriano anónimo). */
    fun easter(y: Int): LocalDate {
        val a = y % 19
        val b = y / 100
        val c = y % 100
        val d = b / 4
        val e = b % 4
        val f = (b + 8) / 25
        val g = (b - f + 1) / 3
        val h = (19 * a + b - d - g + 15) % 30
        val i = c / 4
        val k = c % 4
        val l = (32 + 2 * e + 2 * i - h - k) % 7
        val m = (a + 11 * h + 22 * l) / 451
        val month = (h + l - 7 * m + 114) / 31
        val day = ((h + l - 7 * m + 114) % 31) + 1
        return LocalDate.of(y, month, day)
    }
}
