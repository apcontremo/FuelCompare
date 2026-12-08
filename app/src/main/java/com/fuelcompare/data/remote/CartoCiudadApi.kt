package com.fuelcompare.data.remote

import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Geocodificador oficial de CartoCiudad (IGN/CNIG). Cubre España y está
 * pensado para autocompletado de direcciones, así que sirve de respaldo
 * cuando Photon no responde.
 *
 * Base: https://www.cartociudad.es/geocoder/api/geocoder/
 */
interface CartoCiudadApi {
    /** Lista de candidatos para el autocompletado. */
    @GET("candidates")
    suspend fun candidates(
        @Query("q") query: String,
        @Query("limit") limit: Int = 5
    ): List<CartoCiudadCandidate>

    /** Mejor resultado con coordenadas, para geocodificar la ruta. */
    @GET("find")
    suspend fun find(@Query("q") query: String): CartoCiudadPlace?
}

data class CartoCiudadCandidate(
    val address: String? = null,
    val type: String? = null,
    val lat: Double? = null,
    val lng: Double? = null
)

/**
 * CartoCiudad devuelve municipios al final de la lista. Para el autocompletado
 * se priorizan los nombres que empiezan por lo escrito y, después, los
 * municipios/poblaciones sobre calles y puntos de interés.
 */
fun List<CartoCiudadCandidate>.sortedForSuggestions(query: String): List<CartoCiudadCandidate> {
    val normalized = query.trim().lowercase()
    fun rank(candidate: CartoCiudadCandidate): Int {
        val address = candidate.address?.lowercase().orEmpty()
        return when {
            address.startsWith(normalized) -> 0
            candidate.type.equals("Municipio", ignoreCase = true) -> 1
            candidate.type.equals("poblacion", ignoreCase = true) -> 2
            else -> 3
        }
    }
    return sortedWith(
        compareBy<CartoCiudadCandidate> { rank(it) }
            .thenBy { it.address?.length ?: Int.MAX_VALUE }
    )
}

data class CartoCiudadPlace(
    val address: String? = null,
    val lat: Double? = null,
    val lng: Double? = null
)

fun List<CartoCiudadCandidate>.toPlaceResults(): List<PlaceResult> =
    mapNotNull { candidate ->
        val name = candidate.address?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
        PlaceResult(
            latitude = candidate.lat ?: 0.0,
            longitude = candidate.lng ?: 0.0,
            displayName = name
        )
    }

fun CartoCiudadPlace?.toPlaceResult(): PlaceResult? {
    if (this == null) return null
    val latitude = lat ?: return null
    val longitude = lng ?: return null
    if (latitude == 0.0 && longitude == 0.0) return null
    val name = address?.takeIf { it.isNotBlank() } ?: return null
    return PlaceResult(latitude, longitude, name)
}
