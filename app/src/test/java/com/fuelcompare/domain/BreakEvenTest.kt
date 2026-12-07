package com.fuelcompare.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BreakEvenTest {

    @Test
    fun `la estación cercana gana con pocos litros y la lejana con muchos`() {
        val ranges = BreakEven.cheapestRanges(
            listOf(
                // Cerca: más cara por litro pero sin desvío.
                CostLine(id = "cerca", pricePerLiter = 1.30, fixedCost = 0.0),
                // Lejos: 10 céntimos más barata pero 3 € de desvío.
                CostLine(id = "lejos", pricePerLiter = 1.20, fixedCost = 3.0)
            )
        )

        val cerca = ranges.getValue("cerca")
        val lejos = ranges.getValue("lejos")
        assertEquals(0.0, cerca.start, 0.0001)
        assertEquals(30.0, cerca.end!!, 0.0001)
        assertEquals(30.0, lejos.start, 0.0001)
        assertNull(lejos.end)
    }

    @Test
    fun `una opción peor en precio y desvío nunca gana`() {
        val ranges = BreakEven.cheapestRanges(
            listOf(
                CostLine(id = "buena", pricePerLiter = 1.20, fixedCost = 1.0),
                CostLine(id = "mala", pricePerLiter = 1.30, fixedCost = 2.0)
            )
        )

        assertTrue(ranges.containsKey("buena"))
        assertTrue(!ranges.containsKey("mala"))
    }

    @Test
    fun `la más barata por litro sin desvío gana siempre`() {
        val ranges = BreakEven.cheapestRanges(
            listOf(
                CostLine(id = "a", pricePerLiter = 1.20, fixedCost = 0.0),
                CostLine(id = "b", pricePerLiter = 1.30, fixedCost = 0.0)
            )
        )

        val a = ranges.getValue("a")
        assertEquals(0.0, a.start, 0.0001)
        assertNull(a.end)
        assertTrue(!ranges.containsKey("b"))
    }

    @Test
    fun `tres opciones producen dos puntos de cambio`() {
        val ranges = BreakEven.cheapestRanges(
            listOf(
                CostLine(id = "cerca", pricePerLiter = 1.40, fixedCost = 0.0),
                CostLine(id = "media", pricePerLiter = 1.30, fixedCost = 2.0),
                CostLine(id = "lejos", pricePerLiter = 1.20, fixedCost = 6.0)
            )
        )

        assertEquals(20.0, ranges.getValue("cerca").end!!, 0.0001)
        assertEquals(20.0, ranges.getValue("media").start, 0.0001)
        assertEquals(40.0, ranges.getValue("media").end!!, 0.0001)
        assertEquals(40.0, ranges.getValue("lejos").start, 0.0001)
        assertNull(ranges.getValue("lejos").end)
    }

    @Test
    fun `dos opciones al mismo precio y desvio casi igual comparten tramo`() {
        val ranges = BreakEven.cheapestRanges(
            listOf(
                // Dos gasolineras enfrentadas: mismo precio y desvío práctico.
                CostLine(id = "gvoil-1", pricePerLiter = 1.30, fixedCost = 0.500),
                CostLine(id = "gvoil-2", pricePerLiter = 1.30, fixedCost = 0.501),
                // Más cara por litro pero sin desvío: gana con pocos litros.
                CostLine(id = "cerca", pricePerLiter = 1.40, fixedCost = 0.0)
            )
        )

        val a = ranges.getValue("gvoil-1")
        val b = ranges.getValue("gvoil-2")
        assertEquals(5.0, a.start, 0.0001)
        assertEquals(a.start, b.start, 0.0001)
        assertNull(a.end)
        assertNull(b.end)
    }

    @Test
    fun `empate de precio conserva la de menor coste fijo`() {
        val ranges = BreakEven.cheapestRanges(
            listOf(
                CostLine(id = "caro-desvio", pricePerLiter = 1.20, fixedCost = 5.0),
                CostLine(id = "barato-desvio", pricePerLiter = 1.20, fixedCost = 1.0)
            )
        )

        assertTrue(ranges.containsKey("barato-desvio"))
        assertTrue(!ranges.containsKey("caro-desvio"))
    }
}
