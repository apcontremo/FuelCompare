package com.fuelcompare.ui.screens

import com.fuelcompare.data.model.FuelType
import com.fuelcompare.data.model.Station
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RouteFuelComparisonTest {

    private fun station(id: Long, name: String, town: String? = null) = Station(
        id = id,
        name = name,
        latitude = 0.0,
        longitude = 0.0,
        town = town
    )

    private fun option(
        stationId: Long,
        stationName: String,
        pricePerLiter: Double,
        costPerKm: Double?,
        vehicleId: Long = 1,
        fuelName: String = "Gasolina 95",
        fuelType: FuelType = FuelType.GASOLINE_95
    ) = HomeFuelOption(
        stationId = stationId,
        stationName = stationName,
        stationBrand = null,
        stationAddress = null,
        distanceMeters = 100.0,
        vehicleId = vehicleId,
        vehicleName = "Coche",
        fuelName = fuelName,
        fuelTypeLabel = fuelName,
        pricePerLiter = pricePerLiter,
        effectivePricePerLiter = pricePerLiter,
        costPerKm = costPerKm,
        fuelType = fuelType
    )

    private fun row(
        id: Long,
        name: String,
        costPerKm: Double,
        detourMeters: Double? = null,
        fuelName: String = "Gasolina 95",
        fuelType: FuelType = FuelType.GASOLINE_95,
        distanceMeters: Double = 100.0
    ) = RouteStationRow(
        station = station(id, name),
        distanceMeters = distanceMeters,
        options = listOf(
            option(
                stationId = id,
                stationName = name,
                pricePerLiter = 1.30,
                costPerKm = costPerKm,
                fuelName = fuelName,
                fuelType = fuelType
            )
        ),
        detourMeters = detourMeters
    )

    // FC-043: gasolina y GLP del mismo coche tienen envolventes independientes.
    @Test
    fun `gasolina y glp del mismo coche comparan por separado`() {
        val gasolinaA = option(1, "A", 1.50, 0.075, fuelName = "Gasolina 95")
        val glpA = option(1, "A", 0.90, 0.09, fuelName = "GLP", fuelType = FuelType.GLP)
        val gasolinaB = option(2, "B", 1.30, 0.065, fuelName = "Gasolina 95")
        val glpB = option(2, "B", 0.80, 0.08, fuelName = "GLP", fuelType = FuelType.GLP)
        val estacionA = RouteStationRow(
            station = station(1, "A"),
            distanceMeters = 100.0,
            options = listOf(gasolinaA, glpA),
            detourMeters = 0.0
        )
        val estacionB = RouteStationRow(
            station = station(2, "B"),
            distanceMeters = 1_000.0,
            options = listOf(gasolinaB, glpB),
            detourMeters = 2_000.0
        )

        val result = listOf(estacionA, estacionB).withDetourBreakEven()
        val gasA = result[0].options.first { it.fuelType == FuelType.GASOLINE_95 }
        val glpAOpt = result[0].options.first { it.fuelType == FuelType.GLP }
        val gasB = result[1].options.first { it.fuelType == FuelType.GASOLINE_95 }
        val glpBOpt = result[1].options.first { it.fuelType == FuelType.GLP }

        // Gasolina: 2 km × 0,065 €/km = 0,13 € / 0,20 €/L = 0,65 L.
        assertEquals(0.65, gasA.cheapestToLiters!!, 0.0001)
        assertEquals(0.65, gasB.cheapestFromLiters!!, 0.0001)
        // GLP: 2 km × 0,08 €/km = 0,16 € / 0,10 €/L = 1,6 L.
        assertEquals(1.6, glpAOpt.cheapestToLiters!!, 0.0001)
        assertEquals(1.6, glpBOpt.cheapestFromLiters!!, 0.0001)
        // La más barata de cada combustible es la estación B.
        assertFalse(gasA.isFuelLeader)
        assertTrue(gasB.isFuelLeader)
        assertFalse(glpAOpt.isFuelLeader)
        assertTrue(glpBOpt.isFuelLeader)
    }

    @Test
    fun `una unica estacion de un combustible se marca lider aunque no tenga cruce`() {
        val soloGlp = row(
            id = 7,
            name = "Solo GLP",
            costPerKm = 0.09,
            detourMeters = 0.0,
            fuelName = "GLP",
            fuelType = FuelType.GLP
        )

        val option = listOf(soloGlp).withDetourBreakEven().single().options.single()

        assertTrue(option.isFuelLeader)
        assertFalse(option.onCheapestEnvelope)
        assertNull(option.cheapestFromLiters)
        assertNull(option.cheapestToLiters)
    }

    // FC-043: la mejor estación de GLP aparece aunque el top global sea de gasolina.
    @Test
    fun `la lista anade la mejor estacion de cada combustible fuera del top global`() {
        val gasolinas = (1L..6L).map { id ->
            row(id, "Gasolina $id", costPerKm = 0.07 + id * 0.001)
        }
        val glp = row(
            id = 7,
            name = "GLP barato",
            costPerKm = 0.12,
            fuelName = "GLP",
            fuelType = FuelType.GLP
        )

        val displayed = routeDisplayStations(gasolinas + glp, limit = 5)

        assertEquals(listOf(1L, 2L, 3L, 4L, 5L, 7L), displayed.map { it.station.id })
    }

    @Test
    fun `el desvio incluye las mejores alternativas por combustible`() {
        val gasolinas = (1L..6L).map { id ->
            row(id, "Gasolina $id", costPerKm = 0.07 + id * 0.001)
        }
        val glp = (7L..10L).map { id ->
            row(
                id = id,
                name = "GLP $id",
                costPerKm = 0.11 + (id - 7) * 0.001,
                fuelName = "GLP",
                fuelType = FuelType.GLP
            )
        }

        val ids = routeDetourCandidateIds(
            stations = gasolinas + glp,
            displayedIds = listOf(1L, 2L, 3L, 4L, 5L),
            perFuelLimit = 3
        )

        assertEquals(setOf(1L, 2L, 3L, 4L, 5L, 7L, 8L, 9L), ids.toSet())
    }
}
