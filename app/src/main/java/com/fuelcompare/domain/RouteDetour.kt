package com.fuelcompare.domain

/**
 * FC-011: cálculo del desvío real por carretera para repostar en una estación
 * situada en el corredor de una ruta.
 */
object RouteDetour {

    /**
     * Distancia adicional (metros) de la ruta que pasa por la estación frente a
     * la ruta base. Como la ruta con waypoint sale y vuelve a enlazar con el
     * trayecto, incluye el desvío de ida y vuelta.
     */
    fun extraDistanceMeters(baseDistanceMeters: Double, viaDistanceMeters: Double): Double =
        (viaDistanceMeters - baseDistanceMeters).coerceAtLeast(0.0)

    /**
     * Coste en euros de recorrer la distancia extra: km extra × coste/km de la
     * opción de combustible (que ya incluye precio efectivo y consumo).
     */
    fun costEuros(extraDistanceMeters: Double, costPerKm: Double): Double {
        if (extraDistanceMeters <= 0.0 || costPerKm <= 0.0) return 0.0
        return extraDistanceMeters / 1000.0 * costPerKm
    }

    /**
     * Índice en la lista base de localizaciones de Valhalla donde insertar la
     * estación como waypoint:
     * - ruta directa [origen, destino]: índice 1.
     * - ruta con parada [origen, parada, destino]: índice 1 si la estación está
     *   en el primer tramo y 2 si está en el segundo.
     */
    fun insertionIndex(
        baseLocationCount: Int,
        firstLegDistanceMeters: Double?,
        alongRouteMeters: Double?
    ): Int {
        val maxIndex = (baseLocationCount - 1).coerceAtLeast(1)
        if (baseLocationCount <= 2) return 1.coerceAtMost(maxIndex)
        val inFirstLeg = firstLegDistanceMeters != null &&
            alongRouteMeters != null &&
            alongRouteMeters <= firstLegDistanceMeters
        return (if (inFirstLeg) 1 else 2).coerceAtMost(maxIndex)
    }
}
