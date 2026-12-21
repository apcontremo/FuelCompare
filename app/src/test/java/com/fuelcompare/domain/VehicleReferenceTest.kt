package com.fuelcompare.domain

import com.fuelcompare.data.model.FuelType
import com.fuelcompare.data.remote.EmbeddedConsumptionReferenceSource
import com.fuelcompare.data.remote.displayLabel
import com.fuelcompare.data.remote.matchesReferenceQuery
import kotlinx.coroutines.runBlocking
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
    fun `volkswagen passat tiene resultados en la base embebida`() = runBlocking {
        val results = EmbeddedConsumptionReferenceSource().search("volkswagen passat")
        assertTrue(results.isNotEmpty())
        assertTrue(results.all { it.vehicleLabel.startsWith("Volkswagen Passat") })
        assertTrue(results.any { it.fuelType == FuelType.DIESEL_A })
        assertTrue(results.any { it.fuelType == FuelType.GASOLINE_95 })
        assertTrue(results.all { it.averageL100 != null && it.averageL100!! > 0.0 })
    }

    // FC-021: las revisiones del Passat llevan año y la búsqueda admite filtrar por año.
    @Test
    fun `passat 2_0 tdi distingue revisiones con su año`() = runBlocking {
        val results = EmbeddedConsumptionReferenceSource().search("volkswagen passat 2.0 tdi")
        val tdiRevisions = results.filter { "2.0 TDI" in it.vehicleLabel }
        assertTrue(tdiRevisions.size >= 2)
        assertTrue(tdiRevisions.all { it.year != null })
        assertEquals(tdiRevisions.size, tdiRevisions.map { it.year }.distinct().size)
        assertTrue(tdiRevisions.any { it.vehicleLabel.contains("B8") && it.year == 2016 })
        assertTrue(tdiRevisions.any { it.vehicleLabel.contains("B7") && it.year == 2012 })
    }

    @Test
    fun `busqueda por año encuentra la revision correcta`() = runBlocking {
        val results = EmbeddedConsumptionReferenceSource().search("passat 2012")
        assertTrue(results.isNotEmpty())
        assertTrue(results.all { it.vehicleLabel.startsWith("Volkswagen Passat B7") && it.year == 2012 })
    }

    @Test
    fun `etiqueta visible incluye el año y la busqueda por palabras sigue funcionando`() = runBlocking {
        val ref = EmbeddedConsumptionReferenceSource().search("passat b8 2.0 tdi 190").firstOrNull()
        assertTrue(ref != null)
        assertEquals("Volkswagen Passat B8 2.0 TDI 190 CV (2017)", ref!!.displayLabel())
        assertTrue(ref.matchesReferenceQuery("passat volkswagen 2017"))
    }
}
