package com.fuelcompare.data.repository

import com.fuelcompare.data.local.AppSettingsDao
import com.fuelcompare.data.model.AppSetting
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * FC-002: preferencias de la app persistidas en la tabla `app_settings`.
 * Se recuerda el último valor elegido en Hoy (radio) y en Ruta (corredor);
 * no hay pantalla de ajustes.
 */
interface SettingsRepository {
    fun observeRadiusKm(): Flow<Int>
    suspend fun setRadiusKm(radiusKm: Int)
    fun observeCorridorMeters(): Flow<Int>
    suspend fun setCorridorMeters(meters: Int)
    fun observeTransferBluetoothMode(): Flow<Boolean>
    suspend fun setTransferBluetoothMode(enabled: Boolean)

    companion object {
        const val KEY_RADIUS_KM = "home_radius_km"
        const val KEY_CORRIDOR_METERS = "route_corridor_meters"
        const val KEY_TRANSFER_BLUETOOTH_MODE = "transfer_bluetooth_mode"
        const val DEFAULT_RADIUS_KM = 10
        const val DEFAULT_CORRIDOR_METERS = 2000
        val ALLOWED_RADIUS_KM = setOf(5, 10, 20)
        val ALLOWED_CORRIDOR_METERS = setOf(2000, 5000, 10000, 20000)
    }
}

/** Acepta solo valores de los chips; cualquier otro (o ausente) cae al valor por defecto. */
internal fun parseStoredRadiusKm(raw: String?): Int =
    raw?.toIntOrNull()?.takeIf { it in SettingsRepository.ALLOWED_RADIUS_KM }
        ?: SettingsRepository.DEFAULT_RADIUS_KM

internal fun parseStoredCorridorMeters(raw: String?): Int =
    raw?.toIntOrNull()?.takeIf { it in SettingsRepository.ALLOWED_CORRIDOR_METERS }
        ?: SettingsRepository.DEFAULT_CORRIDOR_METERS

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    private val appSettingsDao: AppSettingsDao
) : SettingsRepository {

    override fun observeRadiusKm(): Flow<Int> =
        appSettingsDao.observe(SettingsRepository.KEY_RADIUS_KM).map { parseStoredRadiusKm(it) }

    override suspend fun setRadiusKm(radiusKm: Int) {
        if (radiusKm in SettingsRepository.ALLOWED_RADIUS_KM) {
            appSettingsDao.put(AppSetting(SettingsRepository.KEY_RADIUS_KM, radiusKm.toString()))
        }
    }

    override fun observeCorridorMeters(): Flow<Int> =
        appSettingsDao.observe(SettingsRepository.KEY_CORRIDOR_METERS)
            .map { parseStoredCorridorMeters(it) }

    override suspend fun setCorridorMeters(meters: Int) {
        if (meters in SettingsRepository.ALLOWED_CORRIDOR_METERS) {
            appSettingsDao.put(AppSetting(SettingsRepository.KEY_CORRIDOR_METERS, meters.toString()))
        }
    }

    // FC-038: recuerda si la última vez se eligió Bluetooth en Transferencia,
    // para no volver a Wi-Fi tras rotar la pantalla o cambiar de permisos.
    override fun observeTransferBluetoothMode(): Flow<Boolean> =
        appSettingsDao.observe(SettingsRepository.KEY_TRANSFER_BLUETOOTH_MODE)
            .map { it == "true" }

    override suspend fun setTransferBluetoothMode(enabled: Boolean) {
        appSettingsDao.put(
            AppSetting(SettingsRepository.KEY_TRANSFER_BLUETOOTH_MODE, enabled.toString())
        )
    }
}
