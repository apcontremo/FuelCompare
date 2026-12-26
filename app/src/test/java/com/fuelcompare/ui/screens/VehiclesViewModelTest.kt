package com.fuelcompare.ui.screens

import com.fuelcompare.data.model.ConsumptionSource
import com.fuelcompare.data.model.FuelType
import com.fuelcompare.data.remote.ConsumptionReference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// FC-035: al crear el vehículo desde una referencia se añade su combustible
// por defecto (tipo, consumo y rango de la referencia elegida).
class VehiclesViewModelTest {

    @Test
    fun `fuelFromReference crea el combustible por defecto con el tipo y el consumo de la referencia`() {
        val reference = ConsumptionReference(
            vehicleLabel = "Ford Focus 1999",
            fuelType = FuelType.DIESEL_A,
            averageConsumption = 5.5,
            minConsumption = 5.0,
            maxConsumption = 6.0,
            users = 3,
            brand = "Ford",
            model = "Focus"
        )
        val fuel = fuelFromReference(vehicleId = 7L, reference = reference)

        assertEquals(7L, fuel.vehicleId)
        assertEquals(FuelType.DIESEL_A, fuel.type)
        assertEquals("Diésel A", fuel.name)
        assertEquals(5.5, fuel.referenceConsumption)
        assertEquals(5.0, fuel.referenceMin)
        assertEquals(6.0, fuel.referenceMax)
        assertEquals(3, fuel.referenceUsers)
        assertEquals(ConsumptionSource.REFERENCE, fuel.activeSource)
        assertNull(fuel.manualConsumption)
        assertNull(fuel.calculatedConsumption)
        assertNull(fuel.tankCapacityLiters)
    }

    @Test
    fun `defaultReference devuelve la primera referencia de la lista`() {
        val first = ConsumptionReference(
            vehicleLabel = "Ford Focus 1999",
            fuelType = FuelType.DIESEL_A,
            averageConsumption = 5.5,
            minConsumption = 5.0,
            maxConsumption = 6.0,
            users = 3
        )
        val second = ConsumptionReference(
            vehicleLabel = "Ford Focus 2.0",
            fuelType = FuelType.DIESEL_A,
            averageConsumption = 6.0,
            minConsumption = 5.5,
            maxConsumption = 6.5,
            users = 1
        )
        val results = listOf(first, second)
        val chosen = defaultReference(results)
        assertEquals(first, chosen)
    }
}
