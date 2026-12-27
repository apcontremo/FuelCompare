package com.fuelcompare.data.repository

import com.fuelcompare.data.local.FavoriteRouteDao
import com.fuelcompare.data.model.FavoriteRoute
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

/** FC-025: persistencia de rutas favoritas. */
interface FavoriteRouteRepository {
    fun observeAll(): Flow<List<FavoriteRoute>>
    suspend fun getAll(): List<FavoriteRoute>
    suspend fun add(route: FavoriteRoute): Long
    suspend fun delete(route: FavoriteRoute)
}

// FC-033: los fallbacks se pueden localizar desde la capa de presentación;
// los defaults españoles conservan la API y los tests JVM existentes.
/** Nombre visible de una ruta guardada: "Origen → Destino". */
internal fun favoriteRouteName(
    originText: String,
    destinationText: String,
    originFallback: String = "Origen",
    destinationFallback: String = "Destino"
): String {
    val origin = originText.trim().ifBlank { originFallback }
    val destination = destinationText.trim().ifBlank { destinationFallback }
    return "$origin → $destination"
}

/** Evita guardar dos veces la misma ruta (mismo origen, destino y parada). */
internal fun FavoriteRoute.matchesRoute(
    originText: String,
    destinationText: String,
    waypointText: String?
): Boolean =
    originText.trim().equals(this.originText.trim(), ignoreCase = true) &&
        destinationText.trim().equals(this.destinationText.trim(), ignoreCase = true) &&
        waypointText.orEmpty().trim().equals(this.waypointText.orEmpty().trim(), ignoreCase = true)

@Singleton
class FavoriteRouteRepositoryImpl @Inject constructor(
    private val dao: FavoriteRouteDao
) : FavoriteRouteRepository {
    override fun observeAll(): Flow<List<FavoriteRoute>> = dao.observeAll()
    override suspend fun getAll(): List<FavoriteRoute> = dao.getAll()
    override suspend fun add(route: FavoriteRoute): Long = dao.insert(route)
    override suspend fun delete(route: FavoriteRoute) = dao.delete(route)
}
