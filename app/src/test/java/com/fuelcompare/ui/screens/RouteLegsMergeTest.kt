package com.fuelcompare.ui.screens

import com.fuelcompare.data.model.Station
import com.fuelcompare.data.remote.RouteResult
import com.fuelcompare.data.repository.RouteStationsResult
import com.fuelcompare.data.repository.StationWithDistance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RouteLegsMergeTest {

    private fun station(id: Long, latitude: Double, longitude: Double) = Station(
        id = id,
        name = "Estación $id",
        latitude = latitude,
        longitude = longitude
    )

    private fun leg(
        distanceMeters: Double,
        polyline: List<Pair<Double, Double>>,
        stations: List<StationWithDistance>
    ) = RouteStationsResult(
        route = RouteResult(
            distanceMeters = distanceMeters,
            durationSeconds = 0.0,
            polyline = polyline
        ),
        stations = stations
    )

    @Test
    fun `la segunda etapa mide desde el origen y no desde la parada`() {
        // Origen (0,0) -> parada (0,0.1) -> destino (0,0.2), en línea recta.
        // La estación está a 0.19° del origen, es decir, al final del segundo tramo.
        val first = leg(
            distanceMeters = 11_132.0,
            polyline = listOf(0.0 to 0.0, 0.0 to 0.1),
            stations = emptyList()
        )
        val second = leg(
            distanceMeters = 11_132.0,
            polyline = listOf(0.0 to 0.1, 0.0 to 0.2),
            stations = listOf(
                StationWithDistance(
                    station = station(1, 0.0, 0.19),
                    distanceMeters = 50.0,
                    // Distancia errónea que daría el segundo tramo por separado.
                    alongRouteMeters = 10_000.0
                )
            )
        )

        val merged = mergeRouteLegs(first, second)

        assertEquals(22_264.0, merged.route.distanceMeters, 1.0)
        val along = merged.stations.single().alongRouteMeters!!
        // 0.19° de longitud en el ecuador ≈ 21,1 km desde el ORIGEN.
        assertEquals(21_150.0, along, 200.0)
        assertTrue("debe medir desde el origen, no desde la parada", along > 18_000.0)
    }

    @Test
    fun `una estación repetida aparece una sola vez`() {
        val waypoint = station(7, 0.0, 0.1)
        val first = leg(
            distanceMeters = 11_132.0,
            polyline = listOf(0.0 to 0.0, 0.0 to 0.1),
            stations = listOf(
                StationWithDistance(waypoint, distanceMeters = 120.0, alongRouteMeters = 11_000.0)
            )
        )
        val second = leg(
            distanceMeters = 11_132.0,
            polyline = listOf(0.0 to 0.1, 0.0 to 0.2),
            stations = listOf(
                StationWithDistance(waypoint, distanceMeters = 30.0, alongRouteMeters = 0.0)
            )
        )

        val merged = mergeRouteLegs(first, second)

        assertEquals(1, merged.stations.size)
        // Se queda con la copia más cercana a la ruta.
        assertEquals(30.0, merged.stations.single().distanceMeters, 1e-9)
        // Y su distancia desde el origen es la de la parada, no 0.
        assertEquals(11_132.0, merged.stations.single().alongRouteMeters!!, 50.0)
    }
}
