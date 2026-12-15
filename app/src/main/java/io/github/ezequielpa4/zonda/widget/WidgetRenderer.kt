package io.github.ezequielpa4.zonda.widget

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import android.text.format.DateFormat
import android.util.SizeF
import android.widget.RemoteViews
import io.github.ezequielpa4.zonda.MainActivity
import io.github.ezequielpa4.zonda.R
import io.github.ezequielpa4.zonda.data.WeatherCenter
import io.github.ezequielpa4.zonda.data.WeatherRepository
import io.github.ezequielpa4.zonda.data.WidgetSettings
import io.github.ezequielpa4.zonda.data.WidgetConfig
import io.github.ezequielpa4.zonda.data.AppSettings
import io.github.ezequielpa4.zonda.data.HourFormat
import io.github.ezequielpa4.zonda.data.TapAction
import io.github.ezequielpa4.zonda.data.Units

/**
 * Arma el widget en sus cinco diseños. Android elige cuál mostrar según el espacio, sin despertar la app.
 * Los bitmaps son los mismos objetos en todos los diseños, así no se duplican en memoria.
 */
object WidgetRenderer {

    /** Diseño, tamaño mínimo en dp desde el que se usa, y cuántos de los ocho datos muestra. */
    /** [dark] es el mismo diseño con texto oscuro y sombra clara; [name] sirve para buscar sus textos en [WidgetIds]. */
    private data class Spec(val layout: Int, val dark: Int, val name: String, val minW: Float, val minH: Float, val facts: Int)

    private val SPECS = listOf(
        Spec(R.layout.widget_mini, R.layout.widget_mini_dt, "widget_mini", 100f, 100f, 0),
        Spec(R.layout.widget_small, R.layout.widget_small_dt, "widget_small", 100f, 210f, 2),
        Spec(R.layout.widget_flat, R.layout.widget_flat_dt, "widget_flat", 250f, 60f, 0),
        Spec(R.layout.widget_wide, R.layout.widget_wide_dt, "widget_wide", 250f, 165f, 8),
        Spec(R.layout.widget_tall, R.layout.widget_tall_dt, "widget_tall", 100f, 280f, 4),
        Spec(R.layout.widget_large, R.layout.widget_large_dt, "widget_large", 250f, 330f, 8),
    )

    private val FACT_IDS = listOf(
        R.id.f1_label to R.id.f1_value, R.id.f2_label to R.id.f2_value, R.id.f3_label to R.id.f3_value, R.id.f4_label to R.id.f4_value,
        R.id.f5_label to R.id.f5_value, R.id.f6_label to R.id.f6_value, R.id.f7_label to R.id.f7_value, R.id.f8_label to R.id.f8_value,
    )

    fun build(context: Context, widgetId: Int, now: Long = System.currentTimeMillis()): RemoteViews =
        RemoteViews(sized(context, widgetId, now).toMap())

    /** Un solo diseño para la vista previa de la configuración: el que corresponde a ese tamaño en dp. */
    fun preview(context: Context, widgetId: Int, cfg: WidgetConfig, wDp: Float, hDp: Float, now: Long = System.currentTimeMillis()): RemoteViews {
        val all = sized(context, widgetId, now, cfg, interactive = false)
        return all.filter { it.first.width <= wDp && it.first.height <= hDp }.maxByOrNull { it.first.width * it.first.height }?.second
            ?: all.first().second
    }

    /** Los cinco diseños con el tamaño desde el que se usa cada uno. */
    fun sized(
        context: Context, widgetId: Int, now: Long = System.currentTimeMillis(),
        cfg: WidgetConfig = WidgetSettings(context).get(widgetId), interactive: Boolean = true,
    ): List<Pair<SizeF, RemoteViews>> {
        val units = AppSettings(context).units
        val theme = WidgetTheme.resolve(context, cfg)
        val place = cfg.place
        val forecast = WeatherCenter.store(context).loadForecast(place.key)?.let { WeatherRepository.savedForHour(it, now) }
        val is24 = when (units.hour) { HourFormat.AUTO -> DateFormat.is24HourFormat(context); HourFormat.H24 -> true; HourFormat.H12 -> false }
        val c = WidgetContent.build(context, place, forecast, now, is24, units).let {
            // Con "mi ubicación", un símbolo antes del nombre del lugar.
            if (cfg.useLocation) it.copy(place = "⌖ ${it.place}", placeLine = "⌖ ${it.placeLine}") else it
        }
        val dm = context.resources.displayMetrics
        val d = dm.density
        val icon = Painter.weatherIcon(c.condition, c.night, theme, Painter.dp(40f, d))
        val moon = Painter.moonDisc(c.moonLit, c.moonLitOnRight, theme, Painter.dp(40f, d))
        val arc = Painter.sunArc(c.today, now, theme, Painter.dp(180f, d), Painter.dp(60f, d), d)
        val clicks = if (interactive) Clicks(context, widgetId) else null
        return SPECS.map { spec -> SizeF(spec.minW, spec.minH) to one(context, spec, c, theme, icon, moon, arc, clicks, cfg, units) }
    }

    private fun one(
        context: Context, spec: Spec, c: WidgetContent, theme: WidgetTheme,
        icon: android.graphics.Bitmap, moon: android.graphics.Bitmap, arc: android.graphics.Bitmap, clicks: Clicks?,
        cfg: WidgetConfig, units: Units,
    ): RemoteViews {
        val v = RemoteViews(context.packageName, if (theme.darkText) spec.dark else spec.layout)
        paint(v, spec, theme)
        val has = when (spec.layout) {
            R.layout.widget_mini, R.layout.widget_small -> setOf(R.id.date, R.id.icon, R.id.temp, R.id.place_line)
            R.layout.widget_flat -> setOf(R.id.date, R.id.icon, R.id.temp, R.id.place_line)
            R.layout.widget_wide -> setOf(R.id.date, R.id.state, R.id.icon, R.id.temp, R.id.place_line, R.id.sun_arc, R.id.rise, R.id.set, R.id.moon, R.id.moon_pct)
            R.layout.widget_tall -> setOf(R.id.date, R.id.icon, R.id.temp, R.id.state, R.id.place_line, R.id.sun_arc, R.id.rise, R.id.set, R.id.moon, R.id.moon_phase, R.id.moon_pct)
            else -> setOf(R.id.date_long, R.id.icon, R.id.temp, R.id.state, R.id.place_line, R.id.sun_arc, R.id.sun_title, R.id.rise, R.id.set,
                R.id.moon, R.id.moon_pct, R.id.moon_phase, R.id.moon_full, R.id.moon_rise, R.id.moon_set)
        }
        fun text(id: Int, s: CharSequence) { if (id in has) v.setTextViewText(id, s) }
        text(R.id.date, c.dateShort)
        text(R.id.date_long, c.dateLong)
        text(R.id.temp, c.temp)
        text(R.id.state, c.state)
        // En el chico y el bajo no hay línea de estado: si el dato es viejo, se avisa junto al lugar.
        text(R.id.place_line, if (R.id.state !in has && c.state != c.conditionText) "${c.place} · ${c.state}" else c.placeLine)
        text(R.id.sun_title, c.sunTitle)
        text(R.id.rise, "↑ ${c.rise}")
        text(R.id.set, "↓ ${c.set}")
        text(R.id.moon_pct, when (spec.layout) { R.layout.widget_wide -> "${c.moonPercent} ${c.moonPhase.lowercase()}"; else -> c.moonPercent })
        text(R.id.moon_phase, c.moonPhase)
        text(R.id.moon_full, c.moonFull)
        text(R.id.moon_rise, "↑ ${c.moonRise}")
        text(R.id.moon_set, "↓ ${c.moonSet}")
        FACT_IDS.take(spec.facts).forEachIndexed { i, (l, val_) -> v.setTextViewText(l, c.facts[i].first); v.setTextViewText(val_, c.facts[i].second) }
        v.setImageViewBitmap(R.id.icon, icon)
        v.setContentDescription(R.id.icon, c.describeSky)
        if (R.id.moon in has) { v.setImageViewBitmap(R.id.moon, moon); v.setContentDescription(R.id.moon, c.describeMoon) }
        if (R.id.sun_arc in has) { v.setImageViewBitmap(R.id.sun_arc, arc); v.setContentDescription(R.id.sun_arc, c.describeSun) }

        if (units.hour != HourFormat.AUTO) {
            val fmt = if (units.hour == HourFormat.H24) "H:mm" else "h:mm"
            v.setCharSequence(R.id.clock, "setFormat12Hour", fmt)
            v.setCharSequence(R.id.clock, "setFormat24Hour", fmt)
        }
        // Toques: de fábrica hora → alarmas, fecha → calendario, clima → app; la ruedita siempre actualiza.
        if (clicks != null) {
            clicks.of(cfg.tapClock)?.let { v.setOnClickPendingIntent(R.id.clock, it) }
            clicks.of(cfg.tapDate)?.let { v.setOnClickPendingIntent(if (R.id.date_long in has) R.id.date_long else R.id.date, it) }
            clicks.of(cfg.tapWeather)?.let { p -> listOf(R.id.icon, R.id.temp, R.id.state, R.id.place_line).filter { it in has }.forEach { v.setOnClickPendingIntent(it, p) } }
            v.setOnClickPendingIntent(R.id.refresh, clicks.refresh)
            // Recién tocada la ruedita: gira hasta que llega el dato (o hasta que pasa el tiempo máximo).
            // Siempre se fijan las dos: el lanzador reaplica sobre las vistas que ya tiene.
            val spinning = Refreshing.active(context)
            v.setViewVisibility(R.id.refresh, if (spinning) android.view.View.INVISIBLE else android.view.View.VISIBLE)
            v.setViewVisibility(R.id.refreshing, if (spinning) android.view.View.VISIBLE else android.view.View.GONE)
        }
        return v
    }

    /** Tema: fondo con su opacidad, paneles y color de cada texto. */
    private fun paint(v: RemoteViews, spec: Spec, theme: WidgetTheme) {
        v.setImageViewResource(R.id.bg, theme.background)
        v.setInt(R.id.bg, "setImageAlpha", theme.backgroundAlpha)
        val panes = when (spec.layout) {
            R.layout.widget_wide -> listOf(R.id.pane_grid)
            R.layout.widget_large -> listOf(R.id.pane_grid, R.id.pane_sun, R.id.pane_moon)
            else -> emptyList()
        }
        panes.forEach { v.setInt(it, "setBackgroundResource", theme.pane) }
        if (spec.layout == R.layout.widget_tall) v.setInt(R.id.divider, "setBackgroundColor", theme.rim)
        v.setInt(R.id.refresh, "setColorFilter", theme.ink)
        v.setColorStateList(R.id.refreshing, "setIndeterminateTintList", android.content.res.ColorStateList.valueOf(theme.ink))
        val ids = WidgetIds.BY_LAYOUT.getValue(spec.name)
        if (theme.inkRes != 0) {
            ids.ink.forEach { v.setColorStateList(it, "setTextColor", theme.inkRes) }
            ids.soft.forEach { v.setColorStateList(it, "setTextColor", theme.softRes) }
        } else {
            ids.ink.forEach { v.setTextColor(it, theme.ink) }
            ids.soft.forEach { v.setTextColor(it, theme.soft) }
        }
    }

    /** Las acciones de los toques. Si el teléfono no tiene app para un destino, se abre ZONDA. */
    private class Clicks(context: Context, id: Int) {
        private val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        private val appIntent = Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        private fun orApp(context: Context, i: Intent) =
            if (i.resolveActivity(context.packageManager) != null) i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) else appIntent

        val app: PendingIntent = PendingIntent.getActivity(context, id * 10 + 1, appIntent, flags)
        val alarms: PendingIntent = PendingIntent.getActivity(context, id * 10 + 2, orApp(context, Intent(AlarmClock.ACTION_SHOW_ALARMS)), flags)
        val calendar: PendingIntent = PendingIntent.getActivity(context, id * 10 + 3,
            orApp(context, Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR)), flags)
        val refresh: PendingIntent = PendingIntent.getBroadcast(context, id * 10 + 4,
            Intent(context, ZondaWidgetProvider::class.java).setAction(ZondaWidgetProvider.ACTION_REFRESH)
                .setComponent(ComponentName(context, ZondaWidgetProvider::class.java)), flags)

        fun of(a: TapAction): PendingIntent? = when (a) {
            TapAction.ALARMS -> alarms; TapAction.CALENDAR -> calendar; TapAction.APP -> app
            TapAction.REFRESH -> refresh; TapAction.NONE -> null
        }
    }

}
