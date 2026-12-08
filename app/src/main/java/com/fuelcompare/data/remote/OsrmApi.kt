package com.fuelcompare.data.remote

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * OSRM público para obtener la geometría de una ruta.
 * Base: https://router.project-osrm.org/
 */
interface OsrmApi {
    @GET("route/v1/driving/{coordinates}")
    suspend fun route(
        @Path("coordinates") coordinates: String,
        @Query("overview") overview: String = "full",
        @Query("geometries") geometries: String = "geojson",
        @Query("alternatives") alternatives: Boolean = false,
        @Query("exclude") exclude: String? = null
    ): OsrmResponse
}

data class OsrmResponse(
    val code: String? = null,
    val routes: List<OsrmRoute> = emptyList()
)

data class OsrmRoute(
    val distance: Double = 0.0,
    val duration: Double = 0.0,
    val geometry: OsrmGeometry? = null
)

data class OsrmGeometry(
    /** Pares [longitud, latitud] como devuelve GeoJSON. */
    val coordinates: List<List<Double>> = emptyList()
)

data class RouteResult(
    val distanceMeters: Double,
    val durationSeconds: Double,
    /** Pares (latitud, longitud) listos para GeoUtils. */
    val polyline: List<Pair<Double, Double>>
)

fun OsrmResponse.toRouteResult(): RouteResult? {
    val route = routes.firstOrNull() ?: return null
    val polyline = route.geometry?.coordinates.orEmpty()
        .mapNotNull { pair -> if (pair.size >= 2) pair[1] to pair[0] else null }
    return RouteResult(
        distanceMeters = route.distance,
        durationSeconds = route.duration,
        polyline = polyline
    )
}
