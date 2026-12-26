package com.fuelcompare.data.remote

import com.fuelcompare.data.model.FuelType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** FC-007: parseo y emparejamiento de la búsqueda online del IDAE, sin red. */
class IdaeParsingTest {

    private val sampleForm = """
        <html><head>
        <meta name="_token" content="token-123">
        </head><body>
        <select class="form-control" name="marca" id="marca">
            <option value=''>* Cualquiera</option>
            <option value="36" >Peugeot</option>
            <option value="12" >Citroën</option>
            <option value="8" >BMW</option>
            <option value="31" >Mercedes-Benz</option>
        </select>
        </body></html>
    """.trimIndent()

    private val sampleModels = """[{"id":1540,"ds":"208"},{"id":24726,"ds":"Nuevo 208"},{"id":3118,"ds":"108"}]"""

    private val sampleListado = """
        {"draw":1,"recordsTotal":24111,"recordsFiltered":2,"data":[
          ["Peugeot 208 5P Active BlueHDi 100 S&S 5vel MAN","<img src=\"x\">","4.2","5.1","111.0","133.0",438082],
          ["Peugeot 208 5P Active Eléctrico 136","<img src=\"x\">","","","","",464513]
        ],"cabeceras":null}
    """.trimIndent()

    private val sampleDetail = """
        {"titulo":"Peugeot 208 208 5P Active BlueHDi 100 S&amp;S 5vel MAN",
         "cuerpo":"<input type='hidden' id='detalles_id' value='438082'><table><tr><td>Motorización</td><td>Gasóleo</td></tr><tr><td>Consumo medio mixto según ciclo WLTP</td><td>4,65 litros/100 kms</td></tr></table>"}
    """.trimIndent()

    private val sampleElectricDetail = """
        {"titulo":"Peugeot Nuevo 208 5P Active Eléctrico 136",
         "cuerpo":"<table><tr><td>Motorización</td><td>Eléctricos puros</td></tr><tr><td>Consumo eléctrico</td><td>17,60 kWh/100km</td></tr></table>"}
    """.trimIndent()

    @Test
    fun `extrae token csrf y marcas del formulario del IDAE`() {
        assertEquals("token-123", IdaeParsing.parseToken(sampleForm))
        val brands = IdaeParsing.parseBrands(sampleForm)
        assertEquals(4, brands.size)
        assertEquals(IdaeBrand("36", "Peugeot"), brands.first())
        assertTrue(brands.any { it.id == "12" && it.name == "Citroën" })
    }

    @Test
    fun `empareja marca y modelo aunque haya palabras extra o alias`() {
        val brands = IdaeParsing.parseBrands(sampleForm)
        assertEquals("36", IdaeParsing.matchBrand(referenceTokens("Peugeot 208"), brands)?.id)
        assertEquals("31", IdaeParsing.matchBrand(referenceTokens("mercedes c220"), brands)?.id)
        assertEquals("12", IdaeParsing.matchBrand(referenceTokens("citroen c elysee"), brands)?.id)

        val models = IdaeParsing.parseModels(sampleModels)
        val remainder = IdaeParsing.removeTokensOnce(referenceTokens("peugeot 208"), listOf("peugeot"))
        val matched = IdaeParsing.matchModels(remainder, models)
        assertEquals("208", matched.first().name)
        assertTrue(matched.none { it.name == "Nuevo 208" })

        val nuevo = IdaeParsing.matchModels(listOf("nuevo", "208"), models)
        assertEquals("Nuevo 208", nuevo.first().name)

        assertEquals(listOf("active"), IdaeParsing.removeTokensOnce(listOf("208", "active"), listOf("208")))
    }

    @Test
    fun `parsea filas del listado WLTP con consumo minimo y maximo`() {
        val rows = IdaeParsing.parseListRows(sampleListado)
        assertEquals(2, rows.size)
        assertEquals("438082", rows[0].id)
        assertEquals(4.2, rows[0].minConsumption!!, 0.0001)
        assertEquals(5.1, rows[0].maxConsumption!!, 0.0001)
        assertNull(rows[1].minConsumption)
        assertNull(rows[1].maxConsumption)
    }

    @Test
    fun `parsea detalle con motorizacion y consumo medio`() {
        val detail = IdaeParsing.parseDetail(sampleDetail)!!
        assertEquals(FuelType.DIESEL_A, detail.fuelType)
        assertEquals(4.65, detail.averageConsumption!!, 0.0001)
        assertEquals(
            "Peugeot 208 5P Active BlueHDi 100 S&S 5vel MAN",
            IdaeParsing.collapseDuplicateTokens(detail.title!!)
        )
    }

    @Test
    fun `electrico conserva el consumo electrico en kwh por 100 km`() {
        val detail = IdaeParsing.parseDetail(sampleElectricDetail)!!
        assertEquals(FuelType.ELECTRIC, detail.fuelType)
        assertEquals(17.6, detail.averageConsumption!!, 0.0001)
    }

    @Test
    fun `electrico ignora un consumo que no este en kwh`() {
        val detailJson = """
            {"titulo":"Peugeot Nuevo 208 5P Active Eléctrico 136",
             "cuerpo":"<table><tr><td>Motorización</td><td>Eléctricos puros</td></tr><tr><td>Consumo eléctrico</td><td>17,60 litros/100 kms</td></tr></table>"}
        """.trimIndent()
        val detail = IdaeParsing.parseDetail(detailJson)!!
        assertEquals(FuelType.ELECTRIC, detail.fuelType)
        assertNull(detail.averageConsumption)
    }

    @Test
    fun `no electrico no toma el consumo electrico en kwh como litros`() {
        val detailJson = """
            {"titulo":"Peugeot 208 1.2 PureTech",
             "cuerpo":"<table><tr><td>Motorización</td><td>Gasolina</td></tr><tr><td>Consumo eléctrico</td><td>17,60 kWh/100km</td></tr></table>"}
        """.trimIndent()
        val detail = IdaeParsing.parseDetail(detailJson)!!
        assertEquals(FuelType.GASOLINE_95, detail.fuelType)
        assertNull(detail.averageConsumption)
    }

    @Test
    fun `mapea motorizaciones y nombres a tipos de combustible`() {
        assertEquals(FuelType.DIESEL_A, IdaeParsing.mapFuelType("Gasóleo"))
        assertEquals(FuelType.GASOLINE_95, IdaeParsing.mapFuelType("Gasolina"))
        assertEquals(FuelType.GLP, IdaeParsing.mapFuelType("Gases licuados del petróleo (GLP)"))
        assertEquals(FuelType.GNC, IdaeParsing.mapFuelType("Gas natural"))
        assertEquals(FuelType.ELECTRIC, IdaeParsing.mapFuelType("Eléctricos puros"))
        assertEquals(FuelType.DIESEL_A, IdaeParsing.mapFuelType(null, "Peugeot 208 1.5 BlueHDi"))
        assertEquals(FuelType.GASOLINE_95, IdaeParsing.mapFuelType(null, "Peugeot 208 1.2 PureTech"))
    }
}
