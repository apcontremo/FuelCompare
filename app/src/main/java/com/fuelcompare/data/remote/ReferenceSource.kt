package com.fuelcompare.data.remote

import com.fuelcompare.data.model.FuelType
import java.text.Normalizer

/**
 * Fuente de consumos de referencia.
 *
 * FC-007: la búsqueda se hace online contra la base de datos pública del IDAE
 * (`coches.idae.es`), sin catálogo local de modelos. Cuando el usuario elige
 * una referencia, su consumo/rango se guarda en Room dentro del vehículo.
 *
 * Los datos son SIEMPRE una referencia editable, nunca obligatorios.
 */
interface ConsumptionReferenceSource {
    suspend fun search(query: String): List<ConsumptionReference>
}

data class ConsumptionReference(
    val vehicleLabel: String,
    val fuelType: FuelType,
    /** Consumo medio por 100 km en la unidad del combustible: L/100 km o kWh/100 km (FC-031). */
    val averageConsumption: Double?,
    val minConsumption: Double?,
    val maxConsumption: Double?,
    val users: Int?,
    val sourceUrl: String? = null,
    /** FC-021: año/revisión de la referencia. Al elegirla se guarda como año del vehículo. */
    val year: Int? = null,
    /** Marca y modelo limpios para rellenar el formulario del vehículo. */
    val brand: String? = null,
    val model: String? = null
)

// FC-021: etiqueta visible con el año de la revisión, p. ej. "VW Passat B8 2.0 TDI 150 CV (2016)".
fun ConsumptionReference.displayLabel(): String =
    year?.let { "$vehicleLabel ($it)" } ?: vehicleLabel

/** FC-021: permite buscar también por año ("passat 2016") además de por marca/modelo/versión. */
fun ConsumptionReference.matchesReferenceQuery(query: String): Boolean =
    matchesReferenceQuery(
        listOfNotNull(vehicleLabel, year?.toString()).joinToString(" "),
        query
    )

class NoopReferenceSource : ConsumptionReferenceSource {
    override suspend fun search(query: String): List<ConsumptionReference> = emptyList()
}

/**
 * FC-020: búsqueda de referencias por palabras sueltas en cualquier orden.
 * "volkswagen passat", "passat volkswagen" o "passat 2.0" encuentran
 * "Volkswagen Passat 2.0 TDI". Ignora mayúsculas, acentos y signos.
 */
fun matchesReferenceQuery(label: String, query: String): Boolean {
    val tokens = referenceTokens(query)
    if (tokens.isEmpty()) return false
    val normalizedLabel = normalizeReferenceText(label)
    return tokens.all { normalizedLabel.contains(it) }
}

/** Minúsculas, sin acentos y con signos convertidos en espacios, para comparar etiquetas y consultas. */
fun normalizeReferenceText(text: String): String =
    Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "")
        .replace(Regex("[^a-z0-9]+"), " ")
        .trim()

fun referenceTokens(text: String): List<String> =
    normalizeReferenceText(text).split(' ').filter { it.isNotBlank() }
