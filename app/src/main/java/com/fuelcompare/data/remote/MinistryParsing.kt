package com.fuelcompare.data.remote

import com.fuelcompare.data.model.FuelType
import com.google.gson.annotations.SerializedName
import java.io.InputStream
import java.io.InputStreamReader
import java.nio.charset.Charset
import java.text.Normalizer

/**
 * Estación del catálogo CSV del Geoportal. El CSV no trae precios, solo los
 * datos identificativos y la posición; los precios se piden aparte al REST.
 */
data class MetaStation(
    val id: String,
    val brand: String?,
    val address: String?,
    val town: String?,
    val province: String?,
    val latitude: Double,
    val longitude: Double,
    val searchText: String
)

/** Filtro que espera POST /busquedaEstacionesMapa. */
internal data class MapFilter(
    val tipoEstacion: String = "EESS",
    val idProvincia: String? = null,
    val idMunicipio: String? = null,
    val idProducto: Int,
    val rotulo: String = "",
    val eessEconomicas: Boolean = false,
    val conPlanesDescuento: Boolean = false,
    val horarioInicial: String = "",
    val horarioFinal: String = "",
    val calle: String = "",
    val numero: String = "",
    val codPostal: String = "",
    val tipoVenta: String? = null,
    val tipoServicio: String? = null,
    val idOperador: String? = null,
    val nombrePlan: String = "",
    val idTipoDestinatario: String? = null,
    val x0: Double? = null,
    val y0: Double? = null,
    val x1: Double? = null,
    val y1: Double? = null
)

internal data class MapSearchResponse(
    @SerializedName("estaciones") val estaciones: MapStations? = null,
    @SerializedName("errors") val errors: List<String>? = null
)

internal data class MapStations(
    @SerializedName("listaEstaciones") val listaEstaciones: List<MapStation>? = null
)

internal data class MapStation(
    @SerializedName("id") val id: Long? = null,
    @SerializedName("precio") val precio: Double? = null,
    @SerializedName("coordenadaX_dec") val longitude: Double? = null,
    @SerializedName("coordenadaY_dec") val latitude: Double? = null
)

/** Respuesta de GET /{id}/busquedaEstacionPrecio. */
internal data class StationPriceResponse(
    @SerializedName("precioGasolina95E5") val gasoline95: Double? = null,
    @SerializedName("precioGasolina98E5") val gasoline98: Double? = null,
    @SerializedName("precioGasoleoA") val dieselA: Double? = null,
    @SerializedName("precioGasoleoPremium") val dieselPremium: Double? = null,
    @SerializedName("precioGasesLicuados") val glp: Double? = null,
    @SerializedName("precioGasNatComp") val gnc: Double? = null
) {
    fun toFuelPrices(): Map<FuelType, Double> = buildMap {
        gasoline95?.let { put(FuelType.GASOLINE_95, it) }
        gasoline98?.let { put(FuelType.GASOLINE_98, it) }
        dieselA?.let { put(FuelType.DIESEL_A, it) }
        dieselPremium?.let { put(FuelType.DIESEL_B, it) }
        glp?.let { put(FuelType.GLP, it) }
        gnc?.let { put(FuelType.GNC, it) }
    }
}

/** IDs de producto del Geoportal -> tipo de combustible que usa la app. */
internal val PRODUCT_FUELS = listOf(
    1 to FuelType.GASOLINE_95,
    3 to FuelType.GASOLINE_98,
    4 to FuelType.DIESEL_A,
    5 to FuelType.DIESEL_B,
    17 to FuelType.GLP,
    18 to FuelType.GNC
)

private val CSV_CHARSET: Charset = Charset.forName("windows-1252")
private val DIACRITICS = Regex("\\p{M}+")

/** Parsea el CSV de estaciones (delimitado por '|') a objetos ligeros. */
fun parseMetadataCsv(input: InputStream): List<MetaStation> {
    val reader = InputStreamReader(input, CSV_CHARSET).buffered()
    val headerLine = reader.readLine() ?: return emptyList()
    val header = parsePipeLine(headerLine.removePrefix("\uFEFF"))
        .mapIndexed { index, name -> name.trim() to index }
        .toMap()
    if ("Id" !in header || "CoordenadaXDec" !in header || "CoordenadaYDec" !in header) {
        return emptyList()
    }

    val result = ArrayList<MetaStation>(12_000)
    while (true) {
        val line = reader.readLine() ?: break
        if (line.isBlank()) continue
        parseMetaStation(parsePipeLine(line), header)?.let { result += it }
    }
    return result
}

private fun parseMetaStation(columns: List<String>, header: Map<String, Int>): MetaStation? {
    fun value(name: String): String? =
        header[name]?.let { columns.getOrNull(it) }?.trim()?.takeIf { it.isNotEmpty() }

    val id = value("Id") ?: return null
    val longitude = parseSpanishDouble(value("CoordenadaXDec"))
        ?: parseSpanishDouble(value("CoordenadaX"))
        ?: return null
    val latitude = parseSpanishDouble(value("CoordenadaYDec"))
        ?: parseSpanishDouble(value("CoordenadaY"))
        ?: return null

    val brand = value("Rotulo")
    val address = value("Direccion")
    val municipality = value("Municipio")
    val town = value("Localidad") ?: municipality
    val province = value("Provincia")
    val searchText = normalizeForSearch(
        listOfNotNull(brand, address, municipality, town, province).joinToString(" ")
    )

    return MetaStation(
        id = id,
        brand = brand,
        address = address,
        town = town,
        province = province,
        latitude = latitude,
        longitude = longitude,
        searchText = searchText
    )
}

/**
 * Parser CSV mínimo para el formato '|' del Geoportal. Soporta campos entre
 * comillas dobles y comillas escapadas (""), aunque el catálogo actual no las
 * usa de forma habitual.
 */
fun parsePipeLine(line: String): List<String> {
    val fields = ArrayList<String>()
    val current = StringBuilder()
    var inQuotes = false
    var index = 0
    while (index < line.length) {
        val c = line[index]
        if (inQuotes) {
            if (c == '"') {
                if (index + 1 < line.length && line[index + 1] == '"') {
                    current.append('"')
                    index++
                } else {
                    inQuotes = false
                }
            } else {
                current.append(c)
            }
        } else {
            when (c) {
                '"' -> inQuotes = true
                '|' -> {
                    fields += current.toString()
                    current.setLength(0)
                }
                else -> current.append(c)
            }
        }
        index++
    }
    fields += current.toString()
    return fields
}

/** Minúsculas y sin tildes, para comparar búsquedas de forma tolerante. */
fun normalizeForSearch(value: String?): String {
    val text = value?.trim().orEmpty()
    if (text.isEmpty()) return ""
    return Normalizer.normalize(text, Normalizer.Form.NFD)
        .replace(DIACRITICS, "")
        .lowercase()
}
