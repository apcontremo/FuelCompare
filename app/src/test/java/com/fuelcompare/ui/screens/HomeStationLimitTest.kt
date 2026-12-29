package com.fuelcompare.ui.screens

import com.fuelcompare.data.model.FuelType
import com.fuelcompare.data.model.Station
import com.fuelcompare.ui.labelEs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeStationLimitTest {

    private fun station(id: Long, name: String) = Station(
        id = id,
        name = name,
        latitude = 0.0,
        longitude = 0.0
    )

    private fun option(
        stationId: Long,
        stationName: String,
        pricePerLiter: Double,
        costPerKm: Double?,
        fuelType: FuelType = FuelType.GASOLINE_95
    ) = HomeFuelOption(
        stationId = stationId,
        stationName = stationName,
        stationBrand = null,
        stationAddress = null,
        distanceMeters = 100.0,
        vehicleId = 1L,
        vehicleName = "Coche",
        fuelName = fuelType.labelEs(),
        fuelTypeLabel = fuelType.labelEs(),
        pricePerLiter = pricePerLiter,
        effectivePricePerLiter = pricePerLiter,
        costPerKm = costPerKm,
        fuelType = fuelType
    )

    private fun row(
        id: Long,
        name: String,
        gasolinePrice: Double?,
        glpPrice: Double? = null,
        gasolineCost: Double? = gasolinePrice?.let { it * 0.06 },
        glpCost: Double? = glpPrice?.let { it * 0.09 },
        distanceMeters: Double = 100.0
    ): HomeStationRow {
        val options = buildList {
            if (gasolinePrice != null) add(option(id, name, gasolinePrice, gasolineCost))
            if (glpPrice != null) add(option(id, name, glpPrice, glpCost, FuelType.GLP))
        }
        return HomeStationRow(
            station = station(id, name),
            distanceMeters = distanceMeters,
            options = options
        )
    }

    // FC-044: con un combustible seleccionado se limita por su coste/km.
    @Test
    fun `con combustible seleccionado limita por coste km de ese combustible`() {
        val stations = listOf(
            row(1, "Gasolina barata", gasolinePrice = 1.40, gasolineCost = 0.084),
            row(2, "GLP medio", gasolinePrice = 1.60, gasolineCost = 0.096, glpPrice = 0.85, glpCost = 0.0765),
            row(3, "GLP caro", gasolinePrice = 1.50, gasolineCost = 0.090, glpPrice = 0.95, glpCost = 0.0855),
            row(4, "Sin GLP", gasolinePrice = 1.30, gasolineCost = 0.078),
            row(5, "GLP barato", gasolinePrice = 1.75, gasolineCost = 0.105, glpPrice = 0.75, glpCost = 0.0675)
        )

        val result = limitHomeStations(stations, FuelType.GLP, limit = 2)

        assertEquals(listOf(5L, 2L), result.map { it.station.id })
    }

    // FC-044: con «Todos» el límite usa el ranking general por coste/km.
    @Test
    fun `con todos limita por el mejor coste km de cada estacion`() {
        val stations = listOf(
            row(1, "A", gasolinePrice = 1.50, gasolineCost = 0.090),
            row(2, "B", gasolinePrice = 1.40, gasolineCost = 0.084),
            row(3, "C", gasolinePrice = 1.30, gasolineCost = 0.078),
            row(4, "D", gasolinePrice = 1.20, gasolineCost = 0.072)
        )

        val result = limitHomeStations(stations, selectedFuelType = null, limit = 3)

        assertEquals(listOf(4L, 3L, 2L), result.map { it.station.id })
    }

    @Test
    fun `limite cero devuelve todas ordenadas`() {
        val stations = listOf(
            row(1, "A", gasolinePrice = 1.50),
            row(2, "B", gasolinePrice = 1.30),
            row(3, "C", gasolinePrice = 1.40)
        )

        val result = limitHomeStations(stations, selectedFuelType = null, limit = 0)

        assertEquals(listOf(2L, 3L, 1L), result.map { it.station.id })
    }

    // FC-044: sin coste/km (modo Todos sin vehículo) se desempata por precio.
    @Test
    fun `sin coste km ordena por precio como desempate`() {
        val stations = listOf(
            row(1, "A", gasolinePrice = 1.55, gasolineCost = null),
            row(2, "B", gasolinePrice = 1.45, gasolineCost = null),
            row(3, "C", gasolinePrice = 1.50, gasolineCost = null)
        )

        val result = limitHomeStations(stations, FuelType.GASOLINE_95, limit = 2)

        assertEquals(listOf(2L, 3L), result.map { it.station.id })
        assertTrue(result.none { it.station.id == 1L })
    }
}
