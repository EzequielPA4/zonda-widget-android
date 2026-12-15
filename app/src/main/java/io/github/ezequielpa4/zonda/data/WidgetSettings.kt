package io.github.ezequielpa4.zonda.data

import android.content.Context
import androidx.core.content.edit
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Los seis temas. La distribución es la misma; cambian colores y fondo. */
enum class ThemeId { SMOKED_GLASS, TRANSPARENT, ADAPTIVE, BORDO, OLED, LIGHT }

/** Qué abre cada toque del widget. */
enum class TapAction { ALARMS, CALENDAR, APP, REFRESH, NONE }

/** Color del texto: automático según el tema y el fondo de pantalla, o forzado. */
enum class TextMode { AUTO, LIGHT, DARK }

/** Ajustes de cada widget colocado. */
@Serializable
data class WidgetConfig(
    val place: Place = DEFAULT_PLACE,
    val theme: ThemeId = ThemeId.SMOKED_GLASS,
    /** Opacidad del fondo, de 0 a 100. Si es null se usa la de fábrica del tema. */
    val opacity: Int? = null,
    val text: TextMode = TextMode.AUTO,
    /** true: el lugar sale de la ubicación aproximada del teléfono; [place] guarda la última conocida. */
    val useLocation: Boolean = false,
    val tapClock: TapAction = TapAction.ALARMS,
    val tapDate: TapAction = TapAction.CALENDAR,
    val tapWeather: TapAction = TapAction.APP,
) {
    val effectiveOpacity: Int get() = (opacity ?: defaultOpacity(theme)).coerceIn(0, 100)

    companion object {
        /** El transparente arranca sin velo; el resto, con su fondo entero. */
        fun defaultOpacity(t: ThemeId) = if (t == ThemeId.TRANSPARENT) 0 else 100
    }
}

/** Ciudad fija de fábrica: no pide ningún permiso. */
val DEFAULT_PLACE = Place.of("Córdoba", -31.4135, -64.1811, "Córdoba", "Argentina")

class WidgetSettings(context: Context) {
    private val app = AppSettings(context)
    private val prefs = context.getSharedPreferences("widgets", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }

    fun get(id: Int): WidgetConfig =
        prefs.getString("w$id", null)?.let { runCatching { json.decodeFromString<WidgetConfig>(it) }.getOrNull() }
            ?: WidgetConfig(place = app.place, useLocation = app.useLocation)

    fun set(id: Int, c: WidgetConfig) = prefs.edit { putString("w$id", json.encodeToString(WidgetConfig.serializer(), c)) }
    fun remove(id: Int) = prefs.edit { remove("w$id") }
    fun ids(): List<Int> = prefs.all.keys.mapNotNull { it.removePrefix("w").toIntOrNull() }
}
