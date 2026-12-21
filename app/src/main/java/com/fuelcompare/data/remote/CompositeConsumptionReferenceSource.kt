package com.fuelcompare.data.remote

import javax.inject.Singleton

/**
 * FC-020: fuente compuesta de consumos de referencia (activa en la app).
 *
 * Une el catálogo local IDAE (`coches_idae.json`) con la base embebida de
 * modelos populares en España. Así una búsqueda como "volkswagen passat"
 * encuentra resultados aunque no esté en el catálogo IDAE.
 *
 * Se consultan ambas fuentes y se eliminan duplicados (misma etiqueta y
 * combustible); el catálogo IDAE tiene prioridad.
 *
 * La fuente EPA (`EpaConsumptionReferenceSource`) sigue sin conectarse: sus
 * peticiones son lentas y bloqueantes y solo cubren el mercado de EE.UU.
 */
@Singleton
class CompositeConsumptionReferenceSource(
    private val local: LocalSpanishCatalogSource,
    private val embedded: EmbeddedConsumptionReferenceSource
) : ConsumptionReferenceSource {

    override suspend fun search(query: String): List<ConsumptionReference> {
        if (query.isBlank()) return emptyList()
        return (local.search(query) + embedded.search(query))
            .distinctBy { it.vehicleLabel.lowercase() to it.fuelType }
            .take(20)
    }
}
