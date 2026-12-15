package io.github.ezequielpa4.zonda.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UnitsTest {
    @Test fun temperature() {
        assertEquals(27, Units().temp(27.4))
        assertEquals(81, Units(temp = TempUnit.F).temp(27.4))
        assertEquals(32, Units(temp = TempUnit.F).temp(0.0))
        assertEquals("°F", Units(temp = TempUnit.F).tempSymbol)
    }

    @Test fun wind() {
        assertEquals("36 km/h", Units().wind(36.0))
        assertEquals("10 m/s", Units(wind = WindUnit.MS).wind(36.0))
        assertEquals("22 mph", Units(wind = WindUnit.MPH).wind(36.0))
        assertEquals("19 kt", Units(wind = WindUnit.KNOTS).wind(36.0))
    }

    /** Córdoba → Buenos Aires son unos 650 km; Córdoba → Villa Carlos Paz, unos 30; dentro de la ciudad, menos de 10. */
    @Test fun distanceForTheTenKmRule() {
        val ba = Localities.km(-31.41, -64.18, -34.61, -58.38)
        assertTrue("$ba", ba in 600.0..700.0)
        assertTrue(Localities.km(-31.41, -64.18, -31.42, -64.50) in 25.0..35.0)
        assertTrue(Localities.km(-31.41, -64.18, -31.45, -64.20) < 10.0)
    }

    @Test fun normalize() {
        assertEquals("cordoba", Localities.normalize(" Córdoba "))
        assertEquals("san martin de los andes", Localities.normalize("San Martín de los Andes"))
    }
}
