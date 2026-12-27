package com.fuelcompare.data.remote

import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.POST

/**
 * Overpass API (OpenStreetMap) para localizar gasolineras (amenity=fuel).
 * Mirrors probados; el principal es overpass.kumi.systems.
 * Secundario: overpass-api.de (puede devolver 502 por saturación).
 */
interface OverpassApi {
    @FormUrlEncoded
    @POST("api/interpreter")
    suspend fun query(@Field("data") query: String): OverpassResponse

    /** Mirrors alternativos. Se cambia la base URL en Runtimevia buildConfig. */
    companion object {
        const val PRIMARY = "https://overpass.kumi.systems/"
        const val FALLBACK = "https://overpass-api.de/"
    }
}

data class OverpassResponse(val elements: List<OverpassElement> = emptyList())

data class OverpassElement(
    val type: String? = null,
    val id: Long = 0,
    val lat: Double? = null,
    val lon: Double? = null,
    val center: OverpassCenter? = null,
    val tags: Map<String, String>? = null
)

data class OverpassCenter(val lat: Double = 0.0, val lon: Double = 0.0)

/** Estación encontrada en OSM, antes de cruzarla con el Ministerio. */
data class OsmStation(
    val osmId: Long,
    val name: String,
    val brand: String?,
    val latitude: Double,
    val longitude: Double,
    val address: String?
)

// FC-033: el fallback se puede localizar en la capa de presentación, con el
// texto español como valor por defecto para conservar la API existente.
fun OverpassElement.toOsmStation(fallbackName: String = "Gasolinera"): OsmStation? {
    val lat = lat ?: center?.lat ?: return null
    val lon = lon ?: center?.lon ?: return null
    val tags = tags.orEmpty()
    val name = tags["name"] ?: tags["brand"] ?: tags["operator"] ?: fallbackName
    val street = listOfNotNull(tags["addr:street"], tags["addr:housenumber"])
        .joinToString(" ")
        .takeIf { it.isNotBlank() }
    return OsmStation(
        osmId = id,
        name = name,
        brand = tags["brand"] ?: tags["operator"],
        latitude = lat,
        longitude = lon,
        address = street
    )
}

object OverpassQuery {
    fun nearby(lat: Double, lon: Double, radiusMeters: Int): String = """
        [out:json][timeout:25];
        nwr["amenity"="fuel"](around:$radiusMeters,$lat,$lon);
        out center tags;
    """.trimIndent()
}