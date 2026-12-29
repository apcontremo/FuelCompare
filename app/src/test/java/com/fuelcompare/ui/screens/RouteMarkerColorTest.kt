package com.fuelcompare.ui.screens

import com.fuelcompare.data.model.Station
import org.junit.Assert.assertEquals
import org.junit.Test

class RouteMarkerColorTest {

    private fun row(id: Long, costs: List<Double?>) = RouteStationRow(
        station = Station(
            id = id,
            name = "Estación $id",
            latitude = 0.0,
            longitude = 0.0
        ),
        distanceMeters = 0.0,
        options = costs.map { cost ->
            HomeFuelOption(
                stationId = id,
                stationName = "Estación $id",
                stationBrand = null,
                stationAddress = null,
                distanceMeters = 0.0,
                vehicleId = 1,
                vehicleName = "Coche",
                fuelName = "Gasolina 95",
                fuelTypeLabel = "Gasolina 95",
                pricePerLiter = 1.30,
                effectivePricePerLiter = 1.30,
                costPerKm = cost
            )
        }
    )

    // FC-041: los tres primeros del ranking tienen color propio y el resto sigue naranja/rojo.
    @Test
    fun `marcadores por ranking verde verde amarillento amarillo naranja y rojo`() {
        val rows = listOf(
            row(1, listOf(0.08)),
            row(2, listOf(0.07)),
            row(3, listOf(0.09)),
            row(4, listOf(0.10)),
            row(5, listOf(0.11)),
            row(6, listOf(0.12))
        )

        val tiers = routeMarkerTiers(rows)

        assertEquals(RouteMarkerTier.BEST, tiers[2L])
        assertEquals(RouteMarkerTier.SECOND, tiers[1L])
        assertEquals(RouteMarkerTier.THIRD, tiers[3L])
        assertEquals(RouteMarkerTier.ORANGE, tiers[4L])
        assertEquals(RouteMarkerTier.RED, tiers[5L])
        assertEquals(RouteMarkerTier.RED, tiers[6L])
    }

    @Test
    fun `empate en el coste mostrado comparte color`() {
        val rows = listOf(
            row(1, listOf(0.080476)),
            row(2, listOf(0.080538)),
            row(3, listOf(0.09)),
            row(4, listOf(0.10))
        )

        val tiers = routeMarkerTiers(rows)

        assertEquals(RouteMarkerTier.BEST, tiers[1L])
        assertEquals(RouteMarkerTier.BEST, tiers[2L])
        assertEquals(RouteMarkerTier.SECOND, tiers[3L])
        assertEquals(RouteMarkerTier.THIRD, tiers[4L])
    }

    @Test
    fun `usa el mejor coste por km de cada estacion y deja gris sin coste`() {
        val rows = listOf(
            row(1, listOf(0.20, 0.05)),
            row(2, listOf(0.08)),
            row(3, listOf(null))
        )

        val tiers = routeMarkerTiers(rows)

        assertEquals(RouteMarkerTier.BEST, tiers[1L])
        assertEquals(RouteMarkerTier.SECOND, tiers[2L])
        assertEquals(RouteMarkerTier.NONE, tiers[3L])
    }

    // FC-042: la lista de Hoy usa el mismo ranking que el mapa (y que Ruta).
    @Test
    fun `la lista de Hoy comparte el ranking de cinco tramos con el mapa`() {
        val routeRows = listOf(
            row(1, listOf(0.0756)),
            row(2, listOf(0.0762)),
            row(3, listOf(0.0780)),
            row(4, listOf(0.0800)),
            row(5, listOf(0.1000)),
            row(6, listOf(0.1100))
        )
        val homeRows = routeRows.map { HomeStationRow(it.station, it.distanceMeters, it.options) }

        val tiers = homeStationTiers(homeRows, totalCostMode = false)

        assertEquals(RouteMarkerTier.BEST, tiers[1L])
        assertEquals(RouteMarkerTier.SECOND, tiers[2L])
        assertEquals(RouteMarkerTier.THIRD, tiers[3L])
        assertEquals(RouteMarkerTier.ORANGE, tiers[4L])
        assertEquals(RouteMarkerTier.RED, tiers[5L])
    }
}
