package com.fuelcompare.data.remote

import com.fuelcompare.data.model.FuelType
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * FC-007: búsqueda online de consumos de referencia en la base de datos pública
 * del IDAE (`coches.idae.es`), con datos WLTP de vehículos comercializados en
 * España. No hay catálogo local de modelos: la consulta se hace contra la web
 * cuando el usuario pulsa "Buscar referencia" y la referencia elegida se guarda
 * después en Room junto al vehículo.
 *
 * El sitio del IDAE usa formularios Laravel con token CSRF y sesión por cookie:
 * 1. GET a la página de búsqueda para token + lista de marcas.
 * 2. POST `/ajax` (`campo=modelo`) para los modelos de la marca.
 * 3. POST `/ajax` (`campo=listado`, `ciclo=wltp`) para los resultados.
 * 4. POST `/ajax` (`campo=detalle`) para la motorización de cada resultado.
 */
@Singleton
class IdaeOnlineReferenceSource @Inject constructor(
    private val client: OkHttpClient
) : ConsumptionReferenceSource {

    private data class Session(
        val token: String,
        val cookies: String,
        val brands: List<IdaeBrand>,
        val fetchedAt: Long
    )

    private data class CachedSearch(val at: Long, val results: List<ConsumptionReference>)

    @Volatile
    private var session: Session? = null
    private val sessionMutex = Mutex()
    private val modelsCache = ConcurrentHashMap<String, List<IdaeModel>>()
    private val searchCache = ConcurrentHashMap<String, CachedSearch>()

    override suspend fun search(query: String): List<ConsumptionReference> = withContext(Dispatchers.IO) {
        val normalizedQuery = normalizeReferenceText(query)
        if (normalizedQuery.isBlank()) return@withContext emptyList()

        val cached = searchCache[normalizedQuery]
        if (cached != null && System.currentTimeMillis() - cached.at < SEARCH_CACHE_TTL_MS) {
            return@withContext cached.results
        }

        val currentSession = ensureSession()
        val queryTokens = referenceTokens(query)
        val brand = IdaeParsing.matchBrand(queryTokens, currentSession.brands) ?: return@withContext emptyList()
        val remainder = IdaeParsing.removeTokensOnce(queryTokens, referenceTokens(brand.name))
        val models = modelsForBrand(currentSession, brand.id)
        val matchedModels = IdaeParsing.matchModels(remainder, models)
        if (matchedModels.isEmpty()) return@withContext emptyList()

        val primaryModel = matchedModels.first()
        val primaryModelTokens = referenceTokens(primaryModel.name)
        val versionTokens = IdaeParsing.removeTokensOnce(remainder, primaryModelTokens)
            .filterNot(IdaeParsing::isYearToken)

        // Si se busca el modelo "208" a secas, incluir también "Nuevo 208".
        val modelIds = buildList {
            add(primaryModel.id to primaryModel.name)
            if (versionTokens.isEmpty() && "nuevo" !in remainder) {
                val nuevo = models.firstOrNull {
                    referenceTokens(it.name) == listOf("nuevo") + primaryModelTokens
                }
                if (nuevo != null) add(nuevo.id to nuevo.name)
            }
        }

        val rows = coroutineScope {
            modelIds.map { (modelId, _) ->
                async { fetchListado(currentSession, brand.id, modelId) }
            }.awaitAll().flatten()
        }.filter { row ->
            versionTokens.all { token -> token in referenceTokens(row.label) }
        }.distinctBy { it.id }.take(MAX_RESULTS)

        if (rows.isEmpty()) {
            saveSearch(normalizedQuery, emptyList())
            return@withContext emptyList()
        }

        val results = coroutineScope {
            rows.map { row ->
                async {
                    val detail = fetchDetail(currentSession, row.id)
                    buildReference(row, detail, brand, primaryModel)
                }
            }.awaitAll()
        }.filter { it.averageConsumption != null || it.fuelType == FuelType.ELECTRIC }

        saveSearch(normalizedQuery, results)
        results
    }

    private fun saveSearch(key: String, results: List<ConsumptionReference>) {
        if (searchCache.size > 30) searchCache.clear()
        searchCache[key] = CachedSearch(System.currentTimeMillis(), results)
    }

    private suspend fun ensureSession(): Session {
        session?.takeIf { System.currentTimeMillis() - it.fetchedAt < SESSION_TTL_MS }?.let { return it }
        return sessionMutex.withLock {
            session?.takeIf { System.currentTimeMillis() - it.fetchedAt < SESSION_TTL_MS }
                ?: fetchSession().also { session = it }
        }
    }

    private suspend fun refreshSession(failedToken: String): Session = sessionMutex.withLock {
        val current = session
        if (current != null && current.token != failedToken) return@withLock current
        modelsCache.clear()
        fetchSession().also { session = it }
    }

    private fun fetchSession(): Session {
        val request = Request.Builder()
            .url(FORM_URL)
            .header("User-Agent", USER_AGENT)
            .header("Accept", "text/html,application/xhtml+xml")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("IDAE HTTP ${response.code}")
            val html = response.body?.string().orEmpty()
            val token = IdaeParsing.parseToken(html)
                ?: throw IOException("Token CSRF del IDAE no encontrado")
            val brands = IdaeParsing.parseBrands(html)
            if (brands.isEmpty()) throw IOException("Catálogo de marcas del IDAE no disponible")
            val cookies = response.headers("Set-Cookie")
                .map { it.substringBefore(';') }
                .filter { it.isNotBlank() }
                .joinToString("; ")
            return Session(token, cookies, brands, System.currentTimeMillis())
        }
    }

    private suspend fun modelsForBrand(currentSession: Session, brandId: String): List<IdaeModel> {
        modelsCache[brandId]?.let { return it }
        val json = ajax(
            currentSession,
            listOf("campo" to "modelo", "id" to brandId)
        )
        val models = IdaeParsing.parseModels(json)
        if (models.isNotEmpty()) modelsCache[brandId] = models
        return models
    }

    private suspend fun fetchListado(currentSession: Session, brandId: String, modelId: String): List<IdaeListRow> {
        val filters = "_token=${currentSession.token}" +
            "&tipo=marca-y-modelo&motorizacion=&categoria=&segmento=" +
            "&marca=$brandId&modelo=$modelId"
        val json = ajax(
            currentSession,
            listOf(
                "_token" to currentSession.token,
                "campo" to "listado",
                "ciclo" to "wltp",
                "draw" to "1",
                "start" to "0",
                "length" to MAX_RESULTS.toString(),
                "filtros" to filters
            )
        )
        return IdaeParsing.parseListRows(json)
    }

    private suspend fun fetchDetail(currentSession: Session, id: String): IdaeDetail? {
        val json = ajax(
            currentSession,
            listOf("_token" to currentSession.token, "campo" to "detalle", "id" to id)
        )
        return IdaeParsing.parseDetail(json)
    }

    private suspend fun ajax(currentSession: Session, fields: List<Pair<String, String>>): String {
        val first = postAjax(currentSession, fields)
        if (first.contains("CSRF token mismatch", ignoreCase = true)) {
            val refreshed = refreshSession(currentSession.token)
            val retry = postAjax(refreshed, fields)
            if (retry.contains("CSRF token mismatch", ignoreCase = true)) {
                throw IOException("Token CSRF del IDAE rechazado")
            }
            return retry
        }
        return first
    }

    private suspend fun postAjax(currentSession: Session, fields: List<Pair<String, String>>): String =
        withContext(Dispatchers.IO) {
            val builder = FormBody.Builder()
            fields.forEach { (name, value) -> builder.add(name, value) }
            val requestBuilder = Request.Builder()
                .url(AJAX_URL)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .header("X-Requested-With", "XMLHttpRequest")
                .header("X-CSRF-TOKEN", currentSession.token)
                .header("Referer", FORM_URL)
                .post(builder.build())
            if (currentSession.cookies.isNotBlank()) {
                requestBuilder.header("Cookie", currentSession.cookies)
            }
            client.newCall(requestBuilder.build()).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    if (body.contains("CSRF token mismatch", ignoreCase = true)) {
                        return@withContext body
                    }
                    throw IOException("IDAE HTTP ${response.code}")
                }
                body
            }
        }

    private fun buildReference(
        row: IdaeListRow,
        detail: IdaeDetail?,
        brand: IdaeBrand,
        model: IdaeModel
    ): ConsumptionReference {
        val label = IdaeParsing.collapseDuplicateTokens(detail?.title ?: row.label)
        val fuelType = detail?.fuelType ?: IdaeParsing.inferFuelFromName(label)
        // FC-031: en eléctricos el listado WLTP no trae rango; el detalle sí trae
        // consumo eléctrico en kWh/100 km, que se conserva en la misma unidad.
        val min = if (fuelType == FuelType.ELECTRIC) null else row.minConsumption
        val max = if (fuelType == FuelType.ELECTRIC) null else row.maxConsumption
        val average = when {
            detail?.averageConsumption != null -> detail.averageConsumption
            min != null && max != null -> ((min + max) / 2.0 * 100.0).roundToInt() / 100.0
            else -> null
        }
        return ConsumptionReference(
            vehicleLabel = label,
            fuelType = fuelType,
            averageConsumption = average,
            minConsumption = min,
            maxConsumption = max,
            users = null,
            sourceUrl = "https://coches.idae.es/print/detalles/${row.id}",
            year = null,
            brand = brand.name,
            model = model.name
        )
    }

    private companion object {
        const val FORM_URL = "https://coches.idae.es/base-datos/marca-y-modelo"
        const val AJAX_URL = "https://coches.idae.es/ajax"
        const val USER_AGENT = "Mozilla/5.0 (Linux; Android) FuelCompare/1.0"
        const val MAX_RESULTS = 12
        const val SESSION_TTL_MS = 30L * 60L * 1000L
        const val SEARCH_CACHE_TTL_MS = 5L * 60L * 1000L
    }
}
