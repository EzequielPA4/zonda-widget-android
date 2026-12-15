package io.github.ezequielpa4.zonda.work

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.ezequielpa4.zonda.widget.ZondaWidgetProvider

/** Reinicio, actualización de la app, cambio de hora o de zona horaria: reprograma y redibuja. */
class SystemEventsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_DATE_CHANGED -> {
                Scheduler.ensure(context)
                ZondaWidgetProvider.updateAll(context)
                ZondaWidgetProvider.scheduleMidnight(context)
            }
        }
    }
}
