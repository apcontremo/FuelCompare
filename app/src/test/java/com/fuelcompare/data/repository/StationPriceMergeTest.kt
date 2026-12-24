package com.fuelcompare.data.repository

import com.fuelcompare.data.model.FuelType
import com.fuelcompare.data.remote.OfficialStation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StationPriceMergeTest {

    private fun station(
        id: String,
        prices: Map<FuelType, Double>
    ) = OfficialStation(
        id = id,
        brand = "Marca $id",
        address = "Calle $id",
        town = "Pueblo",
        province = "Provincia",
        latitude = 42.4,
        longitude = -8.6,
        prices = prices
    )

    @Test
    fun `completa los combustibles que faltan con la cache anterior`() {
        val live = listOf(
            station(
                "1",
                mapOf(
                    FuelType.GLP to 1.19,
                    FuelType.DIESEL_A to 1.65
                )
            )
        )
        val cached = listOf(
            station(
                "1",
                mapOf(
                    FuelType.GASOLINE_95 to 1.45,
                    FuelType.GLP to 1.20,
                    FuelType.DIESEL_A to 1.60
                )
            )
        )

        val merged = mergeOfficialStationsWithCache(live, cached).single()

        assertEquals(
            mapOf(
                FuelType.GLP to 1.19,
                FuelType.DIESEL_A to 1.65,
                FuelType.GASOLINE_95 to 1.45
            ),
            merged.prices
        )
    }

    @Test
    fun `incluye estaciones cacheadas que la respuesta parcial no trae`() {
        val live = listOf(station("1", mapOf(FuelType.GLP to 1.19)))
        val cached = listOf(
            station("2", mapOf(FuelType.GASOLINE_95 to 1.45)),
            station("3", emptyMap())
        )

        val merged = mergeOfficialStationsWithCache(live, cached)

        assertEquals(setOf("1", "2"), merged.map { it.id }.toSet())
    }

    @Test
    fun `sin cache devuelve la respuesta en vivo tal cual`() {
        val live = listOf(station("1", mapOf(FuelType.GLP to 1.19)))

        val merged = mergeOfficialStationsWithCache(live, emptyList())

        assertEquals(live, merged)
        assertTrue(merged.single().prices.containsKey(FuelType.GLP))
    }
}
