package com.fuelcompare.data.remote

import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Photon (OpenStreetMap) para geocodificación gratuita.
 * Base: https://photon.komoot.io/
 *
 * Se usa en lugar de Nominatim porque el servidor público de Nominatim
 * limita/bloquea con frecuencia las peticiones de apps (HTTP 429/629).
 */
interface PhotonApi {
    @GET("api/")
    suspend fun search(
        @Query("q") query: String,
        @Query("limit") limit: Int = 5
    ): PhotonResponse
}

data class PhotonResponse(
    val features: List<PhotonFeature> = emptyList()
)

data class PhotonFeature(
    val properties: PhotonProperties = PhotonProperties(),
    val geometry: PhotonGeometry? = null
)

data class PhotonProperties(
    val name: String? = null,
    val street: String? = null,
    val housenumber: String? = null,
    val postcode: String? = null,
    val city: String? = null,
    val district: String? = null,
    val state: String? = null,
    val country: String? = null,
    val countrycode: String? = null
)

data class PhotonGeometry(
    /** Pares [longitud, latitud] como devuelve GeoJSON. */
    val coordinates: List<Double> = emptyList()
)

/** Resultado de geocodificación listo para la UI. */
data class PlaceResult(
    val latitude: Double,
    val longitude: Double,
    val displayName: String
)

// FC-033: el fallback vacío se localiza desde quien llama; por defecto se
// mantiene el texto español para los tests JVM y llamadas existentes.
fun PhotonResponse.toPlaceResults(fallbackName: String = "Lugar"): List<PlaceResult> =
    features.mapNotNull { feature ->
        val coordinates = feature.geometry?.coordinates ?: return@mapNotNull null
        if (coordinates.size < 2) return@mapNotNull null

        val properties = feature.properties
        // La app está orientada a España: descartamos resultados de otros países.
        val countryCode = properties.countrycode?.uppercase()
        if (countryCode != null && countryCode != "ES") return@mapNotNull null

        val streetLine = listOfNotNull(properties.street, properties.housenumber)
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .takeIf { it.isNotBlank() }

        val displayName = listOfNotNull(
            properties.name,
            streetLine,
            properties.city,
            properties.state,
            properties.country
        )
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString(", ")
            .ifBlank { fallbackName }

        PlaceResult(
            latitude = coordinates[1],
            longitude = coordinates[0],
            displayName = displayName
        )
    }
