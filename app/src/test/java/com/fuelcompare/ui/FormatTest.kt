package com.fuelcompare.ui

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class FormatTest {

    // FC-025: los precios por litro conservan 3 decimales (1.299 no es 1.30).
    @Test
    fun `precio por litro usa siempre tres decimales`() {
        assertEquals("1.299 €/L", pricePerLiter(1.299))
        assertEquals("1.300 €/L", pricePerLiter(1.3))
        assertEquals("1.419 €/L", pricePerLiter(1.419))
        assertEquals("0.000 €/L", pricePerLiter(0.0))
    }

    @Test
    fun `precio por litro usa punto decimal aunque el locale sea espanol`() {
        val previous = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("es-ES"))
            assertEquals("1.299 €/L", pricePerLiter(1.299))
        } finally {
            Locale.setDefault(previous)
        }
    }
}
