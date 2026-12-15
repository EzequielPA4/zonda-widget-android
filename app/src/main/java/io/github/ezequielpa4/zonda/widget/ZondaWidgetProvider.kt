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
import io.github.ezequielpa4.zonda.data.WeatherCenter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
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
     * La ruedita actualiza en el momento, sin esperar a que el sistema programe la tarea:
     * con la app cerrada, Android podía demorar esa tarea mucho tiempo.
     * Si no termina a tiempo, queda programada como respaldo.
     */
    private fun refreshNow(context: Context) {
        val pending = goAsync()
        val app = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val done = withTimeoutOrNull(REFRESH_BUDGET_MS) { WeatherCenter.refresh(app, Trigger.MANUAL_REFRESH) }
                if (done == null) Scheduler.runNow(app, Trigger.MANUAL_REFRESH)
            } catch (e: Exception) {
                Scheduler.runNow(app, Trigger.MANUAL_REFRESH)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        /** Tiempo máximo dentro del toque. Android corta un receptor a los 60 s; queda margen. */
        private const val REFRESH_BUDGET_MS = 40_000L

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
