package io.github.ezequielpa4.zonda.astro

import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

/**
 * Amanecer y anochecer, calculados en el teléfono (algoritmo de la NOAA, error de un minuto o dos).
 * Todo en milisegundos UTC; se muestran en la hora local del lugar.
 */
object Sun {
    data class Day(
        /** Medianoche local del día, en ms UTC. */
        val start: Long,
        /** null si ese día el sol no sale o no se pone (latitudes polares). */
        val rise: Long?,
        val set: Long?,
    ) {
        val lengthMinutes: Long? get() = if (rise != null && set != null) (set - rise) / 60_000 else null
        fun isDay(now: Long): Boolean = rise != null && set != null && now >= rise && now < set
    }

    private const val R = PI / 180

    fun day(date: LocalDate, lat: Double, lon: Double, zone: ZoneId): Day {
        val start = date.atStartOfDay(zone).toInstant().toEpochMilli()
        // Mediodía UTC de ese día como referencia del cálculo.
        val noonUtc = date.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli() + 12 * 3_600_000L
        val jd = noonUtc / 86_400_000.0 + 2440587.5
        val t = (jd - 2451545.0) / 36525.0
        val l0 = (280.46646 + t * (36000.76983 + t * 0.0003032)).mod(360.0)
        val m = 357.52911 + t * (35999.05029 - 0.0001537 * t)
        val e = 0.016708634 - t * (0.000042037 + 0.0000001267 * t)
        val c = sin(m * R) * (1.914602 - t * (0.004817 + 0.000014 * t)) + sin(2 * m * R) * (0.019993 - 0.000101 * t) + sin(3 * m * R) * 0.000289
        val trueLong = l0 + c
        val omega = 125.04 - 1934.136 * t
        val lambda = trueLong - 0.00569 - 0.00478 * sin(omega * R)
        val eps0 = 23.0 + (26.0 + (21.448 - t * (46.815 + t * (0.00059 - t * 0.001813))) / 60.0) / 60.0
        val eps = eps0 + 0.00256 * cos(omega * R)
        val decl = asin(sin(eps * R) * sin(lambda * R))
        val y = tan(eps * R / 2).let { it * it }
        val eqTime = 4 / R * (y * sin(2 * l0 * R) - 2 * e * sin(m * R) + 4 * e * y * sin(m * R) * cos(2 * l0 * R) -
            0.5 * y * y * sin(4 * l0 * R) - 1.25 * e * e * sin(2 * m * R))
        val cosH = (cos(90.833 * R) / (cos(lat * R) * cos(decl))) - tan(lat * R) * tan(decl)
        val noonMin = 720 - 4 * lon - eqTime
        val dayUtc = noonUtc - 12 * 3_600_000L
        if (cosH > 1 || cosH < -1) return Day(start, null, null)
        val ha = acos(cosH) / R
        fun at(min: Double) = dayUtc + (min * 60_000).toLong()
        return Day(start, at(noonMin - 4 * ha), at(noonMin + 4 * ha))
    }

    /** El día local que contiene [now] en esa zona. */
    fun today(now: Long, lat: Double, lon: Double, zone: ZoneId): Day =
        day(java.time.Instant.ofEpochMilli(now).atZone(zone).toLocalDate(), lat, lon, zone)
}
