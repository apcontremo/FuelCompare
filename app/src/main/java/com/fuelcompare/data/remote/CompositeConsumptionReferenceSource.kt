package com.fuelcompare.data.remote

import javax.inject.Inject
import javax.inject.Singleton

/**
 * Fuente compuesta de consumos de referencia.
 *
 * 1. Intenta la API pública de la EPA (EE.UU.) — gratuita, legal, sin clave.
 * 2. Si la EPA no tiene el vehículo (modelos europeos no vendidos en EE.UU.),
 *    hace fallback a la base embebida con modelos populares en España.
 *
 * La base embebida es limitada y se mantiene solo como fallback.
 * No se puede mantener una BD completa para todos los usuarios.
 */
@Singleton
class CompositeConsumptionReferenceSource @Inject constructor(
    private val epa: EpaConsumptionReferenceSource,
    private val embedded: EmbeddedConsumptionReferenceSource
) : ConsumptionReferenceSource {
    override suspend fun search(query: String): List<ConsumptionReference> {
        val epaResults = epa.search(query)
        if (epaResults.isNotEmpty()) return epaResults
        return embedded.search(query)
    }
}
