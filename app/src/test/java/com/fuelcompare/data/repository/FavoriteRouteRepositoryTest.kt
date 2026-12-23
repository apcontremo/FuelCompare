package com.fuelcompare.data.repository

import com.fuelcompare.data.local.FavoriteRouteDao
import com.fuelcompare.data.model.FavoriteRoute
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FavoriteRouteRepositoryTest {

    private class FakeFavoriteRouteDao : FavoriteRouteDao {
        private val rows = MutableStateFlow<List<FavoriteRoute>>(emptyList())
        private var nextId = 1L

        private fun List<FavoriteRoute>.ordered(): List<FavoriteRoute> =
            sortedWith(compareByDescending<FavoriteRoute> { it.createdAt }.thenByDescending { it.id })

        override fun observeAll(): Flow<List<FavoriteRoute>> = rows.map { it.ordered() }

        override suspend fun getAll(): List<FavoriteRoute> = rows.value.ordered()

        override suspend fun insert(route: FavoriteRoute): Long {
            val id = nextId++
            rows.value = rows.value + route.copy(id = id)
            return id
        }

        override suspend fun delete(route: FavoriteRoute) {
            rows.value = rows.value.filterNot { it.id == route.id }
        }
    }

    @Test
    fun `genera un nombre legible con origen y destino`() {
        assertEquals("Madrid → Toledo", favoriteRouteName("  Madrid ", "Toledo "))
        assertEquals("Origen → Destino", favoriteRouteName(" ", ""))
    }

    @Test
    fun `detecta rutas repetidas ignorando mayusculas y espacios`() {
        val saved = FavoriteRoute(
            name = "Madrid → Toledo",
            originText = "Madrid",
            destinationText = "Toledo",
            waypointText = "Aranjuez"
        )
        assertTrue(saved.matchesRoute(" madrid ", "TOLEDO", "aranjuez"))
        assertTrue(
            FavoriteRoute(
                name = "Madrid → Toledo",
                originText = "Madrid",
                destinationText = "Toledo",
                waypointText = null
            ).matchesRoute("Madrid", "Toledo", "   ")
        )
        assertFalse(saved.matchesRoute("Madrid", "Toledo", null))
        assertFalse(saved.matchesRoute("Madrid", "Cuenca", "Aranjuez"))
    }

    @Test
    fun `guarda, observa y borra rutas favoritas`() = runBlocking {
        val repo = FavoriteRouteRepositoryImpl(FakeFavoriteRouteDao())
        val first = FavoriteRoute(
            name = "Madrid → Toledo",
            originText = "Madrid",
            destinationText = "Toledo",
            waypointText = "Aranjuez",
            waypointLat = 40.03,
            waypointLon = -3.60,
            corridorMeters = 5000,
            selectedVehicleId = 2L,
            createdAt = 100L
        )
        val second = FavoriteRoute(
            name = "Madrid → Valencia",
            originText = "Madrid",
            destinationText = "Valencia",
            createdAt = 200L
        )

        val firstId = repo.add(first)
        val secondId = repo.add(second)

        assertEquals(listOf(secondId, firstId), repo.observeAll().first().map { it.id })
        assertEquals(2, repo.getAll().size)
        assertEquals("Aranjuez", repo.getAll().first { it.id == firstId }.waypointText)
        assertEquals(5000, repo.getAll().first { it.id == firstId }.corridorMeters)

        repo.delete(second.copy(id = secondId))
        assertEquals(listOf(firstId), repo.observeAll().first().map { it.id })
    }
}
