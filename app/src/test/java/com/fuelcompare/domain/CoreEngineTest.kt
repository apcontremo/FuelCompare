package com.fuelcompare.domain

import com.fuelcompare.data.model.FuelType
import com.fuelcompare.data.model.Refuel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CoreEngineTest {

    @Test
    fun `descuento lineal y porcentual se combinan`() {
        // 1.50 * 0.90 - 0.10 = 1.25
        assertEquals(1.25, PricingEngine.effectivePrice(1.50, 0.10, 0.10), 1e-9)
    }

    @Test
    fun `precio efectivo nunca es negativo`() {
        assertEquals(0.0, PricingEngine.effectivePrice(0.05, 0.10, 0.0), 1e-9)
    }

    @Test
    fun `coste por km usa precio efectivo y consumo`() {
        // GLP 0.80 €/L, 8.0 L/100 -> 0.064 €/km
        assertEquals(0.064, CostEngine.costPerKm(0.80, 8.0), 1e-9)
    }

    @Test
    fun `ranking ordena por coste por km`() {
        fun input(name: String, price: Double, consumption: Double) = CostInput(
            vehicleId = 1, vehicleName = "Coche", fuelId = 1, fuelName = name,
            fuelType = FuelType.GASOLINE_95, stationId = 1, stationName = "E",
            brand = null, pricePerLiter = price, consumptionL100 = consumption
        )
        val gas = CostEngine.compute(input("Gasolina", 1.40, 6.5))
        val glp = CostEngine.compute(input("GLP", 0.85, 8.0))
        val ranked = CostEngine.rank(listOf(gas, glp))
        assertEquals("GLP", ranked.first().fuelName)
    }

    @Test
    fun `consumo historico es media ponderada`() {
        val refuels = listOf(
            Refuel(fuelId = 1, date = 1_000, liters = 40.0, kilometers = 500.0),
            Refuel(fuelId = 1, date = 2_000, liters = 35.0, kilometers = 500.0)
        )
        // 75 L / 1000 km * 100 = 7.5
        assertEquals(7.5, ConsumptionCalculator.historical(refuels)!!, 1e-9)
    }

    @Test
    fun `ultimos N repostajes`() {
        val refuels = listOf(
            Refuel(fuelId = 1, date = 3_000, liters = 30.0, kilometers = 500.0),
            Refuel(fuelId = 1, date = 2_000, liters = 40.0, kilometers = 500.0),
            Refuel(fuelId = 1, date = 1_000, liters = 50.0, kilometers = 500.0)
        )
        // Solo los dos más recientes: 70 / 1000 * 100 = 7.0
        assertEquals(7.0, ConsumptionCalculator.lastN(refuels, 2)!!, 1e-9)
    }

    @Test
    fun `sin kilometros no hay consumo`() {
        assertNull(ConsumptionCalculator.fromRefuel(30.0, 0.0))
    }

    @Test
    fun `distancia haversine Madrid-Barcelona aprox 505 km`() {
        val d = GeoUtils.distanceMeters(40.4168, -3.7038, 41.3874, 2.1686)
        assertEquals(505_000.0, d, 15_000.0)
    }

    @Test
    fun `punto sobre la ruta tiene distancia casi cero`() {
        val polyline = listOf(40.0 to -3.0, 40.0 to -3.5)
        val d = GeoUtils.distanceToPolylineMeters(40.0005, -3.25, polyline)
        assert(d < 100.0) { "distancia=$d" }
    }

    @Test
    fun `recomendacion aplica descuento de marca sin distinguir mayusculas`() {
        val vehicle = com.fuelcompare.data.model.Vehicle(id = 1, name = "Coche")
        val fuel = com.fuelcompare.data.model.Fuel(
            id = 1,
            vehicleId = 1,
            name = "GLP",
            type = FuelType.GLP,
            referenceConsumption = 8.0
        )
        val station = com.fuelcompare.data.model.Station(
            id = 1,
            name = "Repsol Centro",
            brand = "Repsol",
            latitude = 0.0,
            longitude = 0.0
        )
        val prices = listOf(
            com.fuelcompare.data.model.StationPrice(
                stationId = 1,
                fuelType = FuelType.GLP,
                pricePerLiter = 0.90
            )
        )
        val discount = com.fuelcompare.data.model.Discount(
            scope = com.fuelcompare.data.model.DiscountScope.BRAND,
            brand = "repsol",
            linearPerLiter = 0.10
        )
        val rec = RecommendationEngine.recommend(
            vehicles = listOf(vehicle),
            fuels = listOf(fuel),
            stations = listOf(station),
            prices = prices,
            discounts = listOf(discount)
        )
        // efectivo = 0.80; coste/km = 0.80 / 100 * 8 = 0.064
        assertEquals(0.064, rec.best!!.costPerKm, 1e-9)
    }
}
