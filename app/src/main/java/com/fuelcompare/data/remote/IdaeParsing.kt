package com.fuelcompare.data.remote

import com.fuelcompare.data.model.FuelType
import com.google.gson.JsonParser

data class IdaeBrand(val id: String, val name: String)
data class IdaeModel(val id: String, val name: String)
data class IdaeListRow(
    val id: String,
    val label: String,
    val minConsumption: Double?,
    val maxConsumption: Double?
)
data class IdaeDetail(
    val title: String?,
    val fuelType: FuelType,
    /** FC-031: L/100 km o kWh/100 km según fuelType. */
    val averageConsumption: Double?
)

/**
 * FC-007: utilidades puras para parsear las respuestas de coches.idae.es.
 * Se separan del cliente de red para poder probarlas con JUnit sin red.
 */
object IdaeParsing {
    private val tokenMetaRegex = Regex("""<meta[^>]*name="_token"[^>]*content="([^"]+)"""")
    private val tokenInputRegex = Regex("""<input[^>]*name="_token"[^>]*value="([^"]+)"""")
    private val brandsSelectRegex = Regex("""<select[^>]*id="marca"[^>]*>(.*?)</select>""", RegexOption.DOT_MATCHES_ALL)
    private val optionRegex = Regex("""<option[^>]*value="([^"]+)"[^>]*>([^<]+)</option>""")
    private val trRegex = Regex("""<tr[^>]*>(.*?)</tr>""", RegexOption.DOT_MATCHES_ALL)
    private val cellRegex = Regex("""<t[dh][^>]*>(.*?)</t[dh]>""", RegexOption.DOT_MATCHES_ALL)
    private val tagRegex = Regex("""<[^>]+>""")
    private val numberRegex = Regex("""\d+(?:[.,]\d+)?""")

    fun parseToken(html: String): String? =
        tokenMetaRegex.find(html)?.groupValues?.getOrNull(1)
            ?: tokenInputRegex.find(html)?.groupValues?.getOrNull(1)

    fun matchBrand(queryTokens: List<String>, brands: List<IdaeBrand>): IdaeBrand? {
        val scored = mutableListOf<Pair<IdaeBrand, Int>>()
        for (brand in brands) {
            val brandTokens = referenceTokens(brand.name)
            if (brandTokens.isNotEmpty() && brandTokens.all { it in queryTokens }) {
                scored += brand to (brandTokens.size * 100 + brand.name.length)
            }
            for ((alias, target) in BRAND_ALIASES) {
                if (normalizeReferenceText(target) != normalizeReferenceText(brand.name)) continue
                val aliasTokens = referenceTokens(alias)
                if (aliasTokens.isNotEmpty() && aliasTokens.all { it in queryTokens }) {
                    scored += brand to (aliasTokens.size * 100 + alias.length)
                }
            }
        }
        return scored.maxByOrNull { it.second }?.first
    }

    fun matchModels(remainderTokens: List<String>, models: List<IdaeModel>): List<IdaeModel> {
        return models.mapNotNull { model ->
            val modelTokens = referenceTokens(model.name)
            if (modelTokens.isEmpty() || !modelTokens.all { it in remainderTokens }) return@mapNotNull null
            val exact = normalizeReferenceText(model.name) == remainderTokens.joinToString(" ")
            model to (modelTokens.size * 100 + model.name.length + if (exact) 50 else 0)
        }.sortedByDescending { it.second }
            .map { it.first }
    }

    fun removeTokensOnce(queryTokens: List<String>, tokens: List<String>): List<String> {
        val remaining = queryTokens.toMutableList()
        for (token in tokens) remaining.remove(token)
        return remaining
    }

    fun isYearToken(token: String): Boolean =
        token.length == 4 && (token.startsWith("19") || token.startsWith("20"))

    fun collapseDuplicateTokens(label: String): String {
        val words = label.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        val out = mutableListOf<String>()
        for (word in words) {
            if (out.isEmpty() || !out.last().equals(word, ignoreCase = true)) out += word
        }
        return out.joinToString(" ")
    }

    private val BRAND_ALIASES = mapOf(
        "vw" to "Volkswagen",
        "mercedes" to "Mercedes-Benz",
        "benz" to "Mercedes-Benz",
        "alfa" to "Alfa Romeo"
    )

    fun parseBrands(html: String): List<IdaeBrand> {
        val select = brandsSelectRegex.find(html)?.groupValues?.getOrNull(1) ?: return emptyList()
        return optionRegex.findAll(select).mapNotNull { match ->
            val id = match.groupValues[1].trim()
            val name = decodeHtml(match.groupValues[2]).trim()
            if (id.isBlank() || name.isBlank()) null else IdaeBrand(id, name)
        }.toList()
    }

    fun parseModels(json: String): List<IdaeModel> {
        return runCatching {
            val root = JsonParser.parseString(json)
            if (!root.isJsonArray) return emptyList()
            root.asJsonArray.mapNotNull { element ->
                val obj = element.asJsonObject
                val id = obj.get("id")?.takeIf { !it.isJsonNull }?.asString?.trim().orEmpty()
                val name = obj.get("ds")?.takeIf { !it.isJsonNull }?.asString?.let(::decodeHtml)?.trim().orEmpty()
                if (id.isBlank() || name.isBlank()) null else IdaeModel(id, name)
            }
        }.getOrDefault(emptyList())
    }

    fun parseListRows(json: String): List<IdaeListRow> {
        return runCatching {
            val root = JsonParser.parseString(json).asJsonObject
            val data = root.getAsJsonArray("data") ?: return emptyList()
            data.mapNotNull { rowElement ->
                val row = runCatching { rowElement.asJsonArray }.getOrNull() ?: return@mapNotNull null
                if (row.size() < 7) return@mapNotNull null
                val label = row[0]?.takeIf { !it.isJsonNull }?.asString?.let(::decodeHtml)?.trim().orEmpty()
                val id = row[6]?.takeIf { !it.isJsonNull }?.asString?.trim().orEmpty()
                if (label.isBlank() || id.isBlank()) return@mapNotNull null
                IdaeListRow(
                    id = id,
                    label = label,
                    minConsumption = parseDecimalCell(row[2]?.takeIf { !it.isJsonNull }?.asString),
                    maxConsumption = parseDecimalCell(row[3]?.takeIf { !it.isJsonNull }?.asString)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun parseDetail(json: String): IdaeDetail? {
        return runCatching {
            val root = JsonParser.parseString(json).asJsonObject
            val title = root.get("titulo")?.takeIf { !it.isJsonNull }?.asString
                ?.let(::decodeHtml)?.trim()?.takeIf { it.isNotBlank() }
            val body = root.get("cuerpo")?.takeIf { !it.isJsonNull }?.asString.orEmpty()
            val fields = mutableMapOf<String, String>()
            trRegex.findAll(body).forEach { tr ->
                val cells = cellRegex.findAll(tr.groupValues[1]).map { cell ->
                    decodeHtml(tagRegex.replace(cell.groupValues[1], " "))
                        .replace(Regex("\\s+"), " ")
                        .trim()
                }.toList()
                if (cells.size >= 2 && cells[0].isNotBlank()) {
                    fields[cells[0]] = cells[1]
                }
            }
            val traction = fields.entries.firstOrNull { it.key.startsWith("Motorización") }?.value
            val fuelType = mapFuelType(traction, title)
            val consumptionText = if (fuelType == FuelType.ELECTRIC) {
                fields.entries.firstOrNull { it.key.startsWith("Consumo eléctrico") }?.value
            } else {
                fields.entries.firstOrNull { it.key.startsWith("Consumo medio mixto") }?.value
            }
            if (traction == null && title == null) return null
            IdaeDetail(
                title = title,
                fuelType = fuelType,
                averageConsumption = parseConsumption(consumptionText, fuelType)
            )
        }.getOrNull()
    }

    fun mapFuelType(traction: String?, name: String? = null): FuelType {
        val raw = normalizeReferenceText(traction.orEmpty())
        if (raw.isNotBlank()) {
            return when {
                "electric" in raw -> FuelType.ELECTRIC
                "gasoleo" in raw || "diesel" in raw || "gas oil" in raw -> FuelType.DIESEL_A
                "glp" in raw || "gases licuados" in raw -> FuelType.GLP
                "gas natural" in raw || "gnc" in raw -> FuelType.GNC
                "hidrogeno" in raw || "hydrogen" in raw -> FuelType.HYDROGEN
                "gasolina" in raw -> FuelType.GASOLINE_95
                else -> FuelType.OTHER
            }
        }
        return inferFuelFromName(name.orEmpty())
    }

    fun inferFuelFromName(name: String): FuelType {
        val normalized = normalizeReferenceText(name)
        val tokens = normalized.split(' ').filter { it.isNotBlank() }
        return when {
            "electric" in normalized || tokens.any { it == "e" || it.startsWith("e") && it.drop(1).all(Char::isDigit) } ->
                FuelType.ELECTRIC
            tokens.any { it in setOf("glp", "lpg") } -> FuelType.GLP
            "gnc" in tokens || "gas natural" in normalized -> FuelType.GNC
            tokens.any { it in setOf("hdi", "tdi", "dci", "crdi", "cdi", "bluehdi", "ecoblue", "multijet", "jtdm", "diesel") } ->
                FuelType.DIESEL_A
            tokens.any { it in setOf("tsi", "tfsi", "puretech", "vti", "ecoboost", "tce", "gdi", "hybrid", "hibrido") } ->
                FuelType.GASOLINE_95
            else -> FuelType.GASOLINE_95
        }
    }

    private fun parseConsumption(raw: String?, fuelType: FuelType): Double? {
        if (raw.isNullOrBlank()) return null
        // FC-031: el consumo eléctrico solo se acepta en kWh/100 km; no se
        // mezcla con L/100 km. El resto acepta litros/100 km (formato IDAE).
        if (fuelType == FuelType.ELECTRIC && "kwh" !in normalizeReferenceText(raw)) return null
        val match = numberRegex.find(raw)?.value ?: return null
        return parseSpanishDouble(match)?.takeIf { it > 0.0 }
    }

    private fun parseDecimalCell(raw: String?): Double? {
        val text = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return parseSpanishDouble(text)?.takeIf { it > 0.0 }
    }

    private fun decodeHtml(text: String): String =
        text.replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#039;", "'")
            .replace("&apos;", "'")
            .replace("&nbsp;", " ")
}
