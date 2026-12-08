package com.hypercal.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.CalendarContract

/** Mantiene el widget al día: cambios en el calendario, medianoche y fin/inicio de eventos. */
object UpdateScheduler {

    private const val JOB_ID = 4217

    fun ensure(ctx: Context) {
        scheduleContentJob(ctx)
    }

    /** Se dispara cuando cambia cualquier dato del Calendario (crear, editar, sincronizar…). */
    fun scheduleContentJob(ctx: Context) {
        if (!CalendarRepo.hasPermission(ctx)) return
        val js = ctx.getSystemService(JobScheduler::class.java) ?: return
        val job = JobInfo.Builder(JOB_ID, ComponentName(ctx, CalendarChangeJob::class.java))
            .addTriggerContentUri(
                JobInfo.TriggerContentUri(
                    CalendarContract.CONTENT_URI,
                    JobInfo.TriggerContentUri.FLAG_NOTIFY_FOR_DESCENDANTS,
                ),
            )
            .setTriggerContentUpdateDelay(1_000)
            .setTriggerContentMaxDelay(5_000)
            .build()
        try {
            js.schedule(job)
        } catch (_: Exception) {
        }
    }

    /** Próximo refresco (medianoche o cuando empieza/termina un evento). */
    fun scheduleRefresh(ctx: Context, at: Long) {
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return
        val t = maxOf(at, System.currentTimeMillis() + 60_000)
        try {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, refreshIntent(ctx))
        } catch (_: Exception) {
        }
    }

    fun cancel(ctx: Context) {
        ctx.getSystemService(JobScheduler::class.java)?.cancel(JOB_ID)
        ctx.getSystemService(AlarmManager::class.java)?.cancel(refreshIntent(ctx))
    }

    private fun refreshIntent(ctx: Context): PendingIntent = PendingIntent.getBroadcast(
        ctx,
        1,
        Intent(ctx, CalendarWidgetProvider::class.java).setAction(WidgetRenderer.ACTION_REFRESH),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
}

class CalendarChangeJob : JobService() {
    override fun onStartJob(params: JobParameters?): Boolean {
        WidgetRenderer.updateAll(applicationContext)
        UpdateScheduler.scheduleContentJob(applicationContext)
        return false
    }

    override fun onStopJob(params: JobParameters?): Boolean = false
}
