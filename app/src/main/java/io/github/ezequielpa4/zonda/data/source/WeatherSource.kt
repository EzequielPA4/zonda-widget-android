package io.github.ezequielpa4.zonda.data.source

import io.github.ezequielpa4.zonda.data.Forecast
import io.github.ezequielpa4.zonda.data.Place

/**
 * Una fuente de clima. La interfaz de la app no conoce a ningún proveedor: solo recibe [Forecast].
 * Devuelve un pronóstico por cada lugar pedido, en el mismo orden, o lanza [FetchException].
 */
interface WeatherSource {
    suspend fun fetch(places: List<Place>, now: Long): List<Forecast>
}
