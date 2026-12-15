package io.github.ezequielpa4.zonda.data

import android.content.Context
import java.text.Normalizer
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sqrt

/**
 * Lista de localidades que viene dentro de la app (GeoNames, CC BY 4.0).
 * La búsqueda y el nombre del lugar de "mi ubicación" salen de acá, sin consultar a nadie por internet.
 */
object Localities {
    class Entry(val name: String, val admin: String, val country: String, val lat: Double, val lon: Double, val key: String) {
        fun countryName(): String = Locale.Builder().setRegion(country).build().getDisplayCountry(Locale.forLanguageTag("es-AR"))
        /** Para la lista: "Alta Gracia, Córdoba, Argentina". */
        fun label(): String = listOf(name, admin, countryName()).filter { it.isNotBlank() }.joinToString(", ")
        fun toPlace(): Place = Place.of(name, lat, lon, admin, countryName())
    }

    @Volatile private var all: List<Entry>? = null

    fun load(context: Context): List<Entry> = all ?: synchronized(this) {
        all ?: context.assets.open("localidades.tsv").bufferedReader().useLines { lines ->
            lines.mapNotNull { l ->
                val c = l.split('\t')
                if (c.size < 5) null else Entry(c[0], c[1], c[2], c[3].toDouble(), c[4].toDouble(), normalize(c[0]))
            }.toList()
        }.also { all = it }
    }

    fun normalize(s: String): String =
        Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").lowercase(Locale.ROOT).trim()

    /**
     * Las que empiezan con lo escrito van primero; después, las que tienen una palabra que empieza así.
     * Dentro de cada grupo, las más pobladas primero (la lista ya viene en ese orden).
     */
    fun search(context: Context, query: String, limit: Int = 30): List<Entry> {
        val q = normalize(query)
        if (q.length < 2) return emptyList()
        val list = load(context)
        val first = list.asSequence().filter { it.key.startsWith(q) }.take(limit).toList()
        if (first.size >= limit) return first
        val word = list.asSequence().filter { !it.key.startsWith(q) && it.key.split(' ', '-').any { w -> w.startsWith(q) } }
            .take(limit - first.size).toList()
        return first + word
    }

    /** La localidad más cercana a unas coordenadas: así "mi ubicación" muestra un nombre sin mandar las coordenadas a nadie. */
    fun nearest(context: Context, lat: Double, lon: Double): Entry? {
        val k = cos(Math.toRadians(lat))
        return load(context).minByOrNull { e -> val dx = (e.lon - lon) * k; val dy = e.lat - lat; dx * dx + dy * dy }
    }

    /** Distancia aproximada en km. */
    fun km(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val k = cos(Math.toRadians((lat1 + lat2) / 2))
        val dx = (lon2 - lon1) * k * 111.32; val dy = (lat2 - lat1) * 110.57
        return sqrt(dx * dx + dy * dy)
    }
}
