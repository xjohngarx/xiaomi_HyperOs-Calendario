package com.hypercal.widget

import android.app.Activity
import android.os.Bundle

/** Actividad invisible que recibe los toques del widget y abre el Calendario de Xiaomi. */
class LaunchActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = Prefs(this)
        val eventId = intent.getLongExtra(EXTRA_EVENT_ID, -1L)
        val time = intent.getLongExtra(EXTRA_TIME, System.currentTimeMillis())
        CalendarLauncher.open(
            this,
            eventId = if (prefs.openEvent) eventId else -1L,
            begin = intent.getLongExtra(EXTRA_BEGIN, time),
            end = intent.getLongExtra(EXTRA_END, time),
            time = time,
        )
        finish()
        overridePendingTransition(0, 0)
    }

    companion object {
        const val EXTRA_EVENT_ID = "event_id"
        const val EXTRA_BEGIN = "begin"
        const val EXTRA_END = "end"
        const val EXTRA_TIME = "time"
    }
}
