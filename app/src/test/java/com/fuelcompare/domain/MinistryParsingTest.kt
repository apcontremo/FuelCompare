package com.fuelcompare.data.remote

import com.fuelcompare.data.model.FuelType
import java.io.ByteArrayInputStream
import java.nio.charset.Charset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MinistryParsingTest {

    @Test
    fun `parser de lineas respeta comillas y separadores`() {
        val line = "1|ESTACION \"LA | ISLA\"|C/ MAYOR, 2|40,1|-3,7"
        val fields = parsePipeLine(line)
        assertEquals(listOf("1", "ESTACION LA | ISLA", "C/ MAYOR, 2", "40,1", "-3,7"), fields)
    }

    @Test
    fun `parser de lineas soporta comillas escapadas`() {
        assertEquals(listOf("A", "B\"C", "D"), parsePipeLine("A|\"B\"\"C\"|D"))
    }

    @Test
    fun `csv del geoportal se convierte en estaciones`() {
        val csv = """
            Id|Rotulo|Operador|Direccion|Margen|CodPostal|CCAA|Provincia|Municipio|Localidad|CoordenadaX|CoordenadaXDec|CoordenadaY|CoordenadaYDec|FechaPvp|HoraPvp|TipoVenta|Remision|Horario|TipoServicio|PorcentajeBioetanol|PorcentajeBioalcohol
            10422|BS ENERGY|TITULAR|CARRETERA BENAMAUREL KM. S/N|N|18800|Andalucia|GRANADA|Baza|BAZA|02W4609 1|-2.769194|37N3017 6|37.504889|03/12/2026|10:30|P|dm|L-V: 06:00-00:00|L-V: 06:00-23:59 (P)|0.0|0.0
            3118|REPSOL|EMPRESAS|CALLE MAYOR|D|28864|Madrid|MADRID|Ajalvir|AJALVIR|03W2853 6|-3.481556|40N3136 2|40.526722|06/12/2026|00:00|P|OM|L-D: 24H|L-D: 24H (A)|0.0|0.0
            10451|"BP"BEGUR|BP OIL ESPAÑA S.A.U.|CARRER DE LA CREU 30|N|17255|Cataluña|GIRONA|Begur|BEGUR|03E1221 7|3.206028|41N5704 3|41.951194|01/12/2026|00:00|P|dm|L-D: 08:00-14:00 y 17:00-20:00|L-D: 08:00-20:00 (P)|0.0|0.0
        """.trimIndent()
        val bytes = csv.toByteArray(Charset.forName("windows-1252"))

        val stations = parseMetadataCsv(ByteArrayInputStream(bytes))

        assertEquals(3, stations.size)
        assertEquals("10422", stations[0].id)
        assertEquals("BS ENERGY", stations[0].brand)
        assertEquals("GRANADA", stations[0].province)
        assertEquals(-2.769194, stations[0].longitude, 1e-9)
        assertEquals(37.504889, stations[0].latitude, 1e-9)
        assertTrue(stations[0].searchText.contains("granada"))
        assertEquals("BPBEGUR", stations[2].brand)
        assertEquals("BEGUR", stations[2].town)
        assertEquals("GIRONA", stations[2].province)
    }

    @Test
    fun `cabecera desconocida devuelve lista vacia`() {
        val csv = "Foo|Bar\n1|2\n"
        val stations = parseMetadataCsv(ByteArrayInputStream(csv.toByteArray()))
        assertTrue(stations.isEmpty())
    }

    @Test
    fun `busqueda normaliza tildes y mayusculas`() {
        assertEquals("alava", normalizeForSearch("  ÁLAVA  "))
    }

    @Test
    fun `respuesta de precios se mapea a tipos de combustible`() {
        val dto = StationPriceResponse(
            gasoline95 = 1.409,
            gasoline98 = 1.589,
            dieselA = 1.499,
            dieselPremium = 1.599,
            glp = 0.899,
            gnc = 1.199
        )
        val prices = dto.toFuelPrices()
        assertEquals(1.409, prices[FuelType.GASOLINE_95]!!, 1e-9)
        assertEquals(1.589, prices[FuelType.GASOLINE_98]!!, 1e-9)
        assertEquals(1.499, prices[FuelType.DIESEL_A]!!, 1e-9)
        assertEquals(1.599, prices[FuelType.DIESEL_B]!!, 1e-9)
        assertEquals(0.899, prices[FuelType.GLP]!!, 1e-9)
        assertEquals(1.199, prices[FuelType.GNC]!!, 1e-9)
    }
}
