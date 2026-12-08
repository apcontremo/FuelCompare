package com.fuelcompare.ui.screens

import com.fuelcompare.data.model.Station
import org.junit.Assert.assertEquals
import org.junit.Test

class RouteSortingTest {

    private fun station(id: Long, name: String) = Station(
        id = id,
        name = name,
        latitude = 0.0,
        longitude = 0.0
    )

    private fun row(
        id: Long,
        name: String,
        distanceMeters: Double,
        costPerKm: Double?
    ) = RouteStationRow(
        station = station(id, name),
        distanceMeters = distanceMeters,
        options = listOf(
            HomeFuelOption(
                stationId = id,
                stationName = name,
                stationBrand = null,
                stationAddress = null,
                distanceMeters = distanceMeters,
                vehicleId = 1,
                vehicleName = "Coche",
                fuelName = "Gasolina 95",
                fuelTypeLabel = "Gasolina 95",
                pricePerLiter = 1.30,
                effectivePricePerLiter = 1.30,
                costPerKm = costPerKm
            )
        )
    )

    @Test
    fun `a igual precio gana la estacion mas cercana a la ruta`() {
        val enRuta = row(1, "En ruta", distanceMeters = 20.0, costPerKm = 0.08)
        val desvio = row(2, "Desvio", distanceMeters = 2_000.0, costPerKm = 0.08)

        val sorted = listOf(desvio, enRuta).sortedForRoute()

        assertEquals(listOf("En ruta", "Desvio"), sorted.map { it.station.name })
    }

    @Test
    fun `precios que se ven iguales desempatan por cercania`() {
        // 1,298 y 1,299 €/L se muestran ambos como 1,30 y como 0,0805 €/km.
        val precioBaratoLejos = row(1, "1,298", distanceMeters = 1_200.0, costPerKm = 1.298 / 100.0 * 6.2)
        val precioIgualCerca = row(2, "1,299", distanceMeters = 22.0, costPerKm = 1.299 / 100.0 * 6.2)

        val sorted = listOf(precioBaratoLejos, precioIgualCerca).sortedForRoute()

        assertEquals(listOf("1,299", "1,298"), sorted.map { it.station.name })
    }

    @Test
    fun `el coste por km pesa mas que la cercania`() {
        val barata = row(1, "Barata", distanceMeters = 2_000.0, costPerKm = 0.07)
        val cerca = row(2, "Cerca", distanceMeters = 10.0, costPerKm = 0.08)

        val sorted = listOf(cerca, barata).sortedForRoute()

        assertEquals(listOf("Barata", "Cerca"), sorted.map { it.station.name })
    }

    @Test
    fun `las estaciones sin opciones van al final`() {
        val sinOpciones = RouteStationRow(
            station = station(3, "Sin opciones"),
            distanceMeters = 5.0,
            options = emptyList()
        )
        val conOpciones = row(4, "Con opciones", distanceMeters = 1_000.0, costPerKm = 0.08)

        val sorted = listOf(sinOpciones, conOpciones).sortedForRoute()

        assertEquals(listOf("Con opciones", "Sin opciones"), sorted.map { it.station.name })
    }
}
