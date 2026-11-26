package com.fuelcompare.domain

import com.fuelcompare.data.remote.parseSpanishDouble
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GeoAndParsingTest {

    @Test
    fun `caja alrededor del punto contiene el centro`() {
        val box = GeoBox.around(42.4, -8.6, 10_000)
        assertTrue(box.contains(42.4, -8.6))
    }

    @Test
    fun `caja de 10 km no se extiende 100 km`() {
        val box = GeoBox.around(42.4, -8.6, 10_000)
        assertTrue(!box.contains(42.4 + 1.0, -8.6))
        assertTrue(!box.contains(42.4, -8.6 + 1.0))
    }

    @Test
    fun `caja de polilinea incluye el margen`() {
        val box = GeoBox.of(listOf(40.0 to -3.0, 40.5 to -3.5), 2_000)!!
        assertTrue(box.contains(40.25, -3.25))
        assertTrue(box.contains(39.985, -3.0))
        assertTrue(box.contains(40.51, -3.5))
        assertTrue(!box.contains(41.0, -3.25))
    }

    @Test
    fun `coma decimal del ministerio`() {
        assertEquals(1.459, parseSpanishDouble("1,459")!!, 1e-9)
        assertEquals(-3.7038, parseSpanishDouble("-3,703800")!!, 1e-9)
        assertEquals(42.398417, parseSpanishDouble("42,398417")!!, 1e-9)
    }

    @Test
    fun `punto decimal simple se respeta`() {
        assertEquals(1.459, parseSpanishDouble("1.459")!!, 1e-9)
    }

    @Test
    fun `texto vacio no es numero`() {
        assertNull(parseSpanishDouble(""))
        assertNull(parseSpanishDouble(null))
        assertNull(parseSpanishDouble("—"))
    }
}
