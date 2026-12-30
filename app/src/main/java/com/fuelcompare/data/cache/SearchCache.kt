package com.fuelcompare.data.cache

import android.content.Context
import android.util.Log
import com.fuelcompare.data.remote.OfficialStation
import com.fuelcompare.data.remote.RouteResult
import com.fuelcompare.data.remote.ValhallaRequest
import com.fuelcompare.domain.GeoBox
import com.google.gson.Gson
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.security.MessageDigest
import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * FC-013: reglas de caducidad de la caché de búsquedas cercanas y rutas.
 * Un resultado (precios de Hoy y Ruta, ruta de Valhalla o distancia) es válido
 * mientras no pasen 2 horas y no se haya cruzado la medianoche (00:00) en la
 * zona horaria local.
 */
object CachePolicy {
    const val TTL_MS = 2L * 60L * 60L * 1000L

    fun isFresh(
        createdAt: Long,
        now: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Boolean {
        val elapsed = now - createdAt
        if (elapsed < 0L || elapsed >= TTL_MS) return false
        val createdDay = Instant.ofEpochMilli(createdAt).atZone(zoneId).toLocalDate()
        val nowDay = Instant.ofEpochMilli(now).atZone(zoneId).toLocalDate()
        return createdDay == nowDay
    }
}

/**
 * Claves normalizadas de caché. Las coordenadas se redondean a 4 decimales
 * (~11 m) para reutilizar la caché con pequeñas oscilaciones del GPS, pero
 * invalidarla en cuanto cambia de verdad la ubicación o la ruta.
 */
object CacheKeys {
    private const val COORD_DECIMALS = 4

    private fun coord(value: Double): String =
        String.format(Locale.US, "%.${COORD_DECIMALS}f", value)

    fun stationsInBox(box: GeoBox): String =
        "box:${coord(box.minLat)},${coord(box.maxLat)},${coord(box.minLon)},${coord(box.maxLon)}"

    fun route(request: ValhallaRequest): String {
        val points = request.locations.joinToString(";") { location ->
            "${coord(location.lat)},${coord(location.lon)}"
        }
        val avoidTolls = request.costing_options?.auto?.avoid_tolls ?: false
        return "route:$points:costing=${request.costing}:avoidTolls=$avoidTolls"
    }

    fun routeDistance(
        fromLat: Double,
        fromLon: Double,
        toLat: Double,
        toLon: Double
    ): String = "distance:${coord(fromLat)},${coord(fromLon)}->${coord(toLat)},${coord(toLon)}"
}

/**
 * Caché persistente en disco de resultados de red de Ministerio y Valhalla.
 *
 * Cada entrada guarda su fecha de creación; [CachePolicy] decide si sigue
 * siendo reutilizable. Un fallo de disco o de JSON nunca rompe la búsqueda:
 * se trata como un fallo de caché y se vuelve a consultar la red.
 */
@Singleton
class SearchCache @Inject constructor(
    @ApplicationContext context: Context
) {
    private val gson = Gson()
    private val rootDir = File(context.cacheDir, "fc_search_cache")
    private val mutex = Mutex()

    private data class StationsEntry(
        val createdAt: Long,
        val stations: List<OfficialStation>,
        // FC-029: entradas antiguas (sin este campo) se consideran incompletas
        // y se vuelven a consultar.
        val complete: Boolean = false
    )

    private data class CachedPoint(val lat: Double, val lon: Double)

    private data class RouteEntry(
        val createdAt: Long,
        val distanceMeters: Double,
        val durationSeconds: Double,
        val points: List<CachedPoint>
    )

    private data class DistanceEntry(
        val createdAt: Long,
        val distanceMeters: Double
    )

    suspend fun getStationsInBox(key: String): List<OfficialStation>? =
        readFresh(CATEGORY_STATIONS, key, StationsEntry::class.java) { it.createdAt }
            ?.takeIf { it.complete }
            ?.stations

    suspend fun putStationsInBox(key: String, stations: List<OfficialStation>) {
        writeEntry(
            CATEGORY_STATIONS,
            key,
            StationsEntry(System.currentTimeMillis(), stations, complete = true)
        )
    }

    /**
     * FC-029: estaciones de la caja presentes en cualquier caché anterior
     * (aunque haya caducado), uniendo precios por estación y tipo y quedándose
     * con el más reciente. Se usa como respaldo cuando el Geoportal responde
     * solo parte de los productos.
     */
    suspend fun getStationsInBoxFallback(box: GeoBox): List<OfficialStation> =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val dir = File(rootDir, CATEGORY_STATIONS)
                val files = dir.listFiles { file ->
                    file.isFile && file.name.endsWith(".json")
                } ?: return@withLock emptyList()

                data class Acc(
                    var createdAt: Long,
                    var station: OfficialStation,
                    val prices: MutableMap<com.fuelcompare.data.model.FuelType, Pair<Long, Double>>
                )

                val acc = LinkedHashMap<String, Acc>()
                for (file in files) {
                    val entry = runCatching {
                        file.readText().let { gson.fromJson(it, StationsEntry::class.java) }
                    }.getOrNull() ?: continue
                    for (station in entry.stations) {
                        if (!box.contains(station.latitude, station.longitude)) continue
                        val current = acc[station.id]
                        if (current == null) {
                            acc[station.id] = Acc(
                                createdAt = entry.createdAt,
                                station = station,
                                prices = station.prices.mapValues { entry.createdAt to it.value }.toMutableMap()
                            )
                        } else {
                            if (entry.createdAt >= current.createdAt) {
                                current.createdAt = entry.createdAt
                                current.station = station
                            }
                            for ((type, price) in station.prices) {
                                val prev = current.prices[type]
                                if (prev == null || entry.createdAt >= prev.first) {
                                    current.prices[type] = entry.createdAt to price
                                }
                            }
                        }
                    }
                }
                acc.values.map { item ->
                    item.station.copy(
                        prices = item.prices.mapValues { (_, value) -> value.second }
                    )
                }
            }
        }

    suspend fun getRoute(key: String): RouteResult? {
        val entry = readFresh(CATEGORY_ROUTES, key, RouteEntry::class.java) { it.createdAt }
            ?: return null
        return RouteResult(
            distanceMeters = entry.distanceMeters,
            durationSeconds = entry.durationSeconds,
            polyline = entry.points.map { it.lat to it.lon }
        )
    }

    suspend fun putRoute(key: String, route: RouteResult) {
        writeEntry(
            CATEGORY_ROUTES,
            key,
            RouteEntry(
                createdAt = System.currentTimeMillis(),
                distanceMeters = route.distanceMeters,
                durationSeconds = route.durationSeconds,
                points = route.polyline.map { CachedPoint(it.first, it.second) }
            )
        )
    }

    suspend fun getRouteDistance(key: String): Double? =
        readFresh(CATEGORY_DISTANCES, key, DistanceEntry::class.java) { it.createdAt }
            ?.distanceMeters

    suspend fun putRouteDistance(key: String, distanceMeters: Double) {
        writeEntry(
            CATEGORY_DISTANCES,
            key,
            DistanceEntry(System.currentTimeMillis(), distanceMeters)
        )
    }

    private suspend fun <T> readFresh(
        category: String,
        key: String,
        clazz: Class<T>,
        createdAtOf: (T) -> Long
    ): T? = withContext(Dispatchers.IO) {
        mutex.withLock {
            val file = fileFor(category, key)
            if (!file.exists()) return@withLock null
            val entry = runCatching {
                file.readText().let { gson.fromJson(it, clazz) }
            }.getOrNull()
            if (entry == null ||
                !CachePolicy.isFresh(createdAtOf(entry), System.currentTimeMillis())
            ) {
                runCatching { file.delete() }
                return@withLock null
            }
            entry
        }
    }

    private suspend fun writeEntry(category: String, key: String, entry: Any) {
        withContext(Dispatchers.IO) {
            mutex.withLock {
                try {
                    val dir = File(rootDir, category)
                    dir.mkdirs()
                    val file = File(dir, "${sha256(key)}.json")
                    val tmp = File(dir, "${file.name}.tmp")
                    tmp.writeText(gson.toJson(entry))
                    if (file.exists()) file.delete()
                    if (!tmp.renameTo(file)) {
                        tmp.copyTo(file, overwrite = true)
                        tmp.delete()
                    }
                } catch (t: Throwable) {
                    Log.w(TAG, "No se pudo guardar en caché $category", t)
                }
                Unit
            }
        }
    }

    private fun fileFor(category: String, key: String): File =
        File(File(rootDir, category), "${sha256(key)}.json")

    private fun sha256(text: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(text.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private companion object {
        const val TAG = "SearchCache"
        const val CATEGORY_STATIONS = "stations"
        const val CATEGORY_ROUTES = "routes"
        const val CATEGORY_DISTANCES = "distances"
    }
}
