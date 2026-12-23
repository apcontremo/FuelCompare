package com.fuelcompare.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class RouteDetourTest {

    @Test
    fun `coste del desvio usa km extra por coste por km`() {
        // 2 km extra a 0,08 €/km = 0,16 €.
        assertEquals(0.16, RouteDetour.costEuros(2_000.0, 0.08), 1e-9)
        // 500 m extra a 0,10 €/km = 0,05 €.
        assertEquals(0.05, RouteDetour.costEuros(500.0, 0.10), 1e-9)
    }

    @Test
    fun `coste del desvio nunca es negativo`() {
        assertEquals(0.0, RouteDetour.costEuros(-100.0, 0.08), 0.0)
        assertEquals(0.0, RouteDetour.costEuros(0.0, 0.08), 0.0)
        assertEquals(0.0, RouteDetour.costEuros(2_000.0, -0.08), 0.0)
    }

    @Test
    fun `distancia extra es la diferencia entre ruta con waypoint y base`() {
        assertEquals(1_500.0, RouteDetour.extraDistanceMeters(10_000.0, 11_500.0), 1e-9)
    }

    @Test
    fun `si la ruta con waypoint no alarga la distancia el desvio es cero`() {
        assertEquals(0.0, RouteDetour.extraDistanceMeters(10_000.0, 9_800.0), 1e-9)
    }

    @Test
    fun `ruta directa inserta la estacion entre origen y destino`() {
        assertEquals(1, RouteDetour.insertionIndex(2, null, 5_000.0))
        assertEquals(1, RouteDetour.insertionIndex(2, null, null))
    }

    @Test
    fun `ruta con parada inserta la estacion en el tramo correspondiente`() {
        // Primer tramo mide 10 km; estación a 4 km -> índice 1 (entre origen y parada).
        assertEquals(1, RouteDetour.insertionIndex(3, 10_000.0, 4_000.0))
        // Estación a 15 km -> índice 2 (entre parada y destino).
        assertEquals(2, RouteDetour.insertionIndex(3, 10_000.0, 15_000.0))
        // Aunque falte la distancia desde el origen, por defecto va al segundo tramo.
        assertEquals(2, RouteDetour.insertionIndex(3, 10_000.0, null))
        assertEquals(2, RouteDetour.insertionIndex(3, null, 4_000.0))
    }
}
