package com.fuelcompare.data.repository

import com.fuelcompare.data.local.AppSettingsDao
import com.fuelcompare.data.model.AppSetting
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsRepositoryTest {

    private class FakeAppSettingsDao : AppSettingsDao {
        private val rows = MutableStateFlow<Map<String, String>>(emptyMap())
        val stored: Map<String, String> get() = rows.value

        override suspend fun get(key: String): String? = rows.value[key]

        override fun observe(key: String): Flow<String?> = rows.map { it[key] }

        override suspend fun put(setting: AppSetting) {
            rows.value = rows.value + (setting.key to setting.value)
        }
    }

    @Test
    fun `sin valores guardados usa los valores por defecto`() = runBlocking {
        val repo = SettingsRepositoryImpl(FakeAppSettingsDao())
        assertEquals(10, repo.observeRadiusKm().first())
        assertEquals(2000, repo.observeCorridorMeters().first())
    }

    @Test
    fun `guarda y observa el ultimo radio y corredor elegidos`() = runBlocking {
        val dao = FakeAppSettingsDao()
        val repo = SettingsRepositoryImpl(dao)
        repo.setRadiusKm(20)
        repo.setCorridorMeters(10000)
        assertEquals(20, repo.observeRadiusKm().first())
        assertEquals(10000, repo.observeCorridorMeters().first())
        assertEquals("20", dao.stored[SettingsRepository.KEY_RADIUS_KM])
        assertEquals("10000", dao.stored[SettingsRepository.KEY_CORRIDOR_METERS])
    }

    @Test
    fun `valores fuera de los chips o corruptos caen al valor por defecto`() = runBlocking {
        val dao = FakeAppSettingsDao()
        dao.put(AppSetting(SettingsRepository.KEY_RADIUS_KM, "99"))
        dao.put(AppSetting(SettingsRepository.KEY_CORRIDOR_METERS, "abc"))
        val repo = SettingsRepositoryImpl(dao)
        assertEquals(10, repo.observeRadiusKm().first())
        assertEquals(2000, repo.observeCorridorMeters().first())
    }

    @Test
    fun `ignora valores no permitidos al guardar`() = runBlocking {
        val dao = FakeAppSettingsDao()
        val repo = SettingsRepositoryImpl(dao)
        repo.setRadiusKm(7)
        repo.setCorridorMeters(3000)
        assertEquals(emptyMap<String, String>(), dao.stored)
        assertEquals(10, repo.observeRadiusKm().first())
        assertEquals(2000, repo.observeCorridorMeters().first())
    }
}
