package com.fuelcompare.data.repository

import com.fuelcompare.data.cache.CacheKeys
import com.fuelcompare.data.cache.SearchCache
import com.fuelcompare.data.local.StationDao
import com.fuelcompare.data.local.StationPriceDao
import com.fuelcompare.data.model.FuelType
import com.fuelcompare.data.model.Station
import com.fuelcompare.data.model.StationPrice
import com.fuelcompare.data.remote.MinistryClient
import com.fuelcompare.data.remote.OfficialStation
import com.fuelcompare.data.remote.RouteResult
import com.fuelcompare.data.remote.ValhallaApi
import com.fuelcompare.data.remote.ValhallaLocation
import com.fuelcompare.data.remote.ValhallaRequest
import com.fuelcompare.data.remote.toRouteResult
import com.fuelcompare.domain.GeoBox
import com.fuelcompare.domain.GeoUtils
import com.fuelcompare.domain.RouteDetour
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

data class StationWithDistance(
    val station: Station,
    val distanceMeters: Double,
    /** Metros recorridos sobre la ruta hasta el punto más cercano a la estación. */
    val alongRouteMeters: Double? = null
)

interface StationRepository {
    fun observeFavorites(): Flow<List<Station>>
    suspend fun allStations(): List<Station>
    suspend fun allPrices(): List<StationPrice>

    /**
     * Gasolineras oficiales dentro del radio, con precios persistidos.
     * Usa la base del Ministerio (incluye nombre, marca, dirección y precios),
     * por lo que no depende de Overpass/OSM para funcionar.
     */
    suspend fun nearby(latitude: Double, longitude: Double, radiusMeters: Int): List<StationWithDistance>

    /** Busca gasolineras oficiales por nombre, marca, dirección o población en toda España. */
    suspend fun searchByName(query: String): List<StationWithDistance>

    /** Gasolineras oficiales dentro del corredor de una ruta OSRM. */
    suspend fun stationsAlongRoute(
        originLat: Double,
        originLon: Double,
        destinationLat: Double,
        destinationLon: Double,
        corridorMeters: Int,
        excludeTolls: Boolean = false
    ): RouteStationsResult

    /** Distancia real por carretera (metros) entre dos puntos, usando Valhalla. */
    suspend fun routeDistanceMeters(
        fromLat: Double,
        fromLon: Double,
        toLat: Double,
        toLon: Double
    ): Double

    /**
     * FC-011: distancia extra real por carretera (metros, ida y vuelta) al
     * insertar una estación como waypoint en la ruta base. Devuelve null si no
     * se puede calcular la ruta.
     */
    suspend fun routeDetourMeters(
        baseLocations: List<ValhallaLocation>,
        stationLat: Double,
        stationLon: Double,
        insertIndex: Int
    ): Double?

    suspend fun setFavorite(stationId: Long, favorite: Boolean)

    /** Precio manual para estaciones sin correspondencia oficial. */
    suspend fun setManualPrice(stationId: Long, fuelType: FuelType, pricePerLiter: Double)
}

data class RouteStationsResult(
    val route: RouteResult,
    val stations: List<StationWithDistance>
)

/**
 * FC-029: completa una respuesta parcial (o de catálogo sin precios) con los
 * precios de la caché anterior, prefiriendo siempre los precios en vivo y
 * añadiendo estaciones cacheadas que la respuesta parcial no incluyera.
 */
internal fun mergeOfficialStationsWithCache(
    live: List<OfficialStation>,
    cached: List<OfficialStation>
): List<OfficialStation> {
    if (cached.isEmpty()) return live
    val cachedById = cached.associateBy { it.id }
    val merged = LinkedHashMap<String, OfficialStation>(live.size + cached.size)
    for (station in live) {
        val old = cachedById[station.id]
        if (old == null) {
            merged[station.id] = station
        } else {
            val missing = old.prices.filterKeys { it !in station.prices }
            merged[station.id] = if (missing.isEmpty()) {
                station
            } else {
                station.copy(prices = station.prices + missing)
            }
        }
    }
    for (old in cached) {
        if (old.id !in merged && old.prices.isNotEmpty()) {
            merged[old.id] = old
        }
    }
    return merged.values.toList()
}

@Singleton
class StationRepositoryImpl @Inject constructor(
    private val ministryClient: MinistryClient,
    private val valhallaApi: ValhallaApi,
    private val stationDao: StationDao,
    private val stationPriceDao: StationPriceDao,
    private val searchCache: SearchCache
) : StationRepository {

    override fun observeFavorites(): Flow<List<Station>> = stationDao.observeFavorites()
    override suspend fun allStations(): List<Station> = stationDao.getAll()
    override suspend fun allPrices(): List<StationPrice> = stationPriceDao.getAll()

    override suspend fun nearby(
        latitude: Double,
        longitude: Double,
        radiusMeters: Int
    ): List<StationWithDistance> = withContext(Dispatchers.IO) {
        val officials = stationsInBoxCached(GeoBox.around(latitude, longitude, radiusMeters))
            .filter {
                GeoUtils.distanceMeters(latitude, longitude, it.latitude, it.longitude) <= radiusMeters
            }
        if (officials.isEmpty()) return@withContext emptyList()

        val persisted = persistOfficials(officials)
        officials.mapNotNull { official ->
            val station = persisted[official.id] ?: return@mapNotNull null
            StationWithDistance(
                station = station,
                distanceMeters = GeoUtils.distanceMeters(
                    latitude, longitude, station.latitude, station.longitude
                )
            )
        }.sortedBy { it.distanceMeters }
    }

    override suspend fun searchByName(query: String): List<StationWithDistance> = withContext(Dispatchers.IO) {
        val officials = ministryClient.searchByName(query)
        if (officials.isEmpty()) return@withContext emptyList()

        val persisted = persistOfficials(officials)
        officials.mapNotNull { official ->
            val station = persisted[official.id] ?: return@mapNotNull null
            StationWithDistance(
                station = station,
                distanceMeters = 0.0 // No hay ubicación de referencia
            )
        }
    }

    override suspend fun stationsAlongRoute(
        originLat: Double,
        originLon: Double,
        destinationLat: Double,
        destinationLon: Double,
        corridorMeters: Int,
        excludeTolls: Boolean
    ): RouteStationsResult = withContext(Dispatchers.IO) {
        val request = com.fuelcompare.data.remote.ValhallaRequest(
            locations = listOf(
                com.fuelcompare.data.remote.ValhallaLocation(originLat, originLon),
                com.fuelcompare.data.remote.ValhallaLocation(destinationLat, destinationLon)
            ),
            costing = "auto",
            costing_options = if (excludeTolls) {
                com.fuelcompare.data.remote.ValhallaCostingOptions(
                    com.fuelcompare.data.remote.ValhallaAutoOptions(avoid_tolls = true)
                )
            } else null,
            directions_options = mapOf("units" to "kilometers")
        )

        val route = try {
            routeCached(request)
        } catch (e: Exception) {
            return@withContext RouteStationsResult(
                RouteResult(0.0, 0.0, emptyList()),
                emptyList()
            )
        } ?: return@withContext RouteStationsResult(
            RouteResult(0.0, 0.0, emptyList()),
            emptyList()
        )

        val polyline = route.polyline
        val box = GeoBox.of(polyline, corridorMeters)
            ?: return@withContext RouteStationsResult(route, emptyList())

        val distances = stationsInBoxCached(box)
            .mapNotNull { official ->
                val distance = GeoUtils.distanceToPolylineMeters(
                    official.latitude, official.longitude, polyline
                )
                if (distance > corridorMeters) return@mapNotNull null
                val alongRoute = GeoUtils.distanceAlongPolylineMeters(
                    official.latitude, official.longitude, polyline
                )
                Triple(official, distance, alongRoute)
            }
        if (distances.isEmpty()) return@withContext RouteStationsResult(route, emptyList())

        val persisted = persistOfficials(distances.map { it.first })
        val stations = distances.mapNotNull { (official, distance, alongRoute) ->
            persisted[official.id]?.let {
                StationWithDistance(it, distance, alongRouteMeters = alongRoute)
            }
        }.sortedBy { it.distanceMeters }

        RouteStationsResult(route, stations)
    }

    // FC-006: distancia real por carretera para el coste de desplazamiento en Home.
    // FC-013: se reutiliza por origen/destino si sigue fresca (2 h y mismo día).
    override suspend fun routeDistanceMeters(
        fromLat: Double,
        fromLon: Double,
        toLat: Double,
        toLon: Double
    ): Double = withContext(Dispatchers.IO) {
        val cacheKey = CacheKeys.routeDistance(fromLat, fromLon, toLat, toLon)
        searchCache.getRouteDistance(cacheKey)?.let { return@withContext it }

        val request = ValhallaRequest(
            locations = listOf(
                ValhallaLocation(fromLat, fromLon),
                ValhallaLocation(toLat, toLon)
            ),
            costing = "auto",
            directions_options = mapOf("units" to "kilometers")
        )
        val route = try {
            valhallaApi.route(request).toRouteResult()
        } catch (e: Exception) {
            return@withContext 0.0
        } ?: return@withContext 0.0
        val distance = route.distanceMeters
        if (distance > 0.0) {
            searchCache.putRouteDistance(cacheKey, distance)
        }
        return@withContext distance
    }

    // FC-011: ruta base y ruta con la estación como waypoint. Ambas pasan por
    // routeCached, así que la ruta base directa ya está en caché y cada
    // waypoint se reutiliza entre peticiones durante la misma ruta.
    override suspend fun routeDetourMeters(
        baseLocations: List<ValhallaLocation>,
        stationLat: Double,
        stationLon: Double,
        insertIndex: Int
    ): Double? = withContext(Dispatchers.IO) {
        if (baseLocations.size < 2) return@withContext null
        val index = insertIndex.coerceIn(1, baseLocations.size - 1)
        val baseRequest = ValhallaRequest(
            locations = baseLocations,
            costing = "auto",
            directions_options = mapOf("units" to "kilometers")
        )
        val viaLocations = baseLocations.toMutableList().apply {
            add(index, ValhallaLocation(stationLat, stationLon))
        }
        val viaRequest = baseRequest.copy(locations = viaLocations)
        try {
            val base = routeCached(baseRequest) ?: return@withContext null
            val via = routeCached(viaRequest) ?: return@withContext null
            if (base.distanceMeters <= 0.0 || via.distanceMeters <= 0.0) {
                return@withContext null
            }
            RouteDetour.extraDistanceMeters(base.distanceMeters, via.distanceMeters)
        } catch (e: Exception) {
            null
        }
    }

    /** FC-013: caja del Ministerio cacheada por coordenadas/radio; la usan Hoy y Ruta (corredor). */
    // FC-027: solo se cachea el resultado si trae precios; si el Geoportal
    // está caído se sirven estaciones del catálogo sin precios y no se
    // cachea, para que la próxima consulta reintente con precios.
    // FC-029: tampoco se cachea una respuesta parcial; además se completan los
    // precios que falten con cachés anteriores para no perderlos por un 503.
    private suspend fun stationsInBoxCached(box: GeoBox): List<OfficialStation> {
        val key = CacheKeys.stationsInBox(box)
        searchCache.getStationsInBox(key)?.let { return it }
        val result = ministryClient.stationsInBox(box)
        val stations = if (result.pricesComplete) {
            result.stations
        } else {
            val cached = searchCache.getStationsInBoxFallback(box)
            mergeOfficialStationsWithCache(result.stations, cached)
        }
        if (result.pricesComplete && stations.any { it.prices.isNotEmpty() }) {
            searchCache.putStationsInBox(key, stations)
        }
        return stations
    }

    /** FC-013: ruta de Valhalla cacheada por origen, destino y opciones. */
    private suspend fun routeCached(
        request: com.fuelcompare.data.remote.ValhallaRequest
    ): RouteResult? {
        val key = CacheKeys.route(request)
        searchCache.getRoute(key)?.let { return it }
        val route = valhallaApi.route(request).toRouteResult()
        if (route != null) {
            searchCache.putRoute(key, route)
        }
        return route
    }

    override suspend fun setFavorite(stationId: Long, favorite: Boolean) =
        stationDao.setFavorite(stationId, favorite)

    override suspend fun setManualPrice(stationId: Long, fuelType: FuelType, pricePerLiter: Double) {
        savePrice(
            StationPrice(
                stationId = stationId,
                fuelType = fuelType,
                pricePerLiter = pricePerLiter,
                isManual = true
            )
        )
    }

    /**
     * Inserta/actualiza estaciones y sus precios en bloque.
     * Devuelve el mapa ministryId -> Station persistida.
     */
    private suspend fun persistOfficials(officials: List<OfficialStation>): Map<String, Station> {
        // SQLite limita el número de parámetros por consulta: se consulta por tandas.
        val existing = officials.map { it.id }.distinct()
            .chunked(SQL_CHUNK)
            .flatMap { stationDao.getByMinistryIds(it) }
            .associateBy { it.ministryId }
        val now = System.currentTimeMillis()
        val toInsert = ArrayList<Station>()
        val toUpdate = ArrayList<Station>()
        val result = HashMap<String, Station>(officials.size)

        for (official in officials) {
            val current = existing[official.id]
            if (current == null) {
                toInsert += Station(
                    name = official.brand ?: "Gasolinera",
                    brand = official.brand,
                    latitude = official.latitude,
                    longitude = official.longitude,
                    ministryId = official.id,
                    verified = true,
                    address = official.address,
                    town = official.town,
                    province = official.province,
                    lastSyncedAt = now
                )
            } else {
                val updated = current.copy(
                    name = official.brand ?: current.name,
                    brand = official.brand ?: current.brand,
                    latitude = official.latitude,
                    longitude = official.longitude,
                    verified = true,
                    address = official.address ?: current.address,
                    town = official.town ?: current.town,
                    province = official.province ?: current.province,
                    lastSyncedAt = now
                )
                toUpdate += updated
                result[official.id] = updated
            }
        }

        if (toUpdate.isNotEmpty()) stationDao.updateAll(toUpdate)
        if (toInsert.isNotEmpty()) {
            val ids = stationDao.insertAll(toInsert)
            toInsert.forEachIndexed { index, station ->
                val id = ids.getOrNull(index) ?: 0L
                val ministryId = station.ministryId
                if (id > 0 && ministryId != null) {
                    result[ministryId] = station.copy(id = id)
                }
            }
        }

        val stationIds = result.values.map { it.id }
        if (stationIds.isNotEmpty()) {
            // FC-029: se actualizan solo los precios recibidos; los tipos no
            // devueltos (p. ej. por un 503 parcial de un producto) se conservan,
            // igual que los manuales. Así no se pierden precios buenos.
            val nowUpdated = System.currentTimeMillis()
            stationIds.chunked(SQL_CHUNK).forEach { chunk ->
                val existingByKey = stationPriceDao.getByStations(chunk)
                    .associateBy { it.stationId to it.fuelType }
                val chunkSet = chunk.toSet()
                val toInsert = ArrayList<StationPrice>()
                val toUpdate = ArrayList<StationPrice>()
                for (official in officials) {
                    val station = result[official.id] ?: continue
                    if (station.id !in chunkSet) continue
                    for ((type, price) in official.prices) {
                        val existing = existingByKey[station.id to type]
                        when {
                            existing == null -> toInsert += StationPrice(
                                stationId = station.id,
                                fuelType = type,
                                pricePerLiter = price,
                                isManual = false,
                                updatedAt = nowUpdated
                            )
                            !existing.isManual && existing.pricePerLiter != price -> toUpdate += existing.copy(
                                pricePerLiter = price,
                                updatedAt = nowUpdated
                            )
                        }
                    }
                }
                if (toUpdate.isNotEmpty()) stationPriceDao.updateAll(toUpdate)
                if (toInsert.isNotEmpty()) stationPriceDao.insertAllIgnore(toInsert)
            }
        }

        return result
    }

    /** Inserta o actualiza respetando el índice único (stationId, fuelType). */
    private suspend fun savePrice(incoming: StationPrice) {
        val existing = stationPriceDao.getPrice(incoming.stationId, incoming.fuelType)
        if (existing == null) {
            stationPriceDao.insert(incoming)
        } else {
            stationPriceDao.update(
                existing.copy(
                    pricePerLiter = incoming.pricePerLiter,
                    isManual = incoming.isManual,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    private companion object {
        const val SQL_CHUNK = 500
    }
}
