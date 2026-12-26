package com.fuelcompare.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import com.fuelcompare.data.model.AppSetting
import com.fuelcompare.data.model.Discount
import com.fuelcompare.data.model.FavoriteRoute
import com.fuelcompare.data.model.Fuel
import com.fuelcompare.data.model.Refuel
import com.fuelcompare.data.model.Station
import com.fuelcompare.data.model.StationPrice
import com.fuelcompare.data.model.Vehicle
import kotlinx.coroutines.flow.Flow

@Dao
interface VehicleDao {
    @Query("SELECT * FROM vehicles ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<Vehicle>>

    @Query("SELECT * FROM vehicles ORDER BY name COLLATE NOCASE")
    suspend fun getAll(): List<Vehicle>

    @Query("SELECT * FROM vehicles WHERE id = :id")
    fun observeById(id: Long): Flow<Vehicle?>

    @Query("SELECT * FROM vehicles WHERE id = :id")
    suspend fun getById(id: Long): Vehicle?

    @Insert suspend fun insert(vehicle: Vehicle): Long
    @Update suspend fun update(vehicle: Vehicle)
    @Delete suspend fun delete(vehicle: Vehicle)

    /** Quita el favorito a todos los vehículos (solo puede haber uno). */
    @Query("UPDATE vehicles SET isFavorite = 0")
    suspend fun clearFavorite()

    @Query("UPDATE vehicles SET isFavorite = 1 WHERE id = :vehicleId")
    suspend fun markFavorite(vehicleId: Long)
}

@Dao
interface FuelDao {
    @Query("SELECT * FROM fuels WHERE vehicleId = :vehicleId ORDER BY name COLLATE NOCASE")
    fun observeByVehicle(vehicleId: Long): Flow<List<Fuel>>

    @Query("SELECT * FROM fuels WHERE vehicleId = :vehicleId ORDER BY name COLLATE NOCASE")
    suspend fun getByVehicle(vehicleId: Long): List<Fuel>

    @Query("SELECT * FROM fuels")
    suspend fun getAll(): List<Fuel>

    @Query("SELECT * FROM fuels WHERE id = :id")
    suspend fun getById(id: Long): Fuel?

    @Insert suspend fun insert(fuel: Fuel): Long
    @Update suspend fun update(fuel: Fuel)
    @Delete suspend fun delete(fuel: Fuel)

    @Query("UPDATE fuels SET calculatedConsumption = :consumption WHERE id = :fuelId")
    suspend fun setCalculatedConsumption(fuelId: Long, consumption: Double?)
}

@Dao
interface RefuelDao {
    @Query("SELECT * FROM refuels WHERE fuelId = :fuelId ORDER BY date DESC")
    fun observeByFuel(fuelId: Long): Flow<List<Refuel>>

    @Query("SELECT * FROM refuels WHERE fuelId = :fuelId ORDER BY date DESC")
    suspend fun getByFuel(fuelId: Long): List<Refuel>

    @Insert suspend fun insert(refuel: Refuel): Long
    @Delete suspend fun delete(refuel: Refuel)
}

@Dao
interface StationDao {
    @Query("SELECT * FROM stations ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<Station>>

    @Query("SELECT * FROM stations WHERE isFavorite = 1 ORDER BY name COLLATE NOCASE")
    fun observeFavorites(): Flow<List<Station>>

    @Query("SELECT * FROM stations")
    suspend fun getAll(): List<Station>

    @Query("SELECT * FROM stations WHERE id = :id")
    suspend fun getById(id: Long): Station?

    @Query("SELECT * FROM stations WHERE ministryId = :ministryId LIMIT 1")
    suspend fun getByMinistryId(ministryId: String): Station?

    @Query("SELECT * FROM stations WHERE osmId = :osmId LIMIT 1")
    suspend fun getByOsmId(osmId: Long): Station?

    @Query("SELECT * FROM stations WHERE ministryId IN (:ids)")
    suspend fun getByMinistryIds(ids: List<String>): List<Station>

    @Insert suspend fun insert(station: Station): Long
    @Insert suspend fun insertAll(stations: List<Station>): List<Long>
    @Update suspend fun update(station: Station)
    @Update suspend fun updateAll(stations: List<Station>)
    @Delete suspend fun delete(station: Station)

    @Query("UPDATE stations SET isFavorite = :favorite WHERE id = :stationId")
    suspend fun setFavorite(stationId: Long, favorite: Boolean)
}

@Dao
interface StationPriceDao {
    @Query("SELECT * FROM station_prices WHERE stationId = :stationId")
    fun observeByStation(stationId: Long): Flow<List<StationPrice>>

    @Query("SELECT * FROM station_prices WHERE stationId = :stationId")
    suspend fun getByStation(stationId: Long): List<StationPrice>

    @Query("SELECT * FROM station_prices WHERE stationId IN (:stationIds)")
    suspend fun getByStations(stationIds: List<Long>): List<StationPrice>

    @Query("SELECT * FROM station_prices")
    suspend fun getAll(): List<StationPrice>

    @Query("SELECT * FROM station_prices WHERE stationId = :stationId AND fuelType = :fuelType LIMIT 1")
    suspend fun getPrice(stationId: Long, fuelType: com.fuelcompare.data.model.FuelType): StationPrice?

    @Insert suspend fun insert(price: StationPrice): Long
    @Update suspend fun update(price: StationPrice)

    /** Inserta precios oficiales ignorando los que ya existan (p. ej. precios manuales). */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(prices: List<StationPrice>)

    @Update suspend fun updateAll(prices: List<StationPrice>)

    @Query("DELETE FROM station_prices WHERE stationId = :stationId AND isManual = 0")
    suspend fun deleteOfficialPrices(stationId: Long)

    @Query("DELETE FROM station_prices WHERE stationId IN (:stationIds) AND isManual = 0")
    suspend fun deleteOfficialPricesFor(stationIds: List<Long>)
}

@Dao
interface DiscountDao {
    @Query("SELECT * FROM discounts ORDER BY brand, label")
    fun observeAll(): Flow<List<Discount>>

    @Query("SELECT * FROM discounts ORDER BY brand, label")
    suspend fun getAll(): List<Discount>

    @Query("SELECT * FROM discounts WHERE active = 1")
    suspend fun getActive(): List<Discount>

    @Insert suspend fun insert(discount: Discount): Long
    @Update suspend fun update(discount: Discount)
    @Delete suspend fun delete(discount: Discount)
}

@Dao
interface AppSettingsDao {
    @Query("SELECT value FROM app_settings WHERE key = :key")
    suspend fun get(key: String): String?

    @Query("SELECT value FROM app_settings WHERE key = :key")
    fun observe(key: String): Flow<String?>

    @Upsert suspend fun put(setting: AppSetting)
}

@Dao
interface FavoriteRouteDao {
    @Query("SELECT * FROM favorite_routes ORDER BY createdAt DESC, id DESC")
    fun observeAll(): Flow<List<FavoriteRoute>>

    @Query("SELECT * FROM favorite_routes ORDER BY createdAt DESC, id DESC")
    suspend fun getAll(): List<FavoriteRoute>

    @Insert suspend fun insert(route: FavoriteRoute): Long
    @Delete suspend fun delete(route: FavoriteRoute)
}
