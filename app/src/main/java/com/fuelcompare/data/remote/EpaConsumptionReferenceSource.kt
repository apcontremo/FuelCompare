package com.fuelcompare.data.remote

import com.fuelcompare.data.model.FuelType
import okhttp3.OkHttpClient
import okhttp3.Request
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Fuente de consumos de referencia basada en la API pública de la EPA (EE.UU.).
 *
 * API gratuita, sin clave, legal: https://www.fueleconomy.gov/ws/rest/
 * Solo cubre vehículos vendidos en EE.UU. Muchos modelos europeos (Citroën, Seat, etc.)
 * no aparecen. En ese caso se hace fallback a [EmbeddedConsumptionReferenceSource].
 *
 * Conversión: MPG (galones US) → L/100 km:  L/100km = 235.215 / MPG
 */
@Singleton
class EpaConsumptionReferenceSource @Inject constructor(
    private val embedded: EmbeddedConsumptionReferenceSource
) : ConsumptionReferenceSource {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val baseUrl = "https://www.fueleconomy.gov/ws/rest"

    override suspend fun search(query: String): List<ConsumptionReference> {
        // Intentar EPA primero
        val epaResults = tryEpaSearch(query)
        if (epaResults.isNotEmpty()) return epaResults
        // Fallback a base embebida
        return embedded.search(query)
    }

    private fun tryEpaSearch(query: String): List<ConsumptionReference> {
        // Eliminar el año del query para obtener marca y modelo
        val extractedYear = extractYear(query)
        val withoutYear = query.replace(Regex("\\b(19|20)\\d{2}\\b"), "").trim()
        val parts = withoutYear.split(" ", limit = 2)
        if (parts.size < 2) return emptyList()

        val brand = parts[0]
        val model = parts.drop(1).joinToString(" ")

        // Si no hay año, probar años recientes
        val yearsToTry = if (extractedYear != null) {
            listOf(extractedYear)
        } else {
            (2024 downTo 2015).toList()
        }

        for (year in yearsToTry) {
            val results = tryEpaForYear(year, brand, model)
            if (results.isNotEmpty()) return results
        }
        return emptyList()
    }

    private fun tryEpaForYear(year: Int, brand: String, model: String): List<ConsumptionReference> {
        return try {
            // 1. Obtener opciones de vehículo
            val optionsUrl = "$baseUrl/vehicle/menu/options?year=$year&make=${urlEncode(brand)}&model=${urlEncode(model)}"
            val optionsXml = fetch(optionsUrl) ?: return emptyList()
            val vehicleIds = parseMenuItems(optionsXml)
            if (vehicleIds.isEmpty()) return emptyList()

            // 2. Obtener datos de cada vehículo (máximo 5)
            val results = mutableListOf<ConsumptionReference>()
            for (id in vehicleIds.take(5)) {
                val vehicleXml = fetch("$baseUrl/vehicle/$id") ?: continue
                val ref = parseVehicle(vehicleXml, year, brand, model)
                if (ref != null) results += ref
            }
            results
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun parseVehicle(xml: String, year: Int, brand: String, model: String): ConsumptionReference? {
        val combinedMpg = extractTag(xml, "comb08")?.toDoubleOrNull()
            ?: extractTag(xml, "combined08")?.toDoubleOrNull()
            ?: extractTag(xml, "city08")?.toDoubleOrNull()
            ?: return null
        if (combinedMpg <= 0) return null

        val consumption = 235.215 / combinedMpg
        val vehicleName = extractTag(xml, "make") ?: brand
        val vehicleModel = extractTag(xml, "model") ?: model
        val fuelTypeStr = extractTag(xml, "fuelType1") ?: extractTag(xml, "fuelType") ?: ""
        val fuelType = mapFuelType(fuelTypeStr)

        return ConsumptionReference(
            vehicleLabel = "$vehicleName $vehicleModel $year",
            fuelType = fuelType,
            averageL100 = consumption,
            minL100 = null,
            maxL100 = null,
            users = null,
            sourceUrl = "https://www.fueleconomy.gov/"
        )
    }

    private fun mapFuelType(epaFuelType: String): FuelType {
        val lower = epaFuelType.lowercase()
        return when {
            "electric" in lower -> FuelType.ELECTRIC
            "diesel" in lower -> FuelType.DIESEL_A
            "premium" in lower -> FuelType.GASOLINE_98
            "regular" in lower || "gasoline" in lower -> FuelType.GASOLINE_95
            "natural gas" in lower || "cng" in lower -> FuelType.GNC
            "hydrogen" in lower -> FuelType.HYDROGEN
            else -> FuelType.GASOLINE_95
        }
    }

    private fun extractYear(query: String): Int? {
        val regex = Regex("\\b(19|20)\\d{2}\\b")
        return regex.find(query)?.value?.toIntOrNull()
    }

    private fun fetch(url: String): String? {
        return try {
            val request = Request.Builder()
                .url(url)
                .header("Accept", "application/xml")
                .build()
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) response.body?.string() else null
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun parseMenuItems(xml: String): List<String> {
        val ids = mutableListOf<String>()
        try {
            val factory = XmlPullParserFactory.newInstance()
            val parser = factory.newPullParser()
            parser.setInput(StringReader(xml))
            var eventType = parser.eventType
            while (eventType != XmlPullParser.END_DOCUMENT) {
                if (eventType == XmlPullParser.START_TAG && parser.name == "value") {
                    parser.next()
                    val value = parser.text?.trim()
                    if (value != null && value.matches(Regex("\\d+"))) {
                        ids += value
                    }
                }
                eventType = parser.next()
            }
        } catch (e: Exception) {
            // ignore
        }
        return ids
    }

    private fun extractTag(xml: String, tag: String): String? {
        val regex = Regex("<$tag>([^<]*)</$tag>")
        return regex.find(xml)?.groupValues?.get(1)?.trim()?.takeIf { it.isNotEmpty() }
    }

    private fun urlEncode(text: String): String =
        java.net.URLEncoder.encode(text, "UTF-8").replace("+", "%20")
}
