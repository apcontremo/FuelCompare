package com.fuelcompare.ui.screens

import com.fuelcompare.data.model.FuelType
import com.fuelcompare.data.model.Station
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RouteBreakEvenTest {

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
        costPerKm: Double? = 0.08,
        vehicleId: Long = 1,
        fuelName: String = "Gasolina 95"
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
        fuelType = FuelType.GASOLINE_95
    )

    private fun row(
        id: Long,
        name: String,
        detourMeters: Double?,
        option: HomeFuelOption
    ) = RouteStationRow(
        station = station(id, name),
        distanceMeters = 100.0,
        options = listOf(option),
        detourMeters = detourMeters
    )

    // FC-040: con 0,16 € de desvío y 0,10 €/L de diferencia, el punto de equilibrio está en 1,6 L.
    @Test
    fun `la estacion en ruta gana con pocos litros y la del desvio desde el equilibrio`() {
        val enRuta = row(
            id = 1,
            name = "En ruta",
            detourMeters = 0.0,
            option = option(1, "En ruta", pricePerLiter = 1.30)
        )
        val conDesvio = row(
            id = 2,
            name = "Con desvío",
            detourMeters = 2_000.0,
            option = option(2, "Con desvío", pricePerLiter = 1.20)
        )

        val result = listOf(enRuta, conDesvio).withDetourBreakEven()
        val cerca = result.first { it.station.id == 1L }.options.single()
        val lejos = result.first { it.station.id == 2L }.options.single()

        assertTrue(cerca.onCheapestEnvelope)
        assertNull(cerca.cheapestFromLiters)
        assertEquals(1.6, cerca.cheapestToLiters!!, 0.0001)
        assertTrue(lejos.onCheapestEnvelope)
        assertEquals(1.6, lejos.cheapestFromLiters!!, 0.0001)
        assertNull(lejos.cheapestToLiters)
    }

    @Test
    fun `una opcion peor de precio y con desvio nunca es la mas barata`() {
        val enRuta = row(
            id = 1,
            name = "En ruta",
            detourMeters = 0.0,
            option = option(1, "En ruta", pricePerLiter = 1.20)
        )
        val conDesvio = row(
            id = 2,
            name = "Con desvío",
            detourMeters = 1_000.0,
            option = option(2, "Con desvío", pricePerLiter = 1.30)
        )

        val result = listOf(enRuta, conDesvio).withDetourBreakEven()
        val cerca = result.first { it.station.id == 1L }.options.single()
        val lejos = result.first { it.station.id == 2L }.options.single()

        assertTrue(cerca.onCheapestEnvelope)
        assertNull(cerca.cheapestFromLiters)
        assertNull(cerca.cheapestToLiters)
        assertFalse(lejos.onCheapestEnvelope)
        assertNull(lejos.cheapestFromLiters)
        assertNull(lejos.cheapestToLiters)
    }

    @Test
    fun `solo compiten opciones del mismo vehiculo y combustible`() {
        val gasolina = row(
            id = 1,
            name = "Gasolina en ruta",
            detourMeters = 0.0,
            option = option(1, "Gasolina en ruta", pricePerLiter = 1.30, vehicleId = 1)
        )
        val gasolinaDesvio = row(
            id = 2,
            name = "Gasolina con desvío",
            detourMeters = 2_000.0,
            option = option(2, "Gasolina con desvío", pricePerLiter = 1.20, vehicleId = 1)
        )
        val otroVehiculo = row(
            id = 3,
            name = "Otro coche",
            detourMeters = 0.0,
            option = option(3, "Otro coche", pricePerLiter = 1.10, vehicleId = 2)
        )

        val result = listOf(gasolina, gasolinaDesvio, otroVehiculo).withDetourBreakEven()
        val cerca = result.first { it.station.id == 1L }.options.single()
        val lejos = result.first { it.station.id == 2L }.options.single()
        val ajeno = result.first { it.station.id == 3L }.options.single()

        assertEquals(1.6, cerca.cheapestToLiters!!, 0.0001)
        assertEquals(1.6, lejos.cheapestFromLiters!!, 0.0001)
        assertFalse(ajeno.onCheapestEnvelope)
    }

    // FC-042: la estación contraria se identifica por municipio, no por distancia.
    @Test
    fun `el nombre de la estacion contraparte incluye su municipio si existe`() {
        assertEquals("Ballenoil (Zaragoza)", stationNameWithTown("Ballenoil", "Zaragoza"))
        assertEquals("Ballenoil", stationNameWithTown("Ballenoil", null))
        assertEquals("Ballenoil", stationNameWithTown("Ballenoil", "  "))
    }

    @Test
    fun `sin desvio calculado no se muestra punto de equilibrio`() {
        val enRuta = row(
            id = 1,
            name = "En ruta",
            detourMeters = 0.0,
            option = option(1, "En ruta", pricePerLiter = 1.30)
        )
        val pendiente = row(
            id = 2,
            name = "Pendiente",
            detourMeters = null,
            option = option(2, "Pendiente", pricePerLiter = 1.20)
        )

        val result = listOf(enRuta, pendiente).withDetourBreakEven()

        assertTrue(result.flatMap { it.options }.none { it.onCheapestEnvelope })
        assertTrue(result.flatMap { it.options }.all {
            it.cheapestFromLiters == null && it.cheapestToLiters == null
        })
    }
}
