package com.fuelcompare.domain

import com.fuelcompare.data.model.Refuel

/**
 * Cálculo de consumos reales a partir de repostajes.
 *
 * El consumo de un repostaje es litros / km * 100. El consumo agregado se obtiene
 * sumando litros y kilómetros (media ponderada), nunca promediando porcentajes.
 */
object ConsumptionCalculator {

    fun fromRefuel(liters: Double, kilometers: Double): Double? =
        if (kilometers > 0.0 && liters > 0.0) liters / kilometers * 100.0 else null

    fun historical(refuels: List<Refuel>): Double? = aggregate(refuels)

    fun lastN(refuels: List<Refuel>, n: Int): Double? {
        if (n <= 0) return null
        return aggregate(refuels.sortedByDescending { it.date }.take(n))
    }

    fun lastYear(refuels: List<Refuel>, nowMillis: Long = System.currentTimeMillis()): Double? {
        val yearAgo = nowMillis - 365L * 24 * 60 * 60 * 1000
        return aggregate(refuels.filter { it.date >= yearAgo })
    }

    private fun aggregate(refuels: List<Refuel>): Double? {
        val valid = refuels.filter { it.kilometers > 0.0 && it.liters > 0.0 }
        if (valid.isEmpty()) return null
        val totalLiters = valid.sumOf { it.liters }
        val totalKm = valid.sumOf { it.kilometers }
        return if (totalKm > 0.0) totalLiters / totalKm * 100.0 else null
    }
}
