package io.github.ezequielpa4.zonda.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import io.github.ezequielpa4.zonda.R

/**
 * Widget mínimo de la etapa 1: hora y fecha con TextClock, sin trabajo en segundo plano.
 * La hora avanza sola en el launcher, así que esta clase solo arma la vista una vez.
 */
class ZondaWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { id -> manager.updateAppWidget(id, build(context)) }
    }

    companion object {
        fun build(context: Context): RemoteViews = RemoteViews(context.packageName, R.layout.widget_minimal)
    }
}
