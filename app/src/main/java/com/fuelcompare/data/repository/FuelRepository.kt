package com.fuelcompare.data.repository

import com.fuelcompare.data.local.DiscountDao
import com.fuelcompare.data.local.FuelDao
import com.fuelcompare.data.local.RefuelDao
import com.fuelcompare.data.local.VehicleDao
import com.fuelcompare.data.model.Discount
import com.fuelcompare.data.model.Fuel
import com.fuelcompare.data.model.Refuel
import com.fuelcompare.data.model.Vehicle
import com.fuelcompare.domain.ConsumptionCalculator
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

interface FuelRepository {
    fun observeVehicles(): Flow<List<Vehicle>>
    fun observeVehicle(id: Long): Flow<Vehicle?>
    suspend fun allVehicles(): List<Vehicle>
    suspend fun addVehicle(vehicle: Vehicle): Long
    suspend fun updateVehicle(vehicle: Vehicle)
    suspend fun deleteVehicle(vehicle: Vehicle)

    /** Marca un vehículo como favorito o quita el favorito si se pasa null. */
    suspend fun setFavoriteVehicle(vehicleId: Long?)

    fun observeFuels(vehicleId: Long): Flow<List<Fuel>>
    suspend fun allFuels(): List<Fuel>
    suspend fun addFuel(fuel: Fuel): Long
    suspend fun updateFuel(fuel: Fuel)
    suspend fun deleteFuel(fuel: Fuel)

    fun observeRefuels(fuelId: Long): Flow<List<Refuel>>
    suspend fun allRefuels(fuelId: Long): List<Refuel>
    suspend fun addRefuel(refuel: Refuel): Long
    suspend fun deleteRefuel(refuel: Refuel)

    /** Recalcula el consumo histórico y lo guarda en el combustible. */
    suspend fun recalculateConsumption(fuelId: Long): Double?

    fun observeDiscounts(): Flow<List<Discount>>
    suspend fun activeDiscounts(): List<Discount>
    suspend fun saveDiscount(discount: Discount): Long
    suspend fun deleteDiscount(discount: Discount)
}

class FuelRepositoryImpl @Inject constructor(
    private val vehicleDao: VehicleDao,
    private val fuelDao: FuelDao,
    private val refuelDao: RefuelDao,
    private val discountDao: DiscountDao
) : FuelRepository {

    override fun observeVehicles(): Flow<List<Vehicle>> = vehicleDao.observeAll()
    override fun observeVehicle(id: Long): Flow<Vehicle?> = vehicleDao.observeById(id)
    override suspend fun allVehicles(): List<Vehicle> = vehicleDao.getAll()
    override suspend fun addVehicle(vehicle: Vehicle): Long = vehicleDao.insert(vehicle)
    override suspend fun updateVehicle(vehicle: Vehicle) = vehicleDao.update(vehicle)
    override suspend fun deleteVehicle(vehicle: Vehicle) = vehicleDao.delete(vehicle)

    override suspend fun setFavoriteVehicle(vehicleId: Long?) {
        vehicleDao.clearFavorite()
        if (vehicleId != null) vehicleDao.markFavorite(vehicleId)
    }

    override fun observeFuels(vehicleId: Long): Flow<List<Fuel>> = fuelDao.observeByVehicle(vehicleId)
    override suspend fun allFuels(): List<Fuel> = fuelDao.getAll()
    override suspend fun addFuel(fuel: Fuel): Long = fuelDao.insert(fuel)
    override suspend fun updateFuel(fuel: Fuel) = fuelDao.update(fuel)
    override suspend fun deleteFuel(fuel: Fuel) = fuelDao.delete(fuel)

    override fun observeRefuels(fuelId: Long): Flow<List<Refuel>> = refuelDao.observeByFuel(fuelId)
    override suspend fun allRefuels(fuelId: Long): List<Refuel> = refuelDao.getByFuel(fuelId)

    override suspend fun addRefuel(refuel: Refuel): Long {
        val id = refuelDao.insert(refuel)
        recalculateConsumption(refuel.fuelId)
        return id
    }

    override suspend fun deleteRefuel(refuel: Refuel) {
        refuelDao.delete(refuel)
        recalculateConsumption(refuel.fuelId)
    }

    override suspend fun recalculateConsumption(fuelId: Long): Double? {
        val refuels = refuelDao.getByFuel(fuelId)
        val consumption = ConsumptionCalculator.historical(refuels)
        fuelDao.setCalculatedConsumption(fuelId, consumption)
        return consumption
    }

    override fun observeDiscounts(): Flow<List<Discount>> = discountDao.observeAll()
    override suspend fun activeDiscounts(): List<Discount> = discountDao.getActive()
    override suspend fun saveDiscount(discount: Discount): Long =
        if (discount.id == 0L) discountDao.insert(discount) else {
            discountDao.update(discount); discount.id
        }

    override suspend fun deleteDiscount(discount: Discount) = discountDao.delete(discount)
}
