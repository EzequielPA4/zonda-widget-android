package io.github.ezequielpa4.zonda.data

/** Guardado local. En la app son archivos; en las pruebas, memoria. */
interface Store {
    fun loadForecast(placeKey: String): Forecast?
    fun saveForecast(f: Forecast)
    fun loadStatus(): UpdateStatus
    fun saveStatus(s: UpdateStatus)
}

class MemoryStore : Store {
    val forecasts = mutableMapOf<String, Forecast>()
    var status = UpdateStatus()
    override fun loadForecast(placeKey: String) = forecasts[placeKey]
    override fun saveForecast(f: Forecast) { forecasts[f.place.key] = f }
    override fun loadStatus() = status
    override fun saveStatus(s: UpdateStatus) { status = s }
}
