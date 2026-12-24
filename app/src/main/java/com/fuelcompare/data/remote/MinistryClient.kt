package com.fuelcompare.data.remote

import android.content.Context
import android.util.Log
import com.fuelcompare.data.model.FuelType
import com.fuelcompare.domain.GeoBox
import com.fuelcompare.utils.AppLogger
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import java.net.Inet6Address
import java.net.InetAddress
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.Dispatcher
import okhttp3.Dns
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * Cliente del Geoportal de carburantes (MITECO).
 *
 * El antiguo endpoint EstacionesTerrestres devuelve 503 desde la migración al
 * nuevo Geoportal. Este cliente usa las nuevas APIs:
 *
 * - Catálogo CSV de estaciones (~3 MB, se cachea 6 h): nombre, dirección,
 *   municipio, provincia y coordenadas.
 * - `POST /busquedaEstacionesMapa` por producto y bounding box: precios e IDs
 *   de las estaciones de la zona (respuesta compacta, ~40 KB por producto).
 * - `GET /{id}/busquedaEstacionPrecio` para búsquedas por nombre: precios de
 *   una estación concreta.
 *
 * Todo el trabajo de red y disco se hace en Dispatchers.IO.
 */
@Singleton
class MinistryClient @Inject constructor(
    @ApplicationContext context: Context,
    baseClient: OkHttpClient
) {
    private val client = baseClient.newBuilder()
        // FC-017: el backend IPv4 del Geoportal devuelve 503 mientras que el
        // IPv6 responde bien. OkHttp usa el orden del sistema (IPv4 primero),
        // así que priorizamos IPv6. FastFallback sigue usando IPv4 si la red
        // no tiene IPv6.
        .dns(Ipv6FirstDns)
        .readTimeout(90, TimeUnit.SECONDS)
        .callTimeout(120, TimeUnit.SECONDS)
        .dispatcher(
            Dispatcher().apply {
                maxRequests = 16
                maxRequestsPerHost = 16
            }
        )
        .build()

    /** Gson con nulls: el Geoportal espera el filtro completo. */
    private val filterGson = GsonBuilder().serializeNulls().create()
    private val gson = Gson()

    private val cacheDir = File(context.cacheDir, "ministry")
    private val metadataFile = File(cacheDir, "stations.csv")
    private val metadataMutex = Mutex()

    init {
        // Caché del antiguo endpoint (JSON de ~12 MB) que ya no se usa.
        File(cacheDir, "stations.json").delete()
        File(cacheDir, "stations.json.tmp").delete()
    }
    private val priceCacheMutex = Mutex()
    private val priceCache = HashMap<String, CachedPrices>()

    @Volatile
    private var metadataCache: MetadataCache? = null

    private data class MetadataCache(
        val stamp: Long,
        val stations: List<MetaStation>,
        val byId: Map<String, MetaStation>
    )

    private data class CachedPrices(
        val timestamp: Long,
        val prices: Map<FuelType, Double>
    )

    private data class BoxPrices(
        val latitude: Double,
        val longitude: Double,
        val prices: MutableMap<FuelType, Double> = HashMap()
    )

    // FC-027: si el Geoportal no responde (p. ej. 503 en todas las peticiones),
    // la caja se resuelve con el catálogo local (estaciones y coordenadas)
    // en vez de fallar toda la búsqueda.
    // FC-029: informa de si los precios están completos; una respuesta parcial
    // (algunos productos con 503) no debe cachearse como si fuera completa.
    /** Estaciones oficiales dentro de la caja, ya normalizadas y con precios. */
    suspend fun stationsInBox(box: GeoBox): StationsInBoxResult = withContext(Dispatchers.IO) {
        val metadata = try {
            stationsMetadata()
        } catch (t: Throwable) {
            // Sin catálogo aún podemos devolver lo que trae el mapa (sin marca
            // ni dirección), que es mejor que fallar toda la búsqueda.
            Log.w(TAG, "Catálogo de estaciones no disponible", t)
            AppLogger.warning(TAG, "Catálogo de estaciones no disponible", t)
            null
        }

        var pricesComplete = false
        val pricesById = try {
            val fetched = fetchBoxPrices(box)
            pricesComplete = fetched.complete
            fetched.pricesById
        } catch (t: Throwable) {
            // El Geoportal está caído (p. ej. 503 en todas las peticiones):
            // sin precios en vivo, pero el catálogo local sigue dando
            // estaciones y coordenadas para la caja.
            Log.w(TAG, "No se pudieron descargar los precios del Geoportal; se usan estaciones del catálogo", t)
            AppLogger.warning(TAG, "No se pudieron descargar los precios del Geoportal; se usan estaciones del catálogo", t)
            null
        }
        val result = ArrayList<OfficialStation>()
        if (pricesById != null) {
            for ((id, boxPrices) in pricesById) {
                if (boxPrices.prices.isEmpty()) continue
                val meta = metadata?.byId?.get(id)
                val latitude = meta?.latitude ?: boxPrices.latitude
                val longitude = meta?.longitude ?: boxPrices.longitude
                if (!box.contains(latitude, longitude)) continue
                result += OfficialStation(
                    id = id,
                    brand = meta?.brand,
                    address = meta?.address,
                    town = meta?.town,
                    province = meta?.province,
                    latitude = latitude,
                    longitude = longitude,
                    prices = boxPrices.prices
                )
            }
        } else if (metadata != null) {
            // Geoportal caído: usar las estaciones del catálogo dentro de
            // la caja, sin precios.
            result += catalogStationsInBox(box, metadata.stations)
        }
        StationsInBoxResult(
            stations = result,
            pricesComplete = pricesComplete && pricesById != null
        )
    }

    /** Busca estaciones por marca, dirección, municipio, localidad o provincia. */
    suspend fun searchByName(query: String): List<OfficialStation> = withContext(Dispatchers.IO) {
        val normalized = normalizeForSearch(query)
        if (normalized.length < MIN_SEARCH_CHARS) return@withContext emptyList()

        val metadata = stationsMetadata()
        val matches = metadata.stations.asSequence()
            .filter { it.searchText.contains(normalized) }
            .take(MAX_SEARCH_RESULTS)
            .toList()
        if (matches.isEmpty()) return@withContext emptyList()

        val prices = fetchPricesForStations(matches.map { it.id })
        matches.map { meta ->
            OfficialStation(
                id = meta.id,
                brand = meta.brand,
                address = meta.address,
                town = meta.town,
                province = meta.province,
                latitude = meta.latitude,
                longitude = meta.longitude,
                prices = prices[meta.id].orEmpty()
            )
        }
    }

    // ---------------------------------------------------------------------
    // Catálogo de estaciones (CSV)
    // ---------------------------------------------------------------------

    private suspend fun stationsMetadata(): MetadataCache = metadataMutex.withLock {
        val now = System.currentTimeMillis()
        var file = metadataFile
        val isFresh = file.exists() &&
            file.length() >= MIN_METADATA_BYTES &&
            now - file.lastModified() < TTL_MS

        if (!isFresh) {
            file = try {
                downloadMetadata()
            } catch (t: Throwable) {
                if (file.exists() && file.length() >= MIN_METADATA_BYTES) {
                    Log.w(TAG, "No se pudo actualizar el catálogo; se usa la copia local", t)
                    file
                } else {
                    throw t
                }
            }
        }

        val stamp = file.lastModified()
        metadataCache?.takeIf { it.stamp == stamp }?.let { return@withLock it }

        var parsed = file.inputStream().use { parseMetadataCsv(it) }
        if (parsed.size < MIN_METADATA_STATIONS) {
            // Fichero truncado o formato cambiado: se borra y se reintenta una vez.
            file.delete()
            file = downloadMetadata()
            parsed = file.inputStream().use { parseMetadataCsv(it) }
        }
        if (parsed.size < MIN_METADATA_STATIONS) {
            throw IOException("Catálogo del Geoportal incompleto (${parsed.size} estaciones)").also {
                AppLogger.error(TAG, "Catálogo del Geoportal incompleto (${parsed.size} estaciones)", it)
            }
        }

        MetadataCache(
            stamp = file.lastModified(),
            stations = parsed,
            byId = parsed.associateBy { it.id }
        ).also { metadataCache = it }
    }

    private fun downloadMetadata(): File {
        cacheDir.mkdirs()
        val tmp = File(cacheDir, "stations.csv.tmp")
        try {
            val request = Request.Builder()
                .url(METADATA_URL)
                .header("Accept", "text/csv,*/*")
                .header("User-Agent", USER_AGENT)
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("Geoportal catálogo HTTP ${response.code}")
                }
                val body = response.body ?: throw IOException("Catálogo vacío del Geoportal")
                body.byteStream().use { input ->
                    tmp.outputStream().use { output -> input.copyTo(output) }
                }
            }
            if (tmp.length() < MIN_METADATA_BYTES) {
                throw IOException("Catálogo incompleto del Geoportal (${tmp.length()} bytes)")
            }
            if (metadataFile.exists()) metadataFile.delete()
            if (!tmp.renameTo(metadataFile)) {
                tmp.copyTo(metadataFile, overwrite = true)
                tmp.delete()
            }
            metadataFile.setLastModified(System.currentTimeMillis())
            return metadataFile
        } catch (t: Throwable) {
            tmp.delete()
            AppLogger.error(TAG, "Error descargando catálogo del Geoportal", t)
            throw t
        }
    }

    // ---------------------------------------------------------------------
    // Precios por bounding box (mapa)
    // ---------------------------------------------------------------------

    private data class BoxPricesResult(
        val pricesById: Map<String, BoxPrices>,
        val complete: Boolean
    )

    private suspend fun fetchBoxPrices(box: GeoBox): BoxPricesResult = coroutineScope {
        val outcomes = PRODUCT_FUELS.map { (productId, fuelType) ->
            async(Dispatchers.IO) {
                fuelType to runCatching { fetchProductInBox(box, productId) }
            }
        }.awaitAll()

        if (outcomes.all { it.second.isFailure }) {
            val cause = outcomes.firstNotNullOfOrNull { it.second.exceptionOrNull() }
            AppLogger.error(TAG, "No se pudieron descargar los precios del Geoportal", cause)
            throw IOException("No se pudieron descargar los precios del Geoportal", cause)
        }

        val merged = HashMap<String, BoxPrices>()
        var complete = true
        for ((fuelType, outcome) in outcomes) {
            val stations = outcome.getOrNull()
            if (stations == null) {
                complete = false
                Log.w(TAG, "Fallo al descargar precios de $fuelType", outcome.exceptionOrNull())
                continue
            }
            for (station in stations) {
                val id = station.id?.toString() ?: continue
                val price = station.precio ?: continue
                val latitude = station.latitude ?: continue
                val longitude = station.longitude ?: continue
                val entry = merged.getOrPut(id) { BoxPrices(latitude, longitude) }
                entry.prices[fuelType] = price
            }
        }
        BoxPricesResult(merged, complete)
    }

    private fun fetchProductInBox(box: GeoBox, productId: Int): List<MapStation> =
        fetchProductInBox(box, productId, depth = 0)

    private fun fetchProductInBox(box: GeoBox, productId: Int, depth: Int): List<MapStation> {
        return try {
            requestMap(box, productId)
        } catch (e: GeoportalQueryException) {
            if (depth >= MAX_SPLIT_DEPTH) throw e
            val midLat = (box.minLat + box.maxLat) / 2.0
            val midLon = (box.minLon + box.maxLon) / 2.0
            if (midLat == box.minLat || midLat == box.maxLat ||
                midLon == box.minLon || midLon == box.maxLon
            ) {
                throw e
            }
            // El Geoportal rechaza cajas demasiado grandes: se divide en cuatro.
            listOf(
                GeoBox(box.minLat, midLat, box.minLon, midLon),
                GeoBox(box.minLat, midLat, midLon, box.maxLon),
                GeoBox(midLat, box.maxLat, box.minLon, midLon),
                GeoBox(midLat, box.maxLat, midLon, box.maxLon)
            ).flatMap { fetchProductInBox(it, productId, depth + 1) }
        }
    }

    private fun requestMap(box: GeoBox, productId: Int): List<MapStation> {
        var lastError: IOException? = null
        for (attempt in 0 until MAX_ATTEMPTS) {
            try {
                return requestMapOnce(box, productId)
            } catch (e: GeoportalQueryException) {
                // Error de validación/consulta: no se reintenta igual, se divide la caja.
                throw e
            } catch (e: IOException) {
                lastError = e
                if (attempt < MAX_ATTEMPTS - 1) {
                    Thread.sleep(RETRY_DELAY_MS * (attempt + 1))
                }
            }
        }
        throw lastError ?: IOException("No se pudo consultar el Geoportal").also { AppLogger.error(TAG, "No se pudo consultar el Geoportal", it) }
    }

    private fun requestMapOnce(box: GeoBox, productId: Int): List<MapStation> {
        val filter = MapFilter(
            idProducto = productId,
            x0 = box.minLon,
            y0 = box.minLat,
            x1 = box.maxLon,
            y1 = box.maxLat
        )
        val body = filterGson.toJson(filter).toRequestBody(JSON_MEDIA_TYPE)
        val request = Request.Builder()
            .url("$REST_BASE/busquedaEstacionesMapa")
            .header("Accept", "application/json")
            .header("Content-Type", "application/json; charset=UTF-8")
            .header("Origin", ORIGIN)
            .header("Referer", "$ORIGIN/geoportal-instalaciones/Inicio")
            .header("User-Agent", USER_AGENT)
            .post(body)
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                // FC-017: un 5xx/429 es un fallo temporal del servidor y debe
                // reintentarse, no dividir la caja (eso multiplicaba las
                // peticiones y empeoraba la saturación). Solo los errores de
                // validación (4xx) justifican dividir el área.
                val message = "Geoportal HTTP ${response.code}"
                Log.w(TAG, message)
                if (response.code >= 500 || response.code == 429) {
                    throw IOException(message)
                }
                throw GeoportalQueryException(message)
            }
            val raw = response.body?.string()
                ?: throw GeoportalQueryException("Respuesta vacía del Geoportal")
            val parsed = gson.fromJson(raw, MapSearchResponse::class.java)
                ?: throw GeoportalQueryException("Respuesta inválida del Geoportal")
            if (!parsed.errors.isNullOrEmpty()) {
                throw GeoportalQueryException("Geoportal: ${parsed.errors.joinToString()}")
            }
            return parsed.estaciones?.listaEstaciones.orEmpty()
        }
    }

    // ---------------------------------------------------------------------
    // Precios por estación (búsqueda por nombre)
    // ---------------------------------------------------------------------

    private suspend fun fetchPricesForStations(ids: List<String>): Map<String, Map<FuelType, Double>> {
        val result = HashMap<String, Map<FuelType, Double>>(ids.size)
        for (chunk in ids.chunked(PRICE_CONCURRENCY)) {
            val chunkResults = coroutineScope {
                chunk.map { id ->
                    async(Dispatchers.IO) { id to fetchStationPricesCached(id) }
                }.awaitAll()
            }
            for ((id, prices) in chunkResults) {
                if (prices.isNotEmpty()) result[id] = prices
            }
        }
        return result
    }

    private suspend fun fetchStationPricesCached(id: String): Map<FuelType, Double> {
        val now = System.currentTimeMillis()
        priceCacheMutex.withLock {
            priceCache[id]?.takeIf { now - it.timestamp < TTL_MS }?.let { return it.prices }
        }

        val fetched = try {
            fetchStationPrices(id)
        } catch (t: Throwable) {
            Log.w(TAG, "No se pudieron leer los precios de la estación $id", t)
            AppLogger.warning(TAG, "No se pudieron leer los precios de la estación $id", t)
            priceCacheMutex.withLock { priceCache[id]?.prices } ?: emptyMap()
        }
        if (fetched.isNotEmpty()) {
            priceCacheMutex.withLock {
                priceCache[id] = CachedPrices(now, fetched)
            }
        }
        return fetched
    }

    private fun fetchStationPrices(id: String): Map<FuelType, Double> {
        val request = Request.Builder()
            .url("$REST_BASE/$id/busquedaEstacionPrecio")
            .header("Accept", "application/json")
            .header("User-Agent", USER_AGENT)
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("Geoportal HTTP ${response.code}")
            val raw = response.body?.string() ?: throw IOException("Respuesta vacía del Geoportal")
            val dto = gson.fromJson(raw, StationPriceResponse::class.java)
                ?: throw IOException("Respuesta inválida del Geoportal")
            return dto.toFuelPrices()
        }
    }

    private class GeoportalQueryException(message: String) : IOException(message)

    private companion object {
        const val TAG = "MinistryClient"
        const val REST_BASE = "https://geoportalgasolineras.es/geoportal/rest"
        const val METADATA_URL =
            "https://geoportalgasolineras.es/geoportal/downloadCSVEstacionesDeServicio?idProvincia="
        const val ORIGIN = "https://geoportalgasolineras.es"
        const val USER_AGENT = "FuelCompare/1.0 (Android)"
        const val TTL_MS = 6L * 60 * 60 * 1000
        const val MIN_METADATA_BYTES = 1_000_000L
        const val MIN_METADATA_STATIONS = 1_000
        const val MAX_SEARCH_RESULTS = 50
        const val MIN_SEARCH_CHARS = 3
        const val PRICE_CONCURRENCY = 8
        const val MAX_SPLIT_DEPTH = 2
        const val MAX_ATTEMPTS = 3
        const val RETRY_DELAY_MS = 400L
        val JSON_MEDIA_TYPE = "application/json; charset=UTF-8".toMediaType()
    }
}

/**
 * Resuelve primero las direcciones IPv6.
 *
 * El Geoportal de carburantes tenía su backend IPv4 devolviendo 503 mientras
 * que el IPv6 respondía con normalidad. Android suele devolver IPv4 primero,
 * así que la app fallaba aunque la red sí tenía IPv6. Ordenamos las
 * direcciones para intentar IPv6 antes; si la red no tiene IPv6, OkHttp
 * recurre a IPv4 (FastFallback).
 */
// FC-027: estaciones del catálogo dentro de la caja, sin precios. Se usa
// cuando el Geoportal no responde y la caja se resuelve con el catálogo.
internal fun catalogStationsInBox(
    box: GeoBox,
    metadata: List<MetaStation>?
): List<OfficialStation> {
    if (metadata == null) return emptyList()
    return metadata
        .filter { box.contains(it.latitude, it.longitude) }
        .map { meta ->
            OfficialStation(
                id = meta.id,
                brand = meta.brand,
                address = meta.address,
                town = meta.town,
                province = meta.province,
                latitude = meta.latitude,
                longitude = meta.longitude,
                prices = emptyMap()
            )
        }
}

private object Ipv6FirstDns : Dns {
    override fun lookup(hostname: String): List<InetAddress> =
        Dns.SYSTEM.lookup(hostname).sortedBy { address ->
            if (address is Inet6Address) 0 else 1
        }
}
