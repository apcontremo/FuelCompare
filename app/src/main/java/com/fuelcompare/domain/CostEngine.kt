package com.fuelcompare.domain

import com.fuelcompare.data.model.FuelType

/** Datos de entrada para calcular el coste de una combinación vehículo + combustible + estación. */
data class CostInput(
    val vehicleId: Long,
    val vehicleName: String,
    val fuelId: Long,
    val fuelName: String,
    val fuelType: FuelType,
    val stationId: Long?,
    val stationName: String,
    val brand: String?,
    val pricePerLiter: Double,
    val consumptionL100: Double,
    val tankCapacityLiters: Double? = null,
    val distanceKm: Double? = null,
    val discountLinear: Double = 0.0,
    val discountPercent: Double = 0.0,
    /** Kilómetros mensuales estimados para el coste mensual. */
    val monthlyKm: Double = 1000.0
)

/** Resultado de coste listo para mostrar y ordenar. */
data class CostOption(
    val vehicleId: Long,
    val vehicleName: String,
    val fuelId: Long,
    val fuelName: String,
    val fuelType: FuelType,
    val stationId: Long?,
    val stationName: String,
    val brand: String?,
    val pricePerLiter: Double,
    val effectivePricePerLiter: Double,
    val consumptionL100: Double,
    val distanceKm: Double?,
    val costPerKm: Double,
    val costPer100Km: Double,
    val costPerTank: Double?,
    val monthlyCost: Double,
    /** Coste del desvío añadido (futuro). 0 si no aplica. */
    val detourCost: Double = 0.0
) {
    /** Coste total por km incluyendo el desvío. */
    val totalCostPerKm: Double get() = costPerKm + detourCost
}

/**
 * Coste del desvío: coste de los km extra necesarios para repostar en una estación.
 * Se deja preparado para incorporarlo a la recomendación final.
 */
data class Detour(
    val extraDistanceKm: Double,
    val consumptionL100: Double,
    val effectivePricePerLiter: Double
) {
    val liters: Double get() = extraDistanceKm * consumptionL100 / 100.0
    val cost: Double get() = liters * effectivePricePerLiter
}

/** Tipos de combustible compatibles: un vehículo diseñado para un grado inferior
 *  puede usar un grado superior (ej. Gasolina 95 → Gasolina 98, Diésel A → Diésel Premium). */
fun compatibleFuelTypes(fuelType: com.fuelcompare.data.model.FuelType): List<com.fuelcompare.data.model.FuelType> {
    return when (fuelType) {
        com.fuelcompare.data.model.FuelType.GASOLINE_95 -> listOf(
            com.fuelcompare.data.model.FuelType.GASOLINE_95,
            com.fuelcompare.data.model.FuelType.GASOLINE_98
        )
        com.fuelcompare.data.model.FuelType.DIESEL_A -> listOf(
            com.fuelcompare.data.model.FuelType.DIESEL_A,
            com.fuelcompare.data.model.FuelType.DIESEL_B
        )
        else -> listOf(fuelType)
    }
}

object CostEngine {

    /** coste_km = (precio_efectivo / 100) * consumo */
    fun costPerKm(effectivePricePerLiter: Double, consumptionL100: Double): Double =
        effectivePricePerLiter / 100.0 * consumptionL100

    fun compute(input: CostInput, detour: Detour? = null): CostOption {
        val effective = PricingEngine.effectivePrice(
            pricePerLiter = input.pricePerLiter,
            linearPerLiter = input.discountLinear,
            percent = input.discountPercent
        )
        val perKm = costPerKm(effective, input.consumptionL100)
        val detourCost = detour?.cost?.div(input.monthlyKm.coerceAtLeast(1.0)) ?: 0.0
        return CostOption(
            vehicleId = input.vehicleId,
            vehicleName = input.vehicleName,
            fuelId = input.fuelId,
            fuelName = input.fuelName,
            fuelType = input.fuelType,
            stationId = input.stationId,
            stationName = input.stationName,
            brand = input.brand,
            pricePerLiter = input.pricePerLiter,
            effectivePricePerLiter = effective,
            consumptionL100 = input.consumptionL100,
            distanceKm = input.distanceKm,
            costPerKm = perKm,
            costPer100Km = perKm * 100.0,
            costPerTank = input.tankCapacityLiters?.let { effective * it },
            monthlyCost = perKm * input.monthlyKm,
            detourCost = detourCost
        )
    }

    /** Ordena por coste por km (incluyendo desvío), de más barato a más caro. */
    fun rank(options: List<CostOption>, includeDetour: Boolean = true): List<CostOption> =
        options.sortedBy { if (includeDetour) it.totalCostPerKm else it.costPerKm }

    /** Ahorro porcentual de la mejor opción respecto a la siguiente. */
    fun savingsPercent(best: CostOption, next: CostOption): Double {
        val nextCost = next.totalCostPerKm
        if (nextCost <= 0.0) return 0.0
        return ((nextCost - best.totalCostPerKm) / nextCost * 100.0).coerceAtLeast(0.0)
    }
}
