package com.fuelcompare.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaceMappingTest {

    @Test
    fun `cartociudad candidates se convierten en sugerencias`() {
        val candidates = listOf(
            CartoCiudadCandidate(address = "Pontecesures, Pontevedra"),
            CartoCiudadCandidate(address = " "),
            CartoCiudadCandidate(address = null)
        )

        val results = candidates.toPlaceResults()

        assertEquals(1, results.size)
        assertEquals("Pontecesures, Pontevedra", results.first().displayName)
    }

    @Test
    fun `cartociudad prioriza los municipios que empiezan por la consulta`() {
        val candidates = listOf(
            CartoCiudadCandidate(address = "RUA PONTE (DA), Pontevedra", type = "callejero"),
            CartoCiudadCandidate(address = "Pontevedra", type = "Municipio"),
            CartoCiudadCandidate(address = "A Ponte, A Ponte (Pontedeva)", type = "poblacion")
        )

        val sorted = candidates.sortedForSuggestions("ponte")

        assertEquals("Pontevedra", sorted.first().address)
    }

    @Test
    fun `cartociudad find descarta coordenadas vacias`() {
        assertNull(CartoCiudadPlace(address = "Pontecesures", lat = 0.0, lng = 0.0).toPlaceResult())
        assertNull(CartoCiudadPlace(address = "Pontecesures", lat = null, lng = null).toPlaceResult())
    }

    @Test
    fun `cartociudad find devuelve el punto con coordenadas`() {
        val result = CartoCiudadPlace(
            address = "Pontecesures, Pontevedra",
            lat = 42.714,
            lng = -8.636
        ).toPlaceResult()

        assertEquals(42.714, result?.latitude ?: 0.0, 0.0001)
        assertEquals(-8.636, result?.longitude ?: 0.0, 0.0001)
    }

    @Test
    fun `nominatim convierte latitud y longitud de texto`() {
        val places = listOf(
            NominatimPlace(lat = "42.714", lon = "-8.636", displayName = "Pontecesures, España"),
            NominatimPlace(lat = "no", lon = "-8.636", displayName = "Inválido"),
            NominatimPlace(lat = "42.714", lon = "-8.636", displayName = null)
        )

        val results = places.toPlaceResults()

        assertEquals(1, results.size)
        assertEquals("Pontecesures, España", results.first().displayName)
        assertEquals(42.714, results.first().latitude, 0.0001)
        assertEquals(-8.636, results.first().longitude, 0.0001)
    }
}
