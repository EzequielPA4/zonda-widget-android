package io.github.ezequielpa4.zonda.data

/** Reglas de uso de los proveedores, en un solo lugar. */
object WeatherConfig {
    /**
     * Interruptor único: MET Norway en las actualizaciones en segundo plano.
     * Sus términos piden que una app móvil no baje datos mientras no está en uso.
     * Queda apagado hasta tener su autorización por escrito.
     */
    const val MET_NORWAY_IN_BACKGROUND = false

    /** Cada cuánto se actualiza solo, como mínimo. */
    const val UPDATE_EVERY_MINUTES = 60L
    /** Espera antes de reintentar Open-Meteo una vez. */
    const val RETRY_DELAY_MS = 3_000L
    /** Tiempo máximo de una consulta completa, contando la lectura de la respuesta. */
    const val REQUEST_TIMEOUT_MS = 25_000L
    /** Desde cuándo el widget muestra la antigüedad del dato. */
    const val SHOW_AGE_AFTER_MS = 2 * 3_600_000L
    /** Sin datos nuevos durante este tiempo, la app reprograma la actualización. */
    const val SELF_HEAL_AFTER_MS = 3 * 3_600_000L
    /** Cuánto se guarda del pronóstico por hora. */
    const val KEEP_FORECAST_HOURS = 72
    /** Consultas del día en que refrescar es libre. Desde ahí rige [MANUAL_MIN_AGE_MS]. */
    const val MANUAL_FREE_CALLS = 32
    /** Pasadas las consultas libres, al tocar refrescar con un dato más nuevo que esto se muestra lo guardado. */
    const val MANUAL_MIN_AGE_MS = 10 * 60_000L
    /** Tope de consultas a proveedores por teléfono y por día (cada reintento cuenta). */
    const val DAILY_CALL_CAP = 72
    /** Reintentos automáticos seguidos como máximo, con espera creciente. */
    const val MAX_RETRIES = 5
}
