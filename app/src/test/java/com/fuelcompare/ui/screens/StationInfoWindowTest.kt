package com.fuelcompare.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test

class StationInfoWindowTest {

    // FC-042: el botón de navegar del globo usa el mismo intent geo que las tarjetas.
    @Test
    fun `construye la uri geo de la estacion con sus coordenadas y nombre`() {
        val uri = stationNavigationUri(40.4168, -3.7038, "Estación Sol")

        assertEquals("geo:40.4168,-3.7038?q=40.4168,-3.7038(Estación Sol)", uri)
    }
}
