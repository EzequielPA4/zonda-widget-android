package io.github.ezequielpa4.zonda.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidatorTest {
    private val now = 1_797_343_200_000L
    private val place = Place.of("Córdoba", -31.41, -64.18)

    private fun hour(t: Long = now, temp: Double = 20.0) = HourPoint(t, temp, Condition.CLEAR, 21.0, 50.0, 10.0, 20.0, 90.0, 1013.0, 10.0, 10_000.0, 5.0, false, 10.0)
    private fun forecast(cur: HourPoint = hour()) = Forecast(place, Source.OPEN_METEO, now, "America/Argentina/Cordoba", cur, listOf(cur), emptyList())

    @Test fun goodDataPasses() {
        val r = Validator.check(forecast(), now)
        assertTrue(r is Validator.Result.Valid)
    }

    @Test fun impossibleTemperatureDiscardsEverything() {
        assertEquals(Validator.Result.Invalid(Validator.Reason.NO_TEMPERATURE), Validator.check(forecast(hour(temp = 75.0)), now))
        assertEquals(Validator.Result.Invalid(Validator.Reason.NO_TEMPERATURE), Validator.check(forecast(hour(temp = Double.NaN)), now))
    }

    @Test fun oldOrFutureDateDiscardsEverything() {
        assertEquals(Validator.Result.Invalid(Validator.Reason.BAD_TIME), Validator.check(forecast(hour(t = now - 5 * 3_600_000L)), now))
        assertEquals(Validator.Result.Invalid(Validator.Reason.BAD_TIME), Validator.check(forecast(hour(t = now + 5 * 3_600_000L)), now))
    }

    @Test fun badSecondaryValueBecomesNoData() {
        val bad = hour().copy(humidity = 140.0, pressureHpa = 300.0, uvIndex = -1.0, windSpeedKmh = Double.POSITIVE_INFINITY)
        val v = (Validator.check(forecast(bad), now) as Validator.Result.Valid).forecast.current
        assertNull(v.humidity); assertNull(v.pressureHpa); assertNull(v.uvIndex); assertNull(v.windSpeedKmh)
        assertEquals(20.0, v.temperature, 0.0)
        assertEquals(1.0 * 21, v.apparentTemperature!!, 0.0)
    }
}
