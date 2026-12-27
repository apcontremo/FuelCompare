package com.fuelcompare.domain

import com.fuelcompare.data.model.Discount
import com.fuelcompare.data.model.DiscountScope
import com.fuelcompare.data.model.Station

/** Precio efectivo tras aplicar descuentos de marca y de estación. */
object PricingEngine {

    /**
     * precio_efectivo = (precio * (1 - porcentaje)) - descuento_lineal
     *
     * Si hay varios descuentos compatibles se acumulan: los porcentajes se suman
     * y los lineales se suman. El resultado nunca es negativo.
     */
    fun effectivePrice(
        pricePerLiter: Double,
        linearPerLiter: Double = 0.0,
        percent: Double = 0.0,
        errorMessage: String = "El precio no puede ser negativo"
    ): Double {
        // FC-033: el ViewModel puede pasar el mensaje ya localizado.
        require(pricePerLiter >= 0.0) { errorMessage }
        val safePercent = percent.coerceIn(0.0, 1.0)
        val safeLinear = linearPerLiter.coerceAtLeast(0.0)
        return (pricePerLiter * (1.0 - safePercent) - safeLinear).coerceAtLeast(0.0)
    }

    /** Descuentos aplicables a una estación: los de su marca + los de la propia estación. */
    fun applicableDiscounts(station: Station, all: List<Discount>): List<Discount> {
        val brand = station.brand?.trim()?.lowercase()
        return all.filter { discount ->
            discount.active && when (discount.scope) {
                DiscountScope.BRAND ->
                    brand != null && discount.brand?.trim()?.lowercase() == brand
                DiscountScope.STATION -> discount.stationId == station.id
            }
        }
    }

    fun effectivePriceFor(station: Station, pricePerLiter: Double, all: List<Discount>): Double {
        val discounts = applicableDiscounts(station, all)
        return effectivePrice(
            pricePerLiter = pricePerLiter,
            linearPerLiter = discounts.sumOf { it.linearPerLiter },
            percent = discounts.sumOf { it.percent }
        )
    }
}
