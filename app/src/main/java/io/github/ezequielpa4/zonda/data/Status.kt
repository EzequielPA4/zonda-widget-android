package io.github.ezequielpa4.zonda.data

import io.github.ezequielpa4.zonda.data.source.FetchError
import kotlinx.serialization.Serializable

/** Estado de las actualizaciones, para el diagnóstico. No guarda coordenadas. */
@Serializable
data class UpdateStatus(
    val lastSuccessAt: Long? = null,
    val lastAttemptAt: Long? = null,
    val lastError: FetchError? = null,
    val lastErrorAt: Long? = null,
    /** Qué proveedor falló la última vez, para explicarlo. */
    val lastErrorSource: Source? = null,
    val currentSource: Source? = null,
    val consecutiveFailures: Int = 0,
    val lastManualNetworkAt: Long? = null,
    /** Contadores desde la instalación, para la prueba de 48 horas. */
    val runsTotal: Int = 0,
    val runsOk: Int = 0,
    val runsBackground: Int = 0,
    /** Día local (aaaammdd) y consultas a proveedores hechas ese día, para el tope diario. */
    val callsDay: Int = 0,
    val callsToday: Int = 0,
    /** Veces que se llegó al tope diario, para el diagnóstico. */
    val capHits: Int = 0,
)

/** Por qué se pide una actualización. Define si se puede usar MET Norway. */
enum class Trigger { APP_OPEN, MANUAL_REFRESH, BACKGROUND }
