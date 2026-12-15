package io.github.ezequielpa4.zonda.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Shader
import androidx.core.graphics.PathParser
import androidx.core.graphics.createBitmap
import io.github.ezequielpa4.zonda.astro.Sun
import io.github.ezequielpa4.zonda.data.Condition
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Dibuja en bitmaps chicos lo que no es texto: el ícono del clima, la luna y el arco del sol.
 * Android 17 limita la memoria de los bitmaps de un widget a 6 × ancho × alto de pantalla
 * (unos 19,8 MB en el Edge 60). Acá se usan menos de 1 MB y cada bitmap se comparte entre tamaños.
 */
object Painter {

    // ---------------- Íconos del clima (familia aprobada, grilla de 24) ----------------

    private sealed interface Part
    private data class Fill(val d: String, val accent: Boolean = false, val back: Boolean = false, val x: Float = 0f, val y: Float = 0f, val s: Float = 1f, val knock: Boolean = false) : Part
    private data class Stroke(val d: String, val w: Float, val accent: Boolean = false) : Part
    private data class Dot(val cx: Float, val cy: Float, val r: Float, val accent: Boolean = false) : Part
    private data class Ring(val cx: Float, val cy: Float, val r: Float, val w: Float) : Part

    private const val CLOUD = "M7 19.5H17.2A3.8 3.8 0 0 0 17.9 11.97A5.6 5.6 0 0 0 7.2 10.6A4.5 4.5 0 0 0 7 19.5Z"
    private fun cloud(x: Float = 0f, y: Float = 0f, s: Float = 1f, back: Boolean = false) = Fill(CLOUD, back = back, x = x, y = y, s = s, knock = !back)
    private fun up() = cloud(1.7f, -2.6f, 0.86f)
    private fun line(x1: Float, y1: Float, x2: Float, y2: Float, w: Float = 1.9f, accent: Boolean = false) = Stroke("M$x1 ${y1}L$x2 $y2", w, accent)
    private fun sun(cx: Float, cy: Float, r: Float): List<Part> = listOf(Dot(cx, cy, r, true)) + (0 until 8).map { k ->
        val g = k * PI / 4; val r1 = r + 1.7; val r2 = r + 3.1
        line((cx + r1 * cos(g)).toFloat(), (cy + r1 * sin(g)).toFloat(), (cx + r2 * cos(g)).toFloat(), (cy + r2 * sin(g)).toFloat(), 1.6f, true)
    }
    private fun moon(cx: Float, cy: Float, r: Float) =
        Fill("M${cx + r * 0.25f} ${cy - r}A$r $r 0 1 0 ${cx + r} ${cy + r * 0.45f}A${r * 0.8f} ${r * 0.8f} 0 0 1 ${cx + r * 0.25f} ${cy - r}Z", accent = true)
    private fun dots(vararg p: Pair<Float, Float>, r: Float = 0.95f) = p.map { Dot(it.first, it.second, r) }
    private fun flake(cx: Float, cy: Float, r: Float = 1.7f) = (0..2).map { k ->
        val g = k * PI / 3 + PI / 2
        line((cx - r * cos(g)).toFloat(), (cy - r * sin(g)).toFloat(), (cx + r * cos(g)).toFloat(), (cy + r * sin(g)).toFloat(), 1.5f)
    }
    private fun bolt(x: Float, y: Float) = Fill("M${x + 1.2f} ${y}L${x - 2.6f} ${y + 5.4f}H${x + 0.2f}L${x - 1.2f} ${y + 9.6f}L${x + 3.8f} ${y + 3.6f}H${x + 1f}L${x + 3.2f} ${y}Z", accent = true)
    private val rain2 = listOf(line(10.2f, 18.2f, 9f, 22.2f, 2f), line(14.6f, 18.2f, 13.4f, 22.2f, 2f))

    private fun parts(c: Condition, night: Boolean): List<Part> = when (c) {
        Condition.CLEAR -> if (night) listOf(moon(12f, 12f, 7f)) else sun(12f, 12f, 4.4f)
        Condition.MOSTLY_CLEAR -> (if (night) listOf(moon(10f, 9.6f, 5.8f)) else sun(10f, 10f, 3.8f)) + cloud(6.2f, 6.4f, 0.62f)
        Condition.PARTLY_CLOUDY -> (if (night) listOf(moon(9f, 8.4f, 5.4f)) else sun(8.6f, 8.6f, 3.4f)) + cloud(2.2f, 2.8f, 0.86f)
        Condition.CLOUDY -> listOf(cloud(-3.2f, -3.4f, 0.78f, back = true), cloud(0.6f, 0.6f, 0.95f))
        Condition.FOG -> listOf(cloud(1.7f, -3.4f, 0.86f), line(4f, 18.6f, 16f, 18.6f, 1.7f), line(7f, 21.4f, 20f, 21.4f, 1.7f))
        Condition.DRIZZLE -> listOf(up()) + dots(8f to 17.6f, 12f to 19.4f, 16f to 17.6f, 10f to 21.8f, 14f to 21.8f, r = 1.05f)
        Condition.RAIN -> listOf(up(), line(9.2f, 16.6f, 7.8f, 21.6f, 2f), line(13.2f, 16.6f, 11.8f, 21.6f, 2f), line(17.2f, 16.6f, 15.8f, 21.6f, 2f))
        Condition.HEAVY_RAIN -> listOf(up()) + listOf(7.2f, 11f, 14.8f, 18.6f).map { line(it, 16.4f, it - 1.8f, 23f, 2.1f) }
        Condition.FREEZING_RAIN -> listOf(up(), line(7.8f, 16.6f, 6.4f, 21.6f, 2f), line(18.2f, 16.6f, 16.8f, 21.6f, 2f)) + flake(12.2f, 19.6f, 2.3f)
        Condition.SHOWERS -> (if (night) listOf(moon(8f, 6.4f, 4.2f)) else sun(7.6f, 6.6f, 2.6f)) + cloud(2.6f, -0.6f, 0.8f) + rain2
        Condition.THUNDERSTORM -> listOf(up(), bolt(12f, 13.4f))
        Condition.THUNDERSTORM_HAIL -> listOf(up(), bolt(11.6f, 13.4f)) + dots(17.4f to 18f, 19f to 21.8f, 6.2f to 18f, 7.2f to 21.8f, r = 1.45f)
        Condition.SNOW -> listOf(up()) + flake(7.6f, 18.6f, 2.1f) + flake(16.4f, 18.6f, 2.1f) + flake(12f, 21.6f, 2.1f)
        Condition.STRONG_WIND -> listOf(Stroke("M3 9H14.2A2.8 2.8 0 1 0 11.4 6.2M3 13.5H19A2.6 2.6 0 1 1 16.4 16.1M3 18H10.6A2.2 2.2 0 1 1 8.4 20.2", 1.8f))
        Condition.UNKNOWN -> listOf(Ring(12f, 12f, 7.5f, 1.6f), line(8.8f, 12f, 15.2f, 12f, 1.8f))
    }

    private val paths = HashMap<String, Path>()
    private fun path(d: String): Path = paths.getOrPut(d) { PathParser.createPathFromPathData(d) }

    /** Ícono del clima de [px] píxeles de lado, con los colores del tema. */
    fun weatherIcon(c: Condition, night: Boolean, theme: WidgetTheme, px: Int): Bitmap {
        val bmp = createBitmap(px, px)
        val cv = Canvas(bmp)
        cv.scale(px / 24f, px / 24f)
        val list = parts(c, night)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        list.forEach { part ->
            // La nube de adelante abre un hueco en lo que está detrás, para que se distingan por la forma.
            if (part is Fill && part.knock) {
                cv.save(); cv.translate(part.x, part.y); cv.scale(part.s, part.s)
                val k = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR); style = Paint.Style.FILL_AND_STROKE
                    strokeWidth = 2.4f / part.s; strokeJoin = Paint.Join.ROUND
                }
                cv.drawPath(path(part.d), k); cv.restore()
            }
            p.reset(); p.isAntiAlias = true
            when (part) {
                is Fill -> {
                    p.color = if (part.accent) theme.accent else if (part.back) theme.cloudBack else theme.cloud
                    cv.save(); cv.translate(part.x, part.y); cv.scale(part.s, part.s); cv.drawPath(path(part.d), p); cv.restore()
                }
                is Stroke -> {
                    p.color = if (part.accent) theme.accent else theme.cloud
                    p.style = Paint.Style.STROKE; p.strokeWidth = part.w; p.strokeCap = Paint.Cap.ROUND; p.strokeJoin = Paint.Join.ROUND
                    cv.drawPath(path(part.d), p)
                }
                is Dot -> { p.color = if (part.accent) theme.accent else theme.cloud; cv.drawCircle(part.cx, part.cy, part.r, p) }
                is Ring -> {
                    p.color = theme.cloud; p.style = Paint.Style.STROKE; p.strokeWidth = part.w; p.strokeCap = Paint.Cap.ROUND
                    p.pathEffect = android.graphics.DashPathEffect(floatArrayOf(2.2f, 2.6f), 0f)
                    cv.drawCircle(part.cx, part.cy, part.r, p)
                }
            }
        }
        return bmp
    }

    // ---------------- Luna ----------------

    /**
     * Disco de la luna con la parte iluminada. [litOnRight]: en el hemisferio sur la creciente
     * se ilumina del lado izquierdo; en el norte, del derecho.
     */
    fun moonDisc(lit: Double, litOnRight: Boolean, theme: WidgetTheme, px: Int): Bitmap {
        val bmp = createBitmap(px, px)
        val cv = Canvas(bmp)
        val d = px.toFloat()
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = theme.moonShade
        cv.drawOval(0f, 0f, d, d, p)
        val c = 0.276f
        val t = ((1 - 2 * lit.coerceIn(0.0, 1.0)) * 0.5).toFloat()
        fun m(v: Float) = if (litOnRight) v else 1 - v
        val path = Path().apply {
            moveTo(0.5f * d, 0f)
            cubicTo(m(0.5f + c) * d, 0f, m(1f) * d, (0.5f - c) * d, m(1f) * d, 0.5f * d)
            cubicTo(m(1f) * d, (0.5f + c) * d, m(0.5f + c) * d, d, 0.5f * d, d)
            cubicTo(m(0.5f + t * 0.5523f) * d, d, m(0.5f + t) * d, (0.5f + c) * d, m(0.5f + t) * d, 0.5f * d)
            cubicTo(m(0.5f + t) * d, (0.5f - c) * d, m(0.5f + t * 0.5523f) * d, 0f, 0.5f * d, 0f)
            close()
        }
        p.color = theme.accent
        cv.drawPath(path, p)
        return bmp
    }

    // ---------------- Arco del sol ----------------

    /** El camino del sol: sobre la línea de día, debajo de noche. El disco marca la hora actual. */
    fun sunArc(today: Sun.Day, now: Long, theme: WidgetTheme, w: Int, h: Int, density: Float): Bitmap {
        val bmp = createBitmap(w, h)
        val cv = Canvas(bmp)
        val r = 6 * density
        val x0 = w * 0.15f; val x1 = w * 0.85f
        val base = h - r - 5 * density; val top = r + 2 * density
        val low = base + 5 * density
        val stroke = 3 * density
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = theme.rim; p.strokeWidth = max(1f, density)
        cv.drawLine(0f, base, w.toFloat(), base, p)
        val rise = today.rise; val set = today.set
        val isDay = today.isDay(now)
        p.style = Paint.Style.STROKE; p.strokeWidth = stroke; p.strokeCap = Paint.Cap.ROUND
        p.color = theme.tail
        cv.drawLine(r, low, x0, base, p); cv.drawLine(x1, base, w - r, low, p)
        val arc = Path().apply {
            for (i in 0..60) {
                val x = x0 + (x1 - x0) * i / 60f
                val y = base - sin(PI * i / 60).toFloat() * (base - top)
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
        }
        p.shader = LinearGradient(x0, 0f, x1, 0f, theme.arcFrom, theme.arcTo, Shader.TileMode.CLAMP)
        cv.drawPath(arc, p)
        p.shader = null; p.style = Paint.Style.FILL
        for (x in listOf(x0, x1)) {
            p.color = theme.ink; cv.drawCircle(x, base, 5 * density, p)
            p.color = theme.dotHole; cv.drawCircle(x, base, 2.8f * density, p)
        }
        if (rise != null && set != null) {
            val dayEnd = today.start + 86_400_000L
            val (sx, sy) = when {
                now < rise -> {
                    val u = (now - today.start).toFloat() / max(1L, rise - today.start) - 1f
                    (x0 + u * (x0 - r)) to (base + min(1f, abs(u)) * 5 * density)
                }
                now < set -> {
                    val u = (now - rise).toFloat() / (set - rise)
                    (x0 + u * (x1 - x0)) to (base - sin(PI * u).toFloat() * (base - top))
                }
                else -> {
                    val u = min(1f, (now - set).toFloat() / max(1L, dayEnd - set))
                    (x1 + u * (w - r - x1)) to (base + u * 5 * density)
                }
            }
            p.color = if (isDay) theme.accent else theme.cloud
            cv.drawCircle(sx, sy, r, p)
        }
        return bmp
    }

    fun dp(v: Float, density: Float) = (v * density).roundToInt()
}
