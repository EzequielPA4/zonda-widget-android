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

    /** Ubicación actual aproximada, o la última conocida; null si no hay permiso o el teléfono no la da. */
    suspend fun current(context: Context): Pair<Double, Double>? {
        if (!granted(context)) return null
        val lm = context.getSystemService(LocationManager::class.java)
        if (!lm.isLocationEnabled) return null
        val provider = listOf(LocationManager.FUSED_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
            .firstOrNull { runCatching { lm.isProviderEnabled(it) }.getOrDefault(false) } ?: return null
        val loc: Location? = try {
            withTimeoutOrNull(15_000) {
                suspendCancellableCoroutine { cont ->
                    val cancel = CancellationSignal()
                    cont.invokeOnCancellation { cancel.cancel() }
                    lm.getCurrentLocation(provider, cancel, context.mainExecutor) { cont.resume(it) }
                }
            } ?: lm.getLastKnownLocation(provider)
        } catch (e: SecurityException) { null }
        return loc?.let { Place.of("", it.latitude, it.longitude).let { p -> p.latitude to p.longitude } }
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
