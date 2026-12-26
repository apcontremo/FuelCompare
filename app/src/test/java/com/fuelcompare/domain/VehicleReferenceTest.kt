package com.fuelcompare.domain

import com.fuelcompare.data.remote.displayLabel
import com.fuelcompare.data.remote.matchesReferenceQuery
import com.fuelcompare.data.remote.referenceTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VehicleReferenceTest {

    // FC-019: el nombre se deriva de marca y modelo.
    @Test
    fun `nombre derivado une marca y modelo recortados`() {
        assertEquals("Volkswagen Passat", derivedVehicleName(" Volkswagen ", " Passat "))
    }

    @Test
    fun `nombre derivado tolera campos vacios`() {
        assertEquals("Seat", derivedVehicleName("Seat", "  "))
        assertEquals("", derivedVehicleName("", ""))
    }

    @Test
    fun `nombre opcional respeta el escrito y si esta vacio usa marca y modelo`() {
        assertEquals("Coche de papá", effectiveVehicleName(" Coche de papá ", "Seat", "León"))
        assertEquals("Seat León", effectiveVehicleName("   ", "Seat", "León"))
        assertEquals("", effectiveVehicleName("", "", ""))
    }

    // FC-020: búsqueda de referencias por palabras en cualquier orden.
    @Test
    fun `busqueda coincide con palabras en cualquier orden y sin acentos`() {
        assertTrue(matchesReferenceQuery("Citroën C-Elysée 1.6 VTi", "c-elysee citroen"))
        assertTrue(matchesReferenceQuery("Volkswagen Passat 2.0 TDI", "passat volkswagen"))
        assertTrue(matchesReferenceQuery("Volkswagen Passat 2.0 TDI", "passat 2.0"))
        assertFalse(matchesReferenceQuery("Volkswagen Passat 2.0 TDI", "volkswagen golf"))
        assertFalse(matchesReferenceQuery("Volkswagen Passat 2.0 TDI", "   "))
    }

    @Test
    fun `la normalizacion ignora signos y acentos al tokenizar`() {
        assertEquals(listOf("peugeot", "c", "elysee", "1", "6"), referenceTokens("Peugeot C-Elysée 1.6"))
        assertEquals(listOf("passat", "2", "0", "tdi"), referenceTokens("Passat 2.0 TDI"))
    }

    @Test
    fun `etiqueta visible incluye el ano si existe`() {
        val ref = com.fuelcompare.data.remote.ConsumptionReference(
            vehicleLabel = "Peugeot 208 1.5 BlueHDi",
            fuelType = com.fuelcompare.data.model.FuelType.DIESEL_A,
            averageConsumption = 4.65,
            minConsumption = 4.2,
            maxConsumption = 5.1,
            users = null,
            year = 2019
        )
        assertEquals("Peugeot 208 1.5 BlueHDi (2019)", ref.displayLabel())
        assertTrue(ref.matchesReferenceQuery("208 2019"))
    }
}
