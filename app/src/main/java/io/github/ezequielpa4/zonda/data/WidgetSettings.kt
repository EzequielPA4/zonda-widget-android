package io.github.ezequielpa4.zonda.data

import android.content.Context
import androidx.core.content.edit
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Ajustes de cada widget colocado. En la etapa 5 se suman tema, opacidad y toques. */
@Serializable
data class WidgetConfig(val place: Place = DEFAULT_PLACE)

/** Ciudad fija de fábrica: no pide ningún permiso. */
val DEFAULT_PLACE = Place.of("Córdoba", -31.4135, -64.1811, "Córdoba", "Argentina")

class WidgetSettings(context: Context) {
    private val prefs = context.getSharedPreferences("widgets", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    fun get(id: Int): WidgetConfig =
        prefs.getString("w$id", null)?.let { runCatching { json.decodeFromString<WidgetConfig>(it) }.getOrNull() } ?: WidgetConfig()

    fun set(id: Int, c: WidgetConfig) = prefs.edit { putString("w$id", json.encodeToString(WidgetConfig.serializer(), c)) }
    fun remove(id: Int) = prefs.edit { remove("w$id") }
}
