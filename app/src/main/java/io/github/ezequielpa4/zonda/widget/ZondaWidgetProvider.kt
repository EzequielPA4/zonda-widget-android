package io.github.ezequielpa4.zonda.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import io.github.ezequielpa4.zonda.data.Trigger
import io.github.ezequielpa4.zonda.data.WidgetSettings
import io.github.ezequielpa4.zonda.work.Scheduler
import java.time.LocalDate
import java.time.ZoneId

class ZondaWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { manager.updateAppWidget(it, WidgetRenderer.build(context, it)) }
        scheduleMidnight(context)
        Scheduler.ensure(context)
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, newOptions: Bundle) {
        manager.updateAppWidget(id, WidgetRenderer.build(context, id))
    }

    override fun onDeleted(context: Context, ids: IntArray) {
        val s = WidgetSettings(context)
        ids.forEach(s::remove)
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_REFRESH -> refreshNow(context)
            ACTION_MIDNIGHT -> { updateAll(context); scheduleMidnight(context) }
            else -> super.onReceive(context, intent)
        }
    }

    /**
     * La ruedita pide una actualización inmediata a WorkManager con internet como condición.
     * Con la app cerrada, Android solo le da red a una tarea programada así; desde el toque mismo no hay red.
     */
    private fun refreshNow(context: Context) {
        // Se ve al instante que se tocó: la ruedita pasa a girar.
        Refreshing.start(context)
        updateAll(context)
        Scheduler.runNow(context, Trigger.MANUAL_REFRESH)
        Scheduler.redrawLater(context, Refreshing.MAX_MS)
    }

    companion object {

        const val ACTION_REFRESH = "io.github.ezequielpa4.zonda.action.REFRESH"
        const val ACTION_MIDNIGHT = "io.github.ezequielpa4.zonda.action.MIDNIGHT"

        fun updateAll(context: Context) {
            val m = AppWidgetManager.getInstance(context)
            m.getAppWidgetIds(ComponentName(context, ZondaWidgetProvider::class.java))
                .forEach { m.updateAppWidget(it, WidgetRenderer.build(context, it)) }
        }

        /**
         * La hora avanza sola (TextClock), pero la fecha con mayúscula es texto: se redibuja a la medianoche
         * con una alarma inexacta, que no despierta al teléfono ni pide permiso de alarmas exactas.
         */
        fun scheduleMidnight(context: Context) {
            val am = context.getSystemService(AlarmManager::class.java)
            val zone = ZoneId.systemDefault()
            val next = LocalDate.now(zone).plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
            val pi = PendingIntent.getBroadcast(context, 99,
                Intent(context, ZondaWidgetProvider::class.java).setAction(ACTION_MIDNIGHT),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            am.setWindow(AlarmManager.RTC, next, 60_000L, pi)
        }
    }
}
