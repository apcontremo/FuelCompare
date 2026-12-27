package com.fuelcompare.ui.screens

import com.fuelcompare.data.model.Discount
import com.fuelcompare.data.model.DiscountScope
import com.fuelcompare.data.model.Station
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import java.util.Locale
import org.junit.Test

// FC-036: buscador de estaciones para descuentos de ámbito STATION.
// FC-037: edición de descuentos y formato de sus valores.
class DiscountsViewModelTest {

    private fun station(
        id: Long,
        name: String,
        brand: String? = null,
        town: String? = null,
        address: String? = null
    ) = Station(
        id = id,
        name = name,
        brand = brand,
        latitude = 40.0,
        longitude = -3.0,
        town = town,
        address = address
    )

    @Test
    fun `filterStationsByName devuelve las estaciones que coinciden por nombre sin distinguir mayúsculas`() {
        val stations = listOf(
            station(1, "Repsol Atocha", town = "Madrid"),
            station(2, "Cepsa Delicias", town = "Madrid"),
            station(3, "Petroprix Vallecas", town = "Madrid")
        )

        val result = filterStationsByName(stations, "repsol")

        assertEquals(listOf(1L), result.map { it.id })
    }

    @Test
    fun `filterStationsByName también busca por marca, población y dirección`() {
        val stations = listOf(
            station(1, "Estación A", brand = "Repsol", town = "Getafe"),
            station(2, "Estación B", brand = "Cepsa", town = "Leganés", address = "Calle Mayor 1")
        )

        assertEquals(listOf(1L), filterStationsByName(stations, "getafe").map { it.id })
        assertEquals(listOf(2L), filterStationsByName(stations, "calle mayor").map { it.id })
        assertEquals(listOf(1L), filterStationsByName(stations, "REPSOL").map { it.id })
    }

    @Test
    fun `filterStationsByName devuelve vacío si la consulta está en blanco`() {
        val stations = listOf(station(1, "Repsol Atocha"))

        assertTrue(filterStationsByName(stations, "   ").isEmpty())
        assertTrue(filterStationsByName(stations, "").isEmpty())
    }

    @Test
    fun `buildDiscount rellena stationId con la estación seleccionada en ámbito STATION`() {
        val discount = buildDiscount(
            scope = DiscountScope.STATION,
            brand = null,
            stationId = 42L,
            label = "  Descuento Atocha  ",
            linearPerLiter = 0.05,
            percent = 0.0
        )

        assertEquals(DiscountScope.STATION, discount?.scope)
        assertEquals(42L, discount?.stationId)
        assertNull(discount?.brand)
        assertEquals("Descuento Atocha", discount?.label)
        assertEquals(0.05, discount?.linearPerLiter ?: 0.0, 0.0)
        assertTrue(discount?.active == true)
    }

    @Test
    fun `buildDiscount rechaza un descuento STATION sin estación seleccionada`() {
        val discount = buildDiscount(
            scope = DiscountScope.STATION,
            brand = null,
            stationId = null,
            label = null,
            linearPerLiter = 0.05,
            percent = 0.0
        )

        assertNull(discount)
    }

    @Test
    fun `buildDiscount mantiene el ámbito BRAND sin stationId`() {
        val discount = buildDiscount(
            scope = DiscountScope.BRAND,
            brand = "  Repsol  ",
            stationId = 42L,
            label = null,
            linearPerLiter = 0.0,
            percent = 0.10
        )

        assertEquals(DiscountScope.BRAND, discount?.scope)
        assertEquals("Repsol", discount?.brand)
        assertNull(discount?.stationId)
    }

    @Test
    fun `canSaveDiscount exige estación en STATION y algún descuento mayor que cero`() {
        assertFalse(canSaveDiscount(DiscountScope.STATION, null, 5.0, 0.0))
        assertTrue(canSaveDiscount(DiscountScope.STATION, 42L, 5.0, 0.0))
        assertFalse(canSaveDiscount(DiscountScope.STATION, 42L, 0.0, 0.0))
        assertTrue(canSaveDiscount(DiscountScope.BRAND, null, 0.0, 10.0))
    }

    @Test
    fun `discountTitle usa el nombre de la estación seguido del id si no hay etiqueta`() {
        val discount = Discount(
            scope = DiscountScope.STATION,
            stationId = 42L,
            label = null,
            linearPerLiter = 0.05
        )

        assertEquals("REPSOL #42", discountTitle(discount, "REPSOL"))
    }

    @Test
    fun `discountTitle mantiene la etiqueta si el usuario la ha puesto`() {
        val discount = Discount(
            scope = DiscountScope.STATION,
            stationId = 42L,
            label = "Descuento Atocha",
            linearPerLiter = 0.05
        )

        assertEquals("Descuento Atocha", discountTitle(discount, "REPSOL"))
    }

    @Test
    fun `discountTitle usa Estación con id si la estación aún no está cargada`() {
        val discount = Discount(
            scope = DiscountScope.STATION,
            stationId = 42L,
            label = null,
            linearPerLiter = 0.05
        )

        assertEquals("Estación #42", discountTitle(discount, null))
    }

    @Test
    fun `discountTitle mantiene la marca para descuentos BRAND sin etiqueta`() {
        val discount = Discount(
            scope = DiscountScope.BRAND,
            brand = "Repsol",
            label = null,
            percent = 0.10
        )

        assertEquals("Repsol", discountTitle(discount, null))
    }

    @Test
    fun `buildDiscount conserva id y estado activo al editar`() {
        val discount = buildDiscount(
            scope = DiscountScope.STATION,
            brand = null,
            stationId = 42L,
            label = null,
            linearPerLiter = 0.05,
            percent = 0.0,
            id = 7L,
            active = false
        )

        assertEquals(7L, discount?.id)
        assertEquals(42L, discount?.stationId)
        assertFalse(discount?.active ?: true)
    }

    @Test
    fun `formatDiscountInput formatea los valores de edición sin decimales innecesarios`() {
        val previous = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("es-ES"))
            assertEquals("10", formatDiscountInput(10.000000000000002))
            assertEquals("5,5", formatDiscountInput(5.5))
            assertEquals("", formatDiscountInput(0.0))
            assertEquals("", formatDiscountInput(null))
        } finally {
            Locale.setDefault(previous)
        }
    }
}
