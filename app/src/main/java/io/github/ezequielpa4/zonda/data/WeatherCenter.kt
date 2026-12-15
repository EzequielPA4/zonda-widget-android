package io.github.ezequielpa4.zonda.data

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import io.github.ezequielpa4.zonda.BuildConfig
import io.github.ezequielpa4.zonda.data.source.MetNorwaySource
import io.github.ezequielpa4.zonda.data.source.OpenMeteoSource
import io.github.ezequielpa4.zonda.data.source.UrlConnectionClient
import io.github.ezequielpa4.zonda.widget.ZondaWidgetProvider
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Une las fuentes, el guardado y los widgets. Una sola instancia por proceso. */
object WeatherCenter {
    private val lock = Mutex()
    @Volatile private var repo: WeatherRepository? = null
    @Volatile private var store: FileStore? = null

    fun store(context: Context): FileStore = store ?: synchronized(this) {
        store ?: FileStore(context.applicationContext).also { store = it }
    }

    fun repository(context: Context): WeatherRepository = repo ?: synchronized(this) {
        repo ?: run {
            val http = UrlConnectionClient()
            val st = store(context)
            WeatherRepository(
                primary = OpenMeteoSource(http),
                backup = MetNorwaySource(http, BuildConfig.MET_USER_AGENT) { p ->
                    st.loadForecast(p.key)?.zoneId ?: java.util.TimeZone.getDefault().id
                },
                store = st,
            ).also { repo = it }
        }
    }

    fun widgetIds(context: Context): IntArray =
        AppWidgetManager.getInstance(context).getAppWidgetIds(ComponentName(context, ZondaWidgetProvider::class.java))

    /** Lugares de todos los widgets, sin repetir: una consulta por ciudad aunque haya varios widgets. */
    fun places(context: Context): List<Place> {
        val s = WidgetSettings(context)
        val list = widgetIds(context).map { s.get(it).place }
        return (list.ifEmpty { listOf(DEFAULT_PLACE) }).distinctBy { it.key }
    }

    suspend fun refresh(context: Context, trigger: Trigger): WeatherRepository.Outcome = lock.withLock {
        val ctx = context.applicationContext
        val places = places(ctx)
        val now = System.currentTimeMillis()
        val status = store(ctx).loadStatus()
        val today = java.time.LocalDate.now().let { it.year * 10000 + it.monthValue * 100 + it.dayOfMonth }
        val callsToday = if (status.callsDay == today) status.callsToday else 0
        val manualTooSoon = trigger == Trigger.MANUAL_REFRESH && callsToday >= WeatherConfig.MANUAL_FREE_CALLS &&
            status.lastSuccessAt?.let { now - it < WeatherConfig.MANUAL_MIN_AGE_MS } == true
        // Al abrir la app no se vuelve a consultar si el dato tiene menos de 15 minutos.
        val openFresh = trigger == Trigger.APP_OPEN &&
            status.lastSuccessAt?.let { now - it < 15 * 60_000L } == true
        // Un lugar nuevo, sin datos guardados, se consulta siempre.
        val missing = places.any { store(ctx).loadForecast(it.key) == null }
        val out = if (!missing && (manualTooSoon || openFresh)) {
            WeatherRepository.Outcome(emptyMap(), status.currentSource, false, null)
        } else {
            if (trigger == Trigger.MANUAL_REFRESH) store(ctx).saveStatus(status.copy(lastManualNetworkAt = now))
            repository(ctx).refresh(places, trigger)
        }
        store(ctx).keepOnly(places.map { it.key }.toSet())
        io.github.ezequielpa4.zonda.widget.Refreshing.stop(ctx)
        ZondaWidgetProvider.updateAll(ctx)
        out
    }
}
