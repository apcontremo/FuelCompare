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
    val sourceUrl: String? = null
)

class NoopReferenceSource : ConsumptionReferenceSource {
    override suspend fun search(query: String): List<ConsumptionReference> = emptyList()
}
