package com.fuelcompare.data.remote

import com.fuelcompare.data.model.FuelType

/** Estación oficial normalizada, independiente del formato de origen. */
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

/**
 * Resultado de una caja del Geoportal. [pricesComplete] es false si algún
 * producto falló (p. ej. 503 parcial) o si se usó el catálogo sin precios.
 */
data class StationsInBoxResult(
    val stations: List<OfficialStation>,
    val pricesComplete: Boolean
)

/**
 * Convierte "1,459" (coma decimal) o "1.459" en Double.
 * Si hay coma, los puntos se tratan como separadores de miles; si no, el punto
 * se respeta como separador decimal.
 */
fun parseSpanishDouble(raw: String?): Double? {
    val text = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val normalized = if (',' in text) text.replace(".", "").replace(',', '.') else text
    return normalized.toDoubleOrNull()
}
