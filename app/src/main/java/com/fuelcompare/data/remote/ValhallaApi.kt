package com.fuelcompare.data.remote

import retrofit2.http.Body
import retrofit2.http.POST

/**
 * Valhalla (openstreetmap.de) para enrutado gratuito.
 * Base: https://valhalla1.openstreetmap.de/
 *
 * Se usa en lugar de OSRM porque el servidor público de OSRM no soporta
 * `exclude=toll` ("InvalidValue Exclude flag combination is not supported"),
 * por lo que la opción «Evitar peajes» no tenía efecto.
 */
interface ValhallaApi {
    @POST("route")
    suspend fun route(@Body request: ValhallaRequest): ValhallaResponse
}

data class ValhallaRequest(
    val locations: List<ValhallaLocation>,
    val costing: String = "auto",
    val costing_options: ValhallaCostingOptions? = null,
    val directions_options: Map<String, String> = mapOf("units" to "kilometers")
)

data class ValhallaLocation(
    val lat: Double,
    val lon: Double
)

data class ValhallaCostingOptions(
    val auto: ValhallaAutoOptions? = null
)

data class ValhallaAutoOptions(
    val avoid_tolls: Boolean? = null
)

data class ValhallaResponse(
    val trip: ValhallaTrip? = null
)

data class ValhallaTrip(
    val summary: ValhallaSummary? = null,
    val legs: List<ValhallaLeg> = emptyList()
)

data class ValhallaSummary(
    val length: Double? = 0.0,
    val time: Double? = 0.0
)

data class ValhallaLeg(
    val shape: String? = null
)

fun ValhallaResponse.toRouteResult(): RouteResult? {
    val trip = trip ?: return null
    val polyline = trip.legs
        .mapNotNull { it.shape }
        .flatMap { decodePolyline6(it) }
    if (polyline.isEmpty()) return null
    return RouteResult(
        distanceMeters = (trip.summary?.length ?: 0.0) * 1000.0,
        durationSeconds = trip.summary?.time ?: 0.0,
        polyline = polyline
    )
}

/**
 * Decodifica una polilínea codificada con precisión 6 (formato de Valhalla).
 */
fun decodePolyline6(encoded: String): List<Pair<Double, Double>> {
    val result = mutableListOf<Pair<Double, Double>>()
    var index = 0
    var lat = 0
    var lon = 0
    val len = encoded.length
    while (index < len) {
        var b: Int
        var shift = 0
        var resultVal = 0
        do {
            if (index >= len) break
            b = encoded[index++].code - 63
            resultVal = resultVal or ((b and 0x1f) shl shift)
            shift += 5
        } while (b >= 0x20)
        val dlat = if ((resultVal and 1) != 0) -(resultVal shr 1) else (resultVal shr 1)
        lat += dlat

        shift = 0
        resultVal = 0
        do {
            if (index >= len) break
            b = encoded[index++].code - 63
            resultVal = resultVal or ((b and 0x1f) shl shift)
            shift += 5
        } while (b >= 0x20)
        val dlon = if ((resultVal and 1) != 0) -(resultVal shr 1) else (resultVal shr 1)
        lon += dlon

        result.add(lat / 1e6 to lon / 1e6)
    }
    return result
}
