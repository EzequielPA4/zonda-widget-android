package io.github.ezequielpa4.zonda.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import io.github.ezequielpa4.zonda.MainActivity
import io.github.ezequielpa4.zonda.R
import io.github.ezequielpa4.zonda.data.Forecast
import io.github.ezequielpa4.zonda.data.Source
import io.github.ezequielpa4.zonda.data.Trigger
import io.github.ezequielpa4.zonda.data.WeatherCenter
import io.github.ezequielpa4.zonda.data.WeatherConfig
import io.github.ezequielpa4.zonda.data.WidgetSettings
import io.github.ezequielpa4.zonda.work.Scheduler
import kotlin.math.roundToInt

class ZondaWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { manager.updateAppWidget(it, build(context, it)) }
        Scheduler.ensure(context)
    }

    override fun onDeleted(context: Context, ids: IntArray) {
        val s = WidgetSettings(context)
        ids.forEach(s::remove)
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_REFRESH) Scheduler.runNow(context, Trigger.MANUAL_REFRESH) else super.onReceive(context, intent)
    }

    companion object {
        const val ACTION_REFRESH = "io.github.ezequielpa4.zonda.action.REFRESH"

        fun updateAll(context: Context) {
            val m = AppWidgetManager.getInstance(context)
            m.getAppWidgetIds(ComponentName(context, ZondaWidgetProvider::class.java))
                .forEach { m.updateAppWidget(it, build(context, it)) }
        }

        /** Siempre dibuja algo: el dato guardado, o el nombre del lugar mientras llega el primero. */
        fun build(context: Context, id: Int = 0): RemoteViews {
            val v = RemoteViews(context.packageName, R.layout.widget_minimal)
            val place = WidgetSettings(context).get(id).place
            v.setTextViewText(R.id.place, place.name)
            val f = WeatherCenter.repository(context).cached(place)
            if (f != null) {
                v.setTextViewText(R.id.weather, context.getString(R.string.widget_temp_condition,
                    f.current.temperature.roundToInt(), context.getString(f.current.condition.label)))
                v.setTextViewText(R.id.status, status(context, f))
            } else {
                v.setTextViewText(R.id.weather, context.getString(R.string.widget_waiting))
                v.setTextViewText(R.id.status, "")
            }
            v.setOnClickPendingIntent(R.id.refresh, PendingIntent.getBroadcast(context, 0,
                Intent(context, ZondaWidgetProvider::class.java).setAction(ACTION_REFRESH),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
            v.setOnClickPendingIntent(R.id.weather, PendingIntent.getActivity(context, 1,
                Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE))
            return v
        }

        private fun status(context: Context, f: Forecast): String {
            val age = System.currentTimeMillis() - f.fetchedAt
            return when {
                f.source == Source.SAVED_FORECAST -> context.getString(R.string.widget_forecast_saved)
                age > WeatherConfig.SHOW_AGE_AFTER_MS -> context.getString(R.string.widget_age_hours, (age / 3_600_000L).toInt())
                else -> ""
            }
        }
    }
}
