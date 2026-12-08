package com.fuelcompare.data.remote

import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Nominatim (OpenStreetMap) como último recurso de geocodificación.
 * Base: https://nominatim.openstreetmap.org/
 */
interface NominatimApi {
    @GET("search")
    suspend fun search(
        @Query("q") query: String,
        @Query("format") format: String = "jsonv2",
        @Query("limit") limit: Int = 5,
        @Query("countrycodes") countryCodes: String = "es"
    ): List<NominatimPlace>
}

data class NominatimPlace(
    val lat: String? = null,
    val lon: String? = null,
    @SerializedName("display_name") val displayName: String? = null
)

fun List<NominatimPlace>.toPlaceResults(): List<PlaceResult> =
    mapNotNull { place ->
        val latitude = place.lat?.toDoubleOrNull() ?: return@mapNotNull null
        val longitude = place.lon?.toDoubleOrNull() ?: return@mapNotNull null
        val name = place.displayName?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
        PlaceResult(latitude, longitude, name)
    }
