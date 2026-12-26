package com.fuelcompare.ui.screens

import com.fuelcompare.data.model.Fuel
import com.fuelcompare.data.model.FuelType
import com.fuelcompare.data.model.Vehicle
import org.junit.Assert.assertEquals
import org.junit.Test

// FC-030: sin vehículos (o con un vehículo sin combustibles con consumo
// efectivo) la selección efectiva pasa a "Todos", mostrando todas las
// estaciones y todos los precios.

class EffectiveVehicleSelectionTest {

    private fun vehicle(id: Long) = Vehicle(id = id, name = "Vehículo $id")

    private fun fuel(vehicleId: Long, consumption: Double?) = Fuel(
        vehicleId = vehicleId,
        name = "Combustible $vehicleId",
        type = FuelType.OTHER,
        referenceConsumption = consumption
    )

    @Test
    fun `sin vehículos la selección pasa a Todos`() {
        val result = effectiveVehicleSelection(
            selection = VehicleSelection.AllVehicles,
            vehicles = emptyList(),
            fuels = emptyList()
        )
        assertEquals(VehicleSelection.AllPrices, result)
    }

    @Test
    fun `vehículo sin combustibles la selección pasa a Todos`() {
        val result = effectiveVehicleSelection(
            selection = VehicleSelection.AllVehicles,
            vehicles = listOf(vehicle(1)),
            fuels = emptyList()
        )
        assertEquals(VehicleSelection.AllPrices, result)
    }

    @Test
    fun `combustible sin consumo la selección pasa a Todos`() {
        val result = effectiveVehicleSelection(
            selection = VehicleSelection.AllVehicles,
            vehicles = listOf(vehicle(1)),
            fuels = listOf(fuel(1, null))
        )
        assertEquals(VehicleSelection.AllPrices, result)
    }

    @Test
    fun `selección de un vehículo sin combustible pasa a Todos`() {
        val result = effectiveVehicleSelection(
            selection = VehicleSelection.Single(1),
            vehicles = listOf(vehicle(1)),
            fuels = listOf(fuel(1, null))
        )
        assertEquals(VehicleSelection.AllPrices, result)
    }

    @Test
    fun `selección de un vehículo inexistente pasa a Todos`() {
        val result = effectiveVehicleSelection(
            selection = VehicleSelection.Single(99),
            vehicles = listOf(vehicle(1)),
            fuels = listOf(fuel(1, 6.0))
        )
        assertEquals(VehicleSelection.AllPrices, result)
    }

    @Test
    fun `vehículo con consumo válido mantiene la selección`() {
        val result = effectiveVehicleSelection(
            selection = VehicleSelection.AllVehicles,
            vehicles = listOf(vehicle(1)),
            fuels = listOf(fuel(1, 6.0))
        )
        assertEquals(VehicleSelection.AllVehicles, result)
    }

    @Test
    fun `selección de un vehículo con consumo válido se mantiene`() {
        val result = effectiveVehicleSelection(
            selection = VehicleSelection.Single(1),
            vehicles = listOf(vehicle(1)),
            fuels = listOf(fuel(1, 6.0))
        )
        assertEquals(VehicleSelection.Single(1), result)
    }

    @Test
    fun `selección Todos se mantiene con vehículo válido`() {
        val result = effectiveVehicleSelection(
            selection = VehicleSelection.AllPrices,
            vehicles = listOf(vehicle(1)),
            fuels = listOf(fuel(1, 6.0))
        )
        assertEquals(VehicleSelection.AllPrices, result)
    }

    @Test
    fun `combustible con consumo manual nulo y referencia nula pasa a Todos`() {
        val f = Fuel(
            vehicleId = 1,
            name = "Combustible manual",
            type = FuelType.OTHER,
            manualConsumption = null
        )
        val result = effectiveVehicleSelection(
            selection = VehicleSelection.AllVehicles,
            vehicles = listOf(vehicle(1)),
            fuels = listOf(f)
        )
        assertEquals(VehicleSelection.AllPrices, result)
    }

    // FC-031: un vehículo eléctrico con consumo en kWh/100 km es válido.
    @Test
    fun `vehiculo electrico con consumo en kwh se mantiene seleccionado`() {
        val electricFuel = Fuel(
            vehicleId = 1,
            name = "Eléctrico",
            type = FuelType.ELECTRIC,
            referenceConsumption = 17.6
        )
        val result = effectiveVehicleSelection(
            selection = VehicleSelection.Single(1),
            vehicles = listOf(vehicle(1)),
            fuels = listOf(electricFuel)
        )
        assertEquals(VehicleSelection.Single(1), result)
    }

    @Test
    fun `combustible con consumo manual definido cuenta como válido`() {
        val f = Fuel(
            vehicleId = 1,
            name = "Combustible manual",
            type = FuelType.OTHER,
            manualConsumption = 7.5
        )
        val result = effectiveVehicleSelection(
            selection = VehicleSelection.AllVehicles,
            vehicles = listOf(vehicle(1)),
            fuels = listOf(f)
        )
        assertEquals(VehicleSelection.AllVehicles, result)
    }
}
