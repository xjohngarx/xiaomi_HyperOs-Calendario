package com.hypercal.widget

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import android.widget.Toast

/** Abre el Calendario de Xiaomi (paquete com.android.calendar en HyperOS). */
object CalendarLauncher {

    const val XIAOMI_CALENDAR = "com.android.calendar"

    fun open(ctx: Context, eventId: Long, begin: Long, end: Long, time: Long) {
        val candidates = ArrayList<Intent>()

        if (eventId > 0) {
            val uri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId)
            candidates += Intent(Intent.ACTION_VIEW, uri)
                .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, begin)
                .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, end)
                .setPackage(XIAOMI_CALENDAR)
        }

        val dayUri = CalendarContract.CONTENT_URI.buildUpon()
            .appendPath("time")
            .appendPath(time.toString())
            .build()
        candidates += Intent(Intent.ACTION_VIEW, dayUri).setPackage(XIAOMI_CALENDAR)

        ctx.packageManager.getLaunchIntentForPackage(XIAOMI_CALENDAR)?.let { candidates += it }

        // Último recurso: cualquier app de calendario.
        candidates += Intent(Intent.ACTION_VIEW, dayUri)

        for (intent in candidates) {
            try {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                ctx.startActivity(intent)
                return
            } catch (_: Exception) {
            }
        }
        Toast.makeText(ctx, "No se encontró el Calendario de Xiaomi", Toast.LENGTH_SHORT).show()
    }
}
