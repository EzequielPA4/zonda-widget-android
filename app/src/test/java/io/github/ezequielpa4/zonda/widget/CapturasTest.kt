package io.github.ezequielpa4.zonda.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.view.View
import android.widget.FrameLayout
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.ezequielpa4.zonda.data.DEFAULT_PLACE
import io.github.ezequielpa4.zonda.data.WeatherCenter
import io.github.ezequielpa4.zonda.data.source.OpenMeteoSource
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.random.Random

/**
 * Capturas del widget sin teléfono: Robolectric dibuja los diseños reales con datos reales guardados
 * (Córdoba, 15/12/2026) sobre un fondo claro, uno oscuro y uno con mucho detalle.
 * Salen en app/build/capturas. Densidad parecida a la del Edge 60.
 * Se usa Android 14 porque Robolectric necesita Java 21 para las versiones nuevas; el diseño es el mismo.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h914dp-xxhdpi")
class CapturasTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private val zone = ZoneId.of("America/Argentina/Cordoba")

    /** Tamaños en dp como los da el launcher del Edge 60 (4 columnas). */
    private val sizes = listOf("mini" to (170 to 150), "chico" to (170 to 228), "bajo" to (356 to 96), "ancho" to (356 to 228), "alto" to (170 to 390), "grande" to (356 to 390))

    @Test fun captureAllSizesOnThreeBackgrounds() = capture("vidrio", 1f)

    /** Letra grande del sistema (130 %): nada debe quedar cortado ni encimado. */
    @Test fun captureWithLargeFont() { org.robolectric.RuntimeEnvironment.setFontScale(1.3f); capture("vidrio-letra130", 1.3f) }

    /** Para la página del proyecto y la tienda: cada tema sin fondo, para montarlo sobre otras imágenes. */
    @Test fun captureForStore() {
        for (t in io.github.ezequielpa4.zonda.data.ThemeId.entries) {
            io.github.ezequielpa4.zonda.data.WidgetSettings(ctx).set(0, io.github.ezequielpa4.zonda.data.WidgetConfig(theme = t))
            capture("tienda-" + t.name.lowercase(), 1f, listOf("nada"), if (t == io.github.ezequielpa4.zonda.data.ThemeId.SMOKED_GLASS) null else setOf("ancho", "grande"))
        }
    }

    /** Los seis temas, con texto automático, en tres tamaños y sobre los tres fondos. */
    @Test fun captureThemes() {
        for (t in io.github.ezequielpa4.zonda.data.ThemeId.entries) {
            io.github.ezequielpa4.zonda.data.WidgetSettings(ctx).set(0, io.github.ezequielpa4.zonda.data.WidgetConfig(theme = t))
            capture("tema-" + t.name.lowercase(), 1f, listOf("claro", "oscuro", "detalle"), setOf("chico", "ancho", "grande"))
        }
        // Transparente con texto oscuro forzado y con 40 % de velo.
        io.github.ezequielpa4.zonda.data.WidgetSettings(ctx).set(0, io.github.ezequielpa4.zonda.data.WidgetConfig(
            theme = io.github.ezequielpa4.zonda.data.ThemeId.TRANSPARENT, text = io.github.ezequielpa4.zonda.data.TextMode.DARK))
        capture("tema-transparent-oscuro", 1f, listOf("claro", "oscuro", "detalle"), setOf("chico", "ancho", "grande"))
        io.github.ezequielpa4.zonda.data.WidgetSettings(ctx).set(0, io.github.ezequielpa4.zonda.data.WidgetConfig(
            theme = io.github.ezequielpa4.zonda.data.ThemeId.TRANSPARENT, opacity = 40))
        capture("tema-transparent-40", 1f, listOf("claro", "oscuro", "detalle"), setOf("chico", "ancho", "grande"))
    }

    private fun capture(prefix: String, @Suppress("UNUSED_PARAMETER") scale: Float,
                        bgs: List<String> = if (prefix == "vidrio") listOf("claro", "oscuro", "detalle") else listOf("detalle"),
                        only: Set<String>? = null) {
        val now = LocalDateTime.parse("2026-12-15T11:07").atZone(zone).toInstant().toEpochMilli()
        val json = javaClass.classLoader!!.getResource("open_meteo_cordoba.json")!!.readText()
        val f = OpenMeteoSource { _, _ -> error("") }.parse(Json.parseToJsonElement(json).jsonObject, DEFAULT_PLACE, now)
        WeatherCenter.store(ctx).saveForecast(f)
        val out = File("build/capturas").apply { mkdirs() }
        val d = ctx.resources.displayMetrics.density
        val views = WidgetRenderer.sized(ctx, 0, now)
        for ((name, wh) in sizes.filter { only == null || it.first in only }) {
            val (wDp, hDp) = wh
            // Android usa el diseño más grande cuyo mínimo entra en el espacio.
            val chosen = views.filter { it.first.width <= wDp && it.first.height <= hDp }
                .maxByOrNull { it.first.width * it.first.height } ?: views.first()
            val w = (wDp * d).toInt(); val h = (hDp * d).toInt()
            for (bg in bgs) {
                val frame = FrameLayout(ctx)
                val v: View = chosen.second.apply(ctx, frame)
                frame.addView(v, FrameLayout.LayoutParams(w, h))
                val pad = (12 * d).toInt()
                val bmp = Bitmap.createBitmap(w + 2 * pad, h + 2 * pad, Bitmap.Config.ARGB_8888)
                val c = Canvas(bmp)
                paintBackground(c, bmp.width, bmp.height, bg)
                frame.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
                frame.layout(0, 0, w, h)
                c.translate(pad.toFloat(), pad.toFloat())
                frame.draw(c)
                File(out, "${prefix}_${name}_$bg.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
        }
    }

    private fun paintBackground(c: Canvas, w: Int, h: Int, kind: String) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        when (kind) {
            "nada" -> Unit
            "claro" -> { p.shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), Color.rgb(244, 241, 234), Color.rgb(205, 214, 226), Shader.TileMode.CLAMP); c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p) }
            "oscuro" -> { p.shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), Color.rgb(18, 20, 26), Color.rgb(40, 34, 48), Shader.TileMode.CLAMP); c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p) }
            else -> {
                // Mucho detalle: manchas de colores claros y oscuros, como hojas al sol.
                c.drawColor(Color.rgb(90, 120, 70))
                val r = Random(7)
                repeat(900) {
                    p.color = Color.rgb(r.nextInt(30, 250), r.nextInt(60, 250), r.nextInt(20, 200))
                    c.drawCircle(r.nextFloat() * w, r.nextFloat() * h, 4f + r.nextFloat() * 40f, p)
                }
            }
        }
    }
}
