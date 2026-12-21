package com.fuelcompare.data.remote

import com.fuelcompare.data.model.FuelType

/**
 * Fuente de consumos de referencia (Spritmonitor).
 *
 * Spritmonitor no ofrece una API pública documentada y estable. Para no acoplar la app
 * a un scraping frágil, el acceso queda detrás de esta interfaz:
 *  - [NoopReferenceSource] es el valor por defecto: la app funciona con consumos manuales.
 *  - En el futuro se puede añadir una implementación con API key, scraping controlado
 *    o importación de CSV sin tocar el resto de la aplicación.
 *
 * Los datos son SIEMPRE una referencia editable, nunca obligatorios.
 */
interface ConsumptionReferenceSource {
    suspend fun search(query: String): List<ConsumptionReference>
}

data class ConsumptionReference(
    val vehicleLabel: String,
    val fuelType: FuelType,
    val averageL100: Double?,
    val minL100: Double?,
    val maxL100: Double?,
    val users: Int?,
    val sourceUrl: String? = null,
    /** FC-021: año/revisión de la referencia. Al elegirla se guarda como año del vehículo. */
    val year: Int? = null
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
 * "Volkswagen Passat 2.0 TDI". Ignora mayúsculas y acentos.
 */
fun matchesReferenceQuery(label: String, query: String): Boolean {
    val tokens = normalizeReferenceText(query).split(' ').filter { it.isNotBlank() }
    if (tokens.isEmpty()) return false
    val normalizedLabel = normalizeReferenceText(label)
    return tokens.all { normalizedLabel.contains(it) }
}

/** Minúsculas y sin acentos/diacríticos, para comparar etiquetas y consultas. */
fun normalizeReferenceText(text: String): String =
    text.lowercase()
        .replace("á", "a").replace("à", "a").replace("ä", "a")
        .replace("é", "e").replace("è", "e").replace("ë", "e").replace("ê", "e")
        .replace("í", "i").replace("ì", "i").replace("ï", "i")
        .replace("ó", "o").replace("ò", "o").replace("ö", "o")
        .replace("ú", "u").replace("ù", "u").replace("ü", "u")
        .replace("ñ", "n").replace("ç", "c")
