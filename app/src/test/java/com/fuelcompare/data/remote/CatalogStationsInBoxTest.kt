package com.fuelcompare.data.remote

import com.fuelcompare.domain.GeoBox
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// FC-027: fallback cuando el Geoportal no responde: estaciones del
// catálogo dentro de la caja, sin precios.
class CatalogStationsInBoxTest {

    private fun meta(
        id: String,
        brand: String?,
        latitude: Double,
        longitude: Double
    ) = MetaStation(
        id = id,
        brand = brand,
        address = "Calle ${id}",
        town = "MADRID",
        province = "Madrid",
        latitude = latitude,
        longitude = longitude,
        searchText = "test"
    )

    @Test
    fun `devuelve solo las estaciones del catálogo dentro de la caja sin precios`() {
        val metadata = listOf(
            meta("1", "BP", 40.4, -3.7),
            meta("2", "CEPSA", 41.5, -0.5),
            meta("3", "GALP", 40.45, -3.72)
        )
        val box = GeoBox(40.0, 41.0, -4.0, -3.0)
        val stations = catalogStationsInBox(box, metadata)
        assertEquals(listOf("1", "3"), stations.map { it.id })
        assertEquals(0, stations.sumOf { it.prices.size })
        assertEquals("BP", stations[0].brand)
        assertEquals("Calle 1", stations[0].address)
    }

    @Test
    fun `sin catálogo devuelve lista vacía`() {
        val box = GeoBox(40.0, 41.0, -4.0, -3.0)
        assertTrue(catalogStationsInBox(box, null).isEmpty())
    }
}
