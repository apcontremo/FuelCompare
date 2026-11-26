package com.fuelcompare.data.remote

import android.content.Context
import com.fuelcompare.data.model.FuelType
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Fuente de consumos de referencia que lee un catálogo local en formato JSON.
 *
 * El archivo `assets/coches_idae.json` se genera externamente (ej. con un script
 * Python que scrapea o descarga datos del IDAE) y se empaqueta en el APK.
 *
 * Campos del JSON:
 *   - marca: String (ej. "Citroën")
 *   - modelo: String (ej. "C-Elysée")
 *   - version: String (ej. "1.6 VTi")
 *   - combustible: String ("Gasolina", "Diésel", "GLP", "GNC", "Eléctrico", "Híbrido")
 *   - potenciaCv: Int? (ej. 115)
 *   - consumoL100km: Double? (ej. 7.33)
 *   - consumoKwh100km: Double? (ej. 14.5, solo eléctricos)
 *
 * El label del vehículo se construye como "marca modelo version".
 * Los consumos son editables por el usuario (referencia inicial).
 */
@Singleton
class LocalSpanishCatalogSource @Inject constructor(
    @ApplicationContext private val context: Context
) : ConsumptionReferenceSource {

    private val gson = Gson()

    private val entries: List<IdaeEntry> by lazy {
        try {
            val json = context.assets.open("coches_idae.json").bufferedReader().use { it.readText() }
            val catalog = gson.fromJson(json, IdaeCatalog::class.java)
            catalog.vehicles ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    override suspend fun search(query: String): List<ConsumptionReference> {
        val q = normalize(query)
        return entries
            .filter { entry ->
                val label = "${entry.marca} ${entry.modelo} ${entry.version}".lowercase()
                normalize(label).contains(q)
            }
            .map { entry ->
                ConsumptionReference(
                    vehicleLabel = "${entry.marca} ${entry.modelo} ${entry.version}".trim(),
                    fuelType = mapFuelType(entry.combustible),
                    averageL100 = entry.consumoL100km,
                    minL100 = null,
                    maxL100 = null,
                    users = null,
                    sourceUrl = "https://coches.idae.es"
                )
            }
            .take(20)
    }

    private fun mapFuelType(combustible: String?): FuelType {
        val lower = combustible?.lowercase() ?: ""
        return when {
            "eléctrico" in lower || "electrico" in lower -> FuelType.ELECTRIC
            "diésel" in lower || "diesel" in lower -> FuelType.DIESEL_A
            "glp" in lower -> FuelType.GLP
            "gnc" in lower || "gas natural" in lower -> FuelType.GNC
            "híbrido" in lower || "hibrido" in lower -> FuelType.GASOLINE_95
            "gasolina" in lower -> FuelType.GASOLINE_95
            else -> FuelType.OTHER
        }
    }

    private fun normalize(text: String): String =
        text.lowercase()
            .replace("á", "a").replace("à", "a").replace("ä", "a")
            .replace("é", "e").replace("è", "e").replace("ë", "e").replace("ê", "e")
            .replace("í", "i").replace("ì", "i").replace("ï", "i")
            .replace("ó", "o").replace("ò", "o").replace("ö", "o")
            .replace("ú", "u").replace("ù", "u").replace("ü", "u")
            .replace("ñ", "n").replace("ç", "c")

    // DTOs para Gson
    data class IdaeCatalog(
        @SerializedName("vehicles") val vehicles: List<IdaeEntry>? = null
    )

    data class IdaeEntry(
        @SerializedName("marca") val marca: String? = null,
        @SerializedName("modelo") val modelo: String? = null,
        @SerializedName("version") val version: String? = null,
        @SerializedName("combustible") val combustible: String? = null,
        @SerializedName("potenciaCv") val potenciaCv: Int? = null,
        @SerializedName("consumoL100km") val consumoL100km: Double? = null,
        @SerializedName("consumoKwh100km") val consumoKwh100km: Double? = null
    )
}
