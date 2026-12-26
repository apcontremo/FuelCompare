package com.fuelcompare.ui.screens

import com.fuelcompare.data.model.Fuel
import com.fuelcompare.data.model.FuelType
import com.fuelcompare.data.model.Station
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RouteFuelFilterTest {

    private fun station(id: Long, name: String) = Station(
        id = id,
        name = name,
        latitude = 0.0,
        longitude = 0.0
    )

    private fun option(
        stationId: Long,
        stationName: String,
        fuelName: String,
        fuelTypeLabel: String,
        costPerKm: Double,
        fuelType: FuelType = FuelType.GASOLINE_95
    ) = HomeFuelOption(
        stationId = stationId,
        stationName = stationName,
        stationBrand = null,
        stationAddress = null,
        distanceMeters = 100.0,
        vehicleId = 1,
        vehicleName = "Coche",
        fuelName = fuelName,
        fuelTypeLabel = fuelTypeLabel,
        pricePerLiter = 1.20,
        effectivePricePerLiter = 1.20,
        costPerKm = costPerKm,
        fuelType = fuelType
    )

    @Test
    fun `sin filtro devuelve todas las estaciones y opciones`() {
        val rows = listOf(
            RouteStationRow(
                station = station(1, "GLP y gasolina"),
                distanceMeters = 10.0,
                options = listOf(
                    option(1, "GLP y gasolina", "GLP", "GLP", 0.06),
                    option(1, "GLP y gasolina", "Gasolina 95", "Gasolina 95", 0.08)
                )
            )
        )

        val filtered = filterRouteStationsByFuel(rows, null)

        assertEquals(rows, filtered)
    }

    @Test
    fun `filtra solo las opciones y estaciones del combustible elegido`() {
        val rows = listOf(
            RouteStationRow(
                station = station(1, "GLP y gasolina"),
                distanceMeters = 10.0,
                options = listOf(
                    option(1, "GLP y gasolina", "GLP", "GLP", 0.06),
                    option(1, "GLP y gasolina", "Gasolina 95", "Gasolina 95", 0.08)
                )
            ),
            RouteStationRow(
                station = station(2, "Solo gasolina"),
                distanceMeters = 20.0,
                options = listOf(
                    option(2, "Solo gasolina", "Gasolina 95", "Gasolina 95", 0.07)
                )
            ),
            RouteStationRow(
                station = station(3, "Solo GLP"),
                distanceMeters = 30.0,
                options = listOf(
                    option(3, "Solo GLP", "GLP", "GLP", 0.05)
                )
            )
        )

        val filtered = filterRouteStationsByFuel(rows, FuelType.GASOLINE_95)
            .sortedForRoute()

        assertEquals(listOf("Solo gasolina", "GLP y gasolina"), filtered.map { it.station.name })
        assertTrue(filtered.all { row -> row.options.all { it.fuelTypeLabel == "Gasolina 95" } })
        assertEquals(1, filtered.first { it.station.id == 1L }.options.size)
    }

    @Test
    fun `oculta las estaciones sin opciones de combustible`() {
        val rows = listOf(
            RouteStationRow(
                station = station(1, "Con GLP"),
                distanceMeters = 10.0,
                options = listOf(option(1, "Con GLP", "GLP", "GLP", 0.06))
            ),
            RouteStationRow(
                station = station(2, "Sin opciones"),
                distanceMeters = 20.0,
                options = emptyList()
            )
        )

        val visible = rows.withFuelOptionsOnly().sortedForRoute()

        assertEquals(listOf("Con GLP"), visible.map { it.station.name })
    }

    @Test
    fun `disponibles por vehiculo salen distintos y ordenados`() {
        val fuels = listOf(
            Fuel(id = 1, vehicleId = 1, name = "GLP", type = FuelType.GLP),
            Fuel(id = 2, vehicleId = 1, name = "Gasolina 95", type = FuelType.GASOLINE_95),
            Fuel(id = 3, vehicleId = 1, name = "Gasolina 95 bis", type = FuelType.GASOLINE_95),
            Fuel(id = 4, vehicleId = 2, name = "Diésel A", type = FuelType.DIESEL_A)
        )

        assertEquals(
            listOf(FuelType.GLP, FuelType.GASOLINE_95),
            fuelTypesForVehicle(fuels, 1L)
        )
        assertEquals(
            listOf(FuelType.DIESEL_A, FuelType.GLP, FuelType.GASOLINE_95),
            fuelTypesForVehicle(fuels, null)
        )
    }

    // FC-031: un vehículo eléctrico expone su combustible en kWh y se filtra como tal.
    @Test
    fun `filtra estaciones y opciones del combustible electrico`() {
        val rows = listOf(
            RouteStationRow(
                station = station(1, "Carga y gasolina"),
                distanceMeters = 10.0,
                options = listOf(
                    option(1, "Carga y gasolina", "Eléctrico", "Eléctrico", 0.044, FuelType.ELECTRIC),
                    option(1, "Carga y gasolina", "Gasolina 95", "Gasolina 95", 0.08)
                )
            ),
            RouteStationRow(
                station = station(2, "Solo gasolina"),
                distanceMeters = 20.0,
                options = listOf(option(2, "Solo gasolina", "Gasolina 95", "Gasolina 95", 0.07))
            )
        )

        val filtered = filterRouteStationsByFuel(rows, FuelType.ELECTRIC)

        assertEquals(listOf("Carga y gasolina"), filtered.map { it.station.name })
        assertEquals(listOf(FuelType.ELECTRIC), filtered.single().options.map { it.fuelType })
    }

    @Test
    fun `disponibles por vehiculo incluyen electrico`() {
        val fuels = listOf(
            Fuel(id = 1, vehicleId = 1, name = "Eléctrico", type = FuelType.ELECTRIC),
            Fuel(id = 2, vehicleId = 1, name = "Gasolina 95", type = FuelType.GASOLINE_95)
        )

        assertEquals(
            listOf(FuelType.ELECTRIC, FuelType.GASOLINE_95),
            fuelTypesForVehicle(fuels, 1L)
        )
    }

    @Test
    fun `la seleccion de vehiculo compartida distingue coche concreto de modos globales`() {
        assertEquals(1L, VehicleSelection.Single(1L).singleVehicleId)
        assertNull(VehicleSelection.AllVehicles.singleVehicleId)
        assertNull(VehicleSelection.AllPrices.singleVehicleId)
    }
}
