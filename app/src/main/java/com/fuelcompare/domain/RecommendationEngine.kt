package com.fuelcompare.domain

import com.fuelcompare.data.model.Discount
import com.fuelcompare.data.model.Fuel
import com.fuelcompare.data.model.Station
import com.fuelcompare.data.model.StationPrice
import com.fuelcompare.data.model.Vehicle

data class Recommendation(
    val best: CostOption? = null,
    val next: CostOption? = null,
    val savingsPercent: Double = 0.0,
    val options: List<CostOption> = emptyList()
)

/**
 * Cruza vehículos + combustibles + estaciones + precios + descuentos y devuelve
 * la mejor opción ordenada por coste por km. Es el corazón de la pantalla principal.
 */
object RecommendationEngine {

    fun recommend(
        vehicles: List<Vehicle>,
        fuels: List<Fuel>,
        stations: List<Station>,
        prices: List<StationPrice>,
        discounts: List<Discount>,
        monthlyKm: Double = 1000.0,
        maxDistanceKm: Double? = null,
        distancesKm: Map<Long, Double> = emptyMap()
    ): Recommendation {
        val pricesByStationAndType = prices
            .groupBy { it.stationId }
            .mapValues { (_, list) -> list.associateBy { it.fuelType } }

        val options = mutableListOf<CostOption>()

        for (vehicle in vehicles) {
            val vehicleFuels = fuels.filter { it.vehicleId == vehicle.id }
            for (fuel in vehicleFuels) {
                val consumption = fuel.effectiveConsumption
                    ?: fuel.manualConsumption
                    ?: fuel.referenceConsumption
                    ?: fuel.calculatedConsumption
                    ?: continue
                if (consumption <= 0.0) continue

                for (station in stations) {
                    val distance = distancesKm[station.id]
                    if (maxDistanceKm != null && distance != null && distance > maxDistanceKm) continue

                    val price = pricesByStationAndType[station.id]?.get(fuel.type)?.pricePerLiter
                        ?: continue
                    val applicable = PricingEngine.applicableDiscounts(station, discounts)
                    options += CostEngine.compute(
                        CostInput(
                            vehicleId = vehicle.id,
                            vehicleName = vehicle.name,
                            fuelId = fuel.id,
                            fuelName = fuel.name,
                            fuelType = fuel.type,
                            stationId = station.id,
                            stationName = station.name,
                            brand = station.brand,
                            pricePerLiter = price,
                            consumptionL100 = consumption,
                            tankCapacityLiters = fuel.tankCapacityLiters,
                            distanceKm = distance,
                            discountLinear = applicable.sumOf { it.linearPerLiter },
                            discountPercent = applicable.sumOf { it.percent },
                            monthlyKm = monthlyKm
                        )
                    )
                }
            }
        }

        val ranked = CostEngine.rank(options)
        val best = ranked.firstOrNull()
        val next = ranked.getOrNull(1)
        return Recommendation(
            best = best,
            next = next,
            savingsPercent = if (best != null && next != null) CostEngine.savingsPercent(best, next) else 0.0,
            options = ranked
        )
    }
}
