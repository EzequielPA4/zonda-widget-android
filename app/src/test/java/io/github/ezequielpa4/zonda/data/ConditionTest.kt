package io.github.ezequielpa4.zonda.data

import org.junit.Assert.assertEquals
import org.junit.Test

class ConditionTest {
    @Test fun everyWmoCodeHasACondition() {
        val known = listOf(0, 1, 2, 3, 45, 48, 51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 71, 73, 75, 77, 80, 81, 82, 85, 86, 95, 96, 99)
        known.forEach { assert(Condition.fromWmo(it) != Condition.UNKNOWN) { "código $it sin traducir" } }
        assertEquals(Condition.UNKNOWN, Condition.fromWmo(42))
        assertEquals(Condition.UNKNOWN, Condition.fromWmo(null))
    }

    @Test fun wmoExamples() {
        assertEquals(Condition.CLEAR, Condition.fromWmo(0))
        assertEquals(Condition.FOG, Condition.fromWmo(48))
        assertEquals(Condition.FREEZING_RAIN, Condition.fromWmo(66))
        assertEquals(Condition.HEAVY_RAIN, Condition.fromWmo(82))
        assertEquals(Condition.THUNDERSTORM_HAIL, Condition.fromWmo(99))
    }

    @Test fun metSymbols() {
        assertEquals(Condition.CLEAR, Condition.fromMetSymbol("clearsky_night"))
        assertEquals(Condition.MOSTLY_CLEAR, Condition.fromMetSymbol("fair_day"))
        assertEquals(Condition.PARTLY_CLOUDY, Condition.fromMetSymbol("partlycloudy_polartwilight"))
        assertEquals(Condition.CLOUDY, Condition.fromMetSymbol("cloudy"))
        assertEquals(Condition.FOG, Condition.fromMetSymbol("fog"))
        assertEquals(Condition.DRIZZLE, Condition.fromMetSymbol("lightrain"))
        assertEquals(Condition.RAIN, Condition.fromMetSymbol("rain"))
        assertEquals(Condition.HEAVY_RAIN, Condition.fromMetSymbol("heavyrain"))
        assertEquals(Condition.SHOWERS, Condition.fromMetSymbol("lightrainshowers_day"))
        assertEquals(Condition.FREEZING_RAIN, Condition.fromMetSymbol("sleet"))
        assertEquals(Condition.SNOW, Condition.fromMetSymbol("heavysnowshowers_night"))
        assertEquals(Condition.THUNDERSTORM, Condition.fromMetSymbol("rainandthunder"))
        assertEquals(Condition.THUNDERSTORM_HAIL, Condition.fromMetSymbol("heavysleetshowersandthunder_day"))
        assertEquals(Condition.UNKNOWN, Condition.fromMetSymbol("algo_nuevo"))
        assertEquals(Condition.UNKNOWN, Condition.fromMetSymbol(null))
    }

    @Test fun strongWindNeverHidesSomethingMoreImportant() {
        assertEquals(Condition.STRONG_WIND, Condition.withWind(Condition.CLEAR, 45.0, null))
        assertEquals(Condition.STRONG_WIND, Condition.withWind(Condition.CLOUDY, 20.0, 65.0))
        assertEquals(Condition.CLEAR, Condition.withWind(Condition.CLEAR, 39.0, 59.0))
        listOf(Condition.FOG, Condition.RAIN, Condition.SNOW, Condition.THUNDERSTORM, Condition.UNKNOWN).forEach {
            assertEquals(it, Condition.withWind(it, 80.0, 120.0))
        }
    }
}
