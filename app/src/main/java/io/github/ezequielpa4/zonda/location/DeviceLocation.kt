package io.github.ezequielpa4.zonda.location

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import io.github.ezequielpa4.zonda.data.Localities
import io.github.ezequielpa4.zonda.data.Place
import io.github.ezequielpa4.zonda.data.WeatherCenter
import io.github.ezequielpa4.zonda.data.WidgetSettings
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/**
 * "Mi ubicación": solo ubicación aproximada, del propio Android (sin servicios de Google).
 * Se pide una vez al abrir la app; no queda el GPS encendido ni se sigue en segundo plano.
 * Las coordenadas se redondean a dos decimales y solo se guarda la última, dentro del lugar del widget.
 * Nunca se escriben en los registros.
 */
object DeviceLocation {
    /** Si la persona se movió menos que esto, se sigue usando el lugar guardado y no se consulta de nuevo. */
    const val MOVE_KM = 10.0

    fun granted(context: Context) =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    fun enabled(context: Context) = context.getSystemService(LocationManager::class.java).isLocationEnabled

    private val PROVIDERS = listOf(LocationManager.FUSED_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)

    private fun newestKnown(lm: LocationManager): Location? = PROVIDERS.mapNotNull {
        try { lm.getLastKnownLocation(it) } catch (e: SecurityException) { null } catch (e: IllegalArgumentException) { null }
    }.maxByOrNull { it.elapsedRealtimeNanos }

    private fun rounded(l: Location) = Place.of("", l.latitude, l.longitude).let { p -> p.latitude to p.longitude }

    /** La última ubicación que el teléfono ya conoce: instantánea, sin encender nada. */
    fun lastKnown(context: Context): Pair<Double, Double>? {
        if (!granted(context)) return null
        val lm = context.getSystemService(LocationManager::class.java)
        if (!lm.isLocationEnabled) return null
        return newestKnown(lm)?.let(::rounded)
    }

    /**
     * Ubicación actual aproximada. Si el teléfono conoce una de los últimos 10 minutos, se usa esa;
     * si no, se pide una nueva (hasta 10 segundos) y, si no llega, la última conocida.
     * null si no hay permiso o el teléfono no la da.
     */
    suspend fun current(context: Context): Pair<Double, Double>? {
        if (!granted(context)) return null
        val lm = context.getSystemService(LocationManager::class.java)
        if (!lm.isLocationEnabled) return null
        newestKnown(lm)?.takeIf { (android.os.SystemClock.elapsedRealtimeNanos() - it.elapsedRealtimeNanos) < 10 * 60_000_000_000L }
            ?.let { return rounded(it) }
        val provider = PROVIDERS.firstOrNull { runCatching { lm.isProviderEnabled(it) }.getOrDefault(false) } ?: return null
        val loc: Location? = try {
            withTimeoutOrNull(10_000) {
                suspendCancellableCoroutine { cont ->
                    val cancel = CancellationSignal()
                    cont.invokeOnCancellation { cancel.cancel() }
                    lm.getCurrentLocation(provider, cancel, context.mainExecutor) { cont.resume(it) }
                }
            } ?: newestKnown(lm)
        } catch (e: SecurityException) { null }
        return loc?.let(::rounded)
    }

    /**
     * Actualiza el lugar de los widgets que usan "mi ubicación". Devuelve true si alguno cambió de lugar.
     * Si no hay ubicación, quedan con el último lugar guardado, que se ve en el widget por su nombre.
     */
    suspend fun updateWidgets(context: Context): Boolean {
        val s = WidgetSettings(context)
        val ids = WeatherCenter.widgetIds(context).filter { s.get(it).useLocation }
        if (ids.isEmpty()) return false
        val (lat, lon) = current(context) ?: return false
        var changed = false
        for (id in ids) {
            val cfg = s.get(id)
            if (Localities.km(cfg.place.latitude, cfg.place.longitude, lat, lon) < MOVE_KM && cfg.place.name.isNotBlank()) continue
            val near = Localities.nearest(context, lat, lon)
            val place = Place.of(near?.name ?: "", lat, lon, near?.admin, near?.countryName())
            s.set(id, cfg.copy(place = place))
            changed = true
        }
        return changed
    }
}
