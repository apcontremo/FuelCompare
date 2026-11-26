package com.fuelcompare.data.remote

import com.fuelcompare.data.model.FuelType
import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import retrofit2.http.Headers

/**
 * API oficial de precios de carburantes del Ministerio de Industria.
 * Base: https://sedeaplicaciones.minetur.gob.es/ServiciosRESTCarburantes/PreciosCarburantes/
 *
 * Es una API pública, gratuita y sin clave, pero algunos despliegues exigen
 * headers Accept/User-Agent explícitos para evitar el 406 Not Acceptable.
 */
interface MinistryApi {
    @GET("EstacionesTerrestres/")
    @Headers("Accept: application/json", "User-Agent: FuelCompare/1.0")
    suspend fun allStations(): MinistryResponse
}

data class MinistryResponse(
    @SerializedName("ListaEESSPrecio") val stations: List<MinistryStationDto> = emptyList(),
    @SerializedName("Fecha") val date: String? = null
)

data class MinistryStationDto(
    @SerializedName("IDEESS") val id: String? = null,
    @SerializedName("Rótulo") val brand: String? = null,
    @SerializedName("Dirección") val address: String? = null,
    @SerializedName("Localidad") val town: String? = null,
    @SerializedName("Municipio") val municipality: String? = null,
    @SerializedName("Provincia") val province: String? = null,
    @SerializedName("Latitud") val latitude: String? = null,
    @SerializedName("Longitud (WGS84)") val longitude: String? = null,
    @SerializedName("Precio Gasolina 95 E5") val gasoline95: String? = null,
    @SerializedName("Precio Gasolina 98 E5") val gasoline98: String? = null,
    @SerializedName("Precio Gasoleo A") val dieselA: String? = null,
    @SerializedName("Precio Gasoleo Premium") val dieselPremium: String? = null,
    @SerializedName("Precio Gases licuados del petróleo") val glp: String? = null,
    @SerializedName("Precio Gas Natural Comprimido") val gnc: String? = null
)

/** Estación oficial normalizada. */
data class OfficialStation(
    val id: String,
    val brand: String?,
    val address: String?,
    val town: String?,
    val province: String?,
    val latitude: Double,
    val longitude: Double,
    val prices: Map<FuelType, Double>
)

fun MinistryStationDto.toOfficialStation(): OfficialStation? {
    val lat = parseSpanishDouble(latitude) ?: return null
    val lon = parseSpanishDouble(longitude) ?: return null
    val id = id?.trim().orEmpty()
    if (id.isEmpty()) return null

    val prices = buildMap {
        parseSpanishDouble(gasoline95)?.let { put(FuelType.GASOLINE_95, it) }
        parseSpanishDouble(gasoline98)?.let { put(FuelType.GASOLINE_98, it) }
        parseSpanishDouble(dieselA)?.let { put(FuelType.DIESEL_A, it) }
        parseSpanishDouble(dieselPremium)?.let { put(FuelType.DIESEL_B, it) }
        parseSpanishDouble(glp)?.let { put(FuelType.GLP, it) }
        parseSpanishDouble(gnc)?.let { put(FuelType.GNC, it) }
    }
    return OfficialStation(
        id = id,
        brand = brand?.trim()?.takeIf { it.isNotEmpty() },
        address = address?.trim(),
        town = town?.trim(),
        province = province?.trim(),
        latitude = lat,
        longitude = lon,
        prices = prices
    )
}

/**
 * Convierte "1,459" (coma decimal del Ministerio) o "1.459" en Double.
 * Si hay coma, los puntos se tratan como separadores de miles; si no, el punto
 * se respeta como separador decimal.
 */
fun parseSpanishDouble(raw: String?): Double? {
    val text = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val normalized = if (',' in text) text.replace(".", "").replace(',', '.') else text
    return normalized.toDoubleOrNull()
}