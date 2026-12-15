package io.github.ezequielpa4.zonda.data

import android.content.Context
import android.util.AtomicFile
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Guarda el último pronóstico de cada lugar y el estado, en la memoria interna de la app.
 * Escritura atómica: si se corta a mitad, queda el archivo anterior.
 * Solo el último dato por lugar: no hay historial.
 */
class FileStore(context: Context) : Store {
    private val dir = File(context.noBackupFilesDir, "clima").apply { mkdirs() }
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = false }

    private fun file(name: String) = AtomicFile(File(dir, name))
    private fun safe(key: String) = "pron_" + key.replace(Regex("[^0-9.,-]"), "_") + ".json"

    override fun loadForecast(placeKey: String): Forecast? = read(safe(placeKey)) { json.decodeFromString<Forecast>(it) }
    override fun saveForecast(f: Forecast) = write(safe(f.place.key), json.encodeToString(Forecast.serializer(), f))
    override fun loadStatus(): UpdateStatus = read("estado.json") { json.decodeFromString<UpdateStatus>(it) } ?: UpdateStatus()
    override fun saveStatus(s: UpdateStatus) = write("estado.json", json.encodeToString(UpdateStatus.serializer(), s))

    /** Borra pronósticos de lugares que ya no usa ningún widget. */
    fun keepOnly(keys: Set<String>) {
        val keep = keys.map(::safe).toSet()
        dir.listFiles { f -> f.name.startsWith("pron_") && f.name !in keep }?.forEach { it.delete() }
    }

    @Synchronized
    private fun <T> read(name: String, parse: (String) -> T): T? = try {
        val f = file(name)
        if (!f.baseFile.exists()) null else parse(f.readFully().toString(Charsets.UTF_8))
    } catch (_: Exception) { null }

    @Synchronized
    private fun write(name: String, text: String) {
        val f = file(name)
        val out = f.startWrite()
        try { out.write(text.toByteArray(Charsets.UTF_8)); f.finishWrite(out) } catch (e: Exception) { f.failWrite(out); throw e }
    }
}
