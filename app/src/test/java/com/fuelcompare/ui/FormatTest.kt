package com.fuelcompare.ui

import com.fuelcompare.data.model.FuelType
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class FormatTest {

    private fun withEsLocale(action: () -> Unit) {
        val previous = Locale.getDefault()
        Locale.setDefault(Locale.forLanguageTag("es-ES"))
        try {
            action()
        } finally {
            Locale.setDefault(previous)
        }
    }

    // FC-025: los precios por litro conservan 3 decimales (1.299 no es 1.30).
    @Test
    fun `precio por litro usa siempre tres decimales`() {
        withEsLocale {
            assertEquals("1,299 €/L", pricePerLiter(1.299))
            assertEquals("1,300 €/L", pricePerLiter(1.3))
            assertEquals("1,419 €/L", pricePerLiter(1.419))
            assertEquals("0,000 €/L", pricePerLiter(0.0))
        }
    }

    @Test
    fun `precio por litro usa coma decimal en espanol`() {
        withEsLocale {
            assertEquals("1,299 €/L", pricePerLiter(1.299))
        }
    }

    // FC-031: el eléctrico usa kWh como unidad de consumo, energía y precio.
    @Test
    fun `electrico usa kwh en consumo energia y precio`() {
        withEsLocale {
            assertEquals("kWh", FuelType.ELECTRIC.energyUnit())
            assertEquals("kWh/100 km", FuelType.ELECTRIC.consumptionUnit())
            assertEquals("€/kWh", FuelType.ELECTRIC.priceUnit())
            assertEquals("L", FuelType.GASOLINE_95.energyUnit())
            assertEquals("L/100 km", FuelType.GASOLINE_95.consumptionUnit())
            assertEquals("€/L", FuelType.GASOLINE_95.priceUnit())
        }
    }

    @Test
    fun `formatea consumo energia y precio en la unidad del combustible`() {
        withEsLocale {
            assertEquals("17,6 kWh/100 km", consumption(17.6, FuelType.ELECTRIC))
            assertEquals("0,250 €/kWh", pricePerUnit(0.25, FuelType.ELECTRIC))
            assertEquals("42,00 kWh", energy(42.0, FuelType.ELECTRIC))
            assertEquals("6,5 L/100 km", consumption(6.5, FuelType.GASOLINE_95))
            assertEquals("1,299 €/L", pricePerUnit(1.299, FuelType.GASOLINE_95))
            assertEquals("40,00 L", energy(40.0, FuelType.GASOLINE_95))
        }
    }
}
