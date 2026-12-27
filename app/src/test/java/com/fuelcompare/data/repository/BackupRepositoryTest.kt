package com.fuelcompare.data.repository

import com.fuelcompare.data.backup.BackupCodec
import com.fuelcompare.data.backup.BackupData
import com.fuelcompare.data.backup.BackupDecodeResult
import com.fuelcompare.data.backup.BackupFuel
import com.fuelcompare.data.backup.BackupRefuel
import com.fuelcompare.data.backup.BackupRoute
import com.fuelcompare.data.backup.BackupSettings
import com.fuelcompare.data.backup.BackupStation
import com.fuelcompare.data.backup.BackupVehicle
import com.fuelcompare.data.local.AppSettingsDao
import com.fuelcompare.data.local.DiscountDao
import com.fuelcompare.data.local.FavoriteRouteDao
import com.fuelcompare.data.local.FuelDao
import com.fuelcompare.data.local.RefuelDao
import com.fuelcompare.data.local.StationDao
import com.fuelcompare.data.local.TransactionRunner
import com.fuelcompare.data.local.VehicleDao
import com.fuelcompare.data.model.AppSetting
import com.fuelcompare.data.model.ConsumptionSource
import com.fuelcompare.data.model.Discount
import com.fuelcompare.data.model.DiscountScope
import com.fuelcompare.data.model.FavoriteRoute
import com.fuelcompare.data.model.Fuel
import com.fuelcompare.data.model.FuelType
import com.fuelcompare.data.model.Refuel
import com.fuelcompare.data.model.Station
import com.fuelcompare.data.model.Vehicle
import com.fuelcompare.data.transfer.BackupTransferClient
import com.fuelcompare.data.transfer.BackupTransferEndpoint
import com.fuelcompare.data.transfer.BackupTransferServer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import java.net.InetAddress
import java.nio.file.Files
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupRepositoryTest {

    private class ImmediateTransactionRunner : TransactionRunner {
        override suspend fun <T> run(block: suspend () -> T): T = block()
    }

    private class FakeVehicleDao : VehicleDao {
        val rows = mutableListOf<Vehicle>()
        private var nextId = 1L

        override fun observeAll(): Flow<List<Vehicle>> = flowOf(rows.toList())
        override suspend fun getAll(): List<Vehicle> = rows.toList()
        override fun observeById(id: Long): Flow<Vehicle?> = flowOf(rows.firstOrNull { it.id == id })
        override suspend fun getById(id: Long): Vehicle? = rows.firstOrNull { it.id == id }

        override suspend fun insert(vehicle: Vehicle): Long {
            val id = if (vehicle.id != 0L) vehicle.id else nextId++
            if (id >= nextId) nextId = id + 1
            rows += vehicle.copy(id = id)
            return id
        }

        override suspend fun update(vehicle: Vehicle) {
            val index = rows.indexOfFirst { it.id == vehicle.id }
            if (index >= 0) rows[index] = vehicle
        }

        override suspend fun delete(vehicle: Vehicle) {
            rows.removeAll { it.id == vehicle.id }
        }

        override suspend fun clearFavorite() {
            for (index in rows.indices) rows[index] = rows[index].copy(isFavorite = false)
        }

        override suspend fun markFavorite(vehicleId: Long) {
            for (index in rows.indices) {
                if (rows[index].id == vehicleId) rows[index] = rows[index].copy(isFavorite = true)
            }
        }
    }

    private class FakeFuelDao : FuelDao {
        val rows = mutableListOf<Fuel>()
        private var nextId = 1L

        override fun observeByVehicle(vehicleId: Long): Flow<List<Fuel>> =
            flowOf(rows.filter { it.vehicleId == vehicleId })

        override suspend fun getByVehicle(vehicleId: Long): List<Fuel> =
            rows.filter { it.vehicleId == vehicleId }

        override suspend fun getAll(): List<Fuel> = rows.toList()
        override suspend fun getById(id: Long): Fuel? = rows.firstOrNull { it.id == id }

        override suspend fun insert(fuel: Fuel): Long {
            val id = if (fuel.id != 0L) fuel.id else nextId++
            if (id >= nextId) nextId = id + 1
            rows += fuel.copy(id = id)
            return id
        }

        override suspend fun update(fuel: Fuel) {
            val index = rows.indexOfFirst { it.id == fuel.id }
            if (index >= 0) rows[index] = fuel
        }

        override suspend fun delete(fuel: Fuel) {
            rows.removeAll { it.id == fuel.id }
        }

        override suspend fun setCalculatedConsumption(fuelId: Long, consumption: Double?) {
            val index = rows.indexOfFirst { it.id == fuelId }
            if (index >= 0) rows[index] = rows[index].copy(calculatedConsumption = consumption)
        }
    }

    private class FakeRefuelDao : RefuelDao {
        val rows = mutableListOf<Refuel>()
        private var nextId = 1L

        override fun observeByFuel(fuelId: Long): Flow<List<Refuel>> =
            flowOf(rows.filter { it.fuelId == fuelId })

        override suspend fun getByFuel(fuelId: Long): List<Refuel> =
            rows.filter { it.fuelId == fuelId }

        override suspend fun insert(refuel: Refuel): Long {
            val id = if (refuel.id != 0L) refuel.id else nextId++
            if (id >= nextId) nextId = id + 1
            rows += refuel.copy(id = id)
            return id
        }

        override suspend fun delete(refuel: Refuel) {
            rows.removeAll { it.id == refuel.id }
        }
    }

    private class FakeStationDao : StationDao {
        val rows = mutableListOf<Station>()
        private var nextId = 1L

        override fun observeAll(): Flow<List<Station>> = flowOf(rows.toList())
        override fun observeFavorites(): Flow<List<Station>> =
            flowOf(rows.filter { it.isFavorite })

        override suspend fun getAll(): List<Station> = rows.toList()
        override suspend fun getById(id: Long): Station? = rows.firstOrNull { it.id == id }
        override suspend fun getByMinistryId(ministryId: String): Station? =
            rows.firstOrNull { it.ministryId == ministryId }

        override suspend fun getByOsmId(osmId: Long): Station? = rows.firstOrNull { it.osmId == osmId }
        override suspend fun getByMinistryIds(ids: List<String>): List<Station> =
            rows.filter { it.ministryId in ids }

        override suspend fun insert(station: Station): Long {
            val id = if (station.id != 0L) station.id else nextId++
            if (id >= nextId) nextId = id + 1
            rows += station.copy(id = id)
            return id
        }

        override suspend fun insertAll(stations: List<Station>): List<Long> =
            stations.map { insert(it) }

        override suspend fun update(station: Station) {
            val index = rows.indexOfFirst { it.id == station.id }
            if (index >= 0) rows[index] = station
        }

        override suspend fun updateAll(stations: List<Station>) {
            stations.forEach { update(it) }
        }

        override suspend fun delete(station: Station) {
            rows.removeAll { it.id == station.id }
        }

        override suspend fun setFavorite(stationId: Long, favorite: Boolean) {
            val index = rows.indexOfFirst { it.id == stationId }
            if (index >= 0) rows[index] = rows[index].copy(isFavorite = favorite)
        }
    }

    private class FakeDiscountDao : DiscountDao {
        val rows = mutableListOf<Discount>()
        private var nextId = 1L

        override fun observeAll(): Flow<List<Discount>> = flowOf(rows.toList())
        override suspend fun getAll(): List<Discount> = rows.toList()
        override suspend fun getActive(): List<Discount> = rows.filter { it.active }

        override suspend fun insert(discount: Discount): Long {
            val id = if (discount.id != 0L) discount.id else nextId++
            if (id >= nextId) nextId = id + 1
            rows += discount.copy(id = id)
            return id
        }

        override suspend fun update(discount: Discount) {
            val index = rows.indexOfFirst { it.id == discount.id }
            if (index >= 0) rows[index] = discount
        }

        override suspend fun delete(discount: Discount) {
            rows.removeAll { it.id == discount.id }
        }
    }

    private class FakeFavoriteRouteDao : FavoriteRouteDao {
        val rows = mutableListOf<FavoriteRoute>()
        private var nextId = 1L

        override fun observeAll(): Flow<List<FavoriteRoute>> = flowOf(rows.toList())
        override suspend fun getAll(): List<FavoriteRoute> = rows.toList()

        override suspend fun insert(route: FavoriteRoute): Long {
            val id = if (route.id != 0L) route.id else nextId++
            if (id >= nextId) nextId = id + 1
            rows += route.copy(id = id)
            return id
        }

        override suspend fun delete(route: FavoriteRoute) {
            rows.removeAll { it.id == route.id }
        }
    }

    private class FakeAppSettingsDao : AppSettingsDao {
        val rows = mutableMapOf<String, String>()

        override suspend fun get(key: String): String? = rows[key]
        override fun observe(key: String): Flow<String?> = flowOf(rows[key])
        override suspend fun put(setting: AppSetting) {
            rows[setting.key] = setting.value
        }
    }

    private class Store {
        val vehicles = FakeVehicleDao()
        val fuels = FakeFuelDao()
        val refuels = FakeRefuelDao()
        val stations = FakeStationDao()
        val discounts = FakeDiscountDao()
        val routes = FakeFavoriteRouteDao()
        val settings = FakeAppSettingsDao()

        fun repo() = BackupRepositoryImpl(
            vehicleDao = vehicles,
            fuelDao = fuels,
            refuelDao = refuels,
            stationDao = stations,
            discountDao = discounts,
            favoriteRouteDao = routes,
            appSettingsDao = settings,
            transactionRunner = ImmediateTransactionRunner()
        )
    }

    @Test
    fun `exporta e importa con deduplicacion y remapeo de referencias`() = runBlocking {
        val source = Store()
        val vehicleId = source.vehicles.insert(
            Vehicle(
                name = "Coche",
                brand = "Seat",
                model = "Ibiza",
                year = 2020,
                engine = "1.0",
                notes = "mis notas",
                isFavorite = true
            )
        )
        val fuelId = source.fuels.insert(
            Fuel(
                vehicleId = vehicleId,
                name = "95",
                type = FuelType.GASOLINE_95,
                referenceConsumption = 6.2,
                manualConsumption = 6.5,
                calculatedConsumption = 6.4,
                activeSource = ConsumptionSource.MANUAL,
                tankCapacityLiters = 40.0,
                referenceMin = 5.8,
                referenceMax = 6.8,
                referenceUsers = 12
            )
        )
        source.refuels.insert(
            Refuel(
                fuelId = fuelId,
                date = 1000L,
                liters = 30.0,
                amountEuros = 45.0,
                kilometers = 450.0,
                notes = "Depósito"
            )
        )
        val stationId = source.stations.insert(
            Station(
                name = "Repsol Sol",
                brand = "Repsol",
                latitude = 40.4,
                longitude = -3.7,
                ministryId = "MIN-1",
                osmId = 555L,
                verified = true,
                isFavorite = true,
                address = "Calle",
                town = "Madrid",
                province = "Madrid"
            )
        )
        source.routes.insert(
            FavoriteRoute(
                name = "Madrid → Toledo",
                originText = "Madrid",
                originLat = 40.4,
                originLon = -3.7,
                destinationText = "Toledo",
                destinationLat = 39.8,
                destinationLon = -4.0,
                corridorMeters = 5000,
                selectedVehicleId = vehicleId,
                createdAt = 2000L
            )
        )
        source.discounts.insert(
            Discount(
                scope = DiscountScope.BRAND,
                brand = "Repsol",
                label = "Marca",
                linearPerLiter = 0.05,
                percent = 0.02,
                active = true
            )
        )
        source.discounts.insert(
            Discount(
                scope = DiscountScope.STATION,
                stationId = stationId,
                label = "Estación",
                linearPerLiter = 0.03,
                active = false
            )
        )
        source.settings.put(AppSetting(SettingsRepository.KEY_RADIUS_KM, "20"))
        source.settings.put(AppSetting(SettingsRepository.KEY_CORRIDOR_METERS, "5000"))

        val exported = source.repo().exportData()

        assertEquals(1, exported.vehicles.size)
        assertEquals(1, exported.vehicles.single().fuels.size)
        assertEquals(1, exported.stations.size)
        assertTrue(exported.stations.single().isFavorite)
        assertEquals(0, exported.favoriteRoutes.single().selectedVehicleIndex)
        assertEquals(2, exported.discounts.size)
        assertEquals(
            0,
            exported.discounts.first { it.scope == DiscountScope.STATION }.stationIndex
        )
        assertEquals(BackupSettings(radiusKm = 20, corridorMeters = 5000), exported.settings)

        val json = BackupCodec.encode(exported, "2026-12-26T00:00:00Z")
        val decoded = BackupCodec.decode(json)
        assertTrue(decoded is BackupDecodeResult.Success)
        val data = (decoded as BackupDecodeResult.Success).data

        val dest = Store()
        val destRepo = dest.repo()
        val first = destRepo.importData(data)

        assertEquals(1, first.vehiclesAdded)
        assertEquals(1, first.fuelsAdded)
        assertEquals(1, first.refuelsAdded)
        assertEquals(1, first.stationsAdded)
        assertEquals(1, first.routesAdded)
        assertEquals(2, first.discountsAdded)
        assertTrue(first.settingsApplied)
        val destVehicle = dest.vehicles.rows.single()
        assertTrue(destVehicle.isFavorite)
        assertEquals(destVehicle.id, dest.routes.rows.single().selectedVehicleId)
        assertEquals(
            dest.stations.rows.single().id,
            dest.discounts.rows.first { it.scope == DiscountScope.STATION }.stationId
        )
        assertEquals("20", dest.settings.get(SettingsRepository.KEY_RADIUS_KM))
        assertEquals("5000", dest.settings.get(SettingsRepository.KEY_CORRIDOR_METERS))
        assertEquals(6.5, dest.fuels.rows.single().manualConsumption!!, 0.0)

        val second = destRepo.importData(data)

        assertEquals(0, second.vehiclesAdded)
        assertEquals(1, second.vehiclesExisting)
        assertEquals(0, second.fuelsAdded)
        assertEquals(1, second.fuelsExisting)
        assertEquals(0, second.refuelsAdded)
        assertEquals(0, second.stationsAdded)
        assertEquals(1, second.stationsExisting)
        assertEquals(0, second.routesAdded)
        assertEquals(1, second.routesExisting)
        assertEquals(0, second.discountsAdded)
        assertEquals(2, second.discountsExisting)
        assertEquals(1, dest.vehicles.rows.size)
        assertEquals(1, dest.fuels.rows.size)
        assertEquals(1, dest.refuels.rows.size)
        assertEquals(1, dest.stations.rows.size)
        assertEquals(1, dest.routes.rows.size)
        assertEquals(2, dest.discounts.rows.size)
    }

    @Test
    fun `reutiliza vehiculo y estacion existentes y conserva sus datos`() = runBlocking {
        val dest = Store()
        val existingVehicleId = dest.vehicles.insert(
            Vehicle(
                name = "Coche",
                brand = "Seat",
                model = "Ibiza",
                year = 2020,
                engine = "1.0",
                notes = "notas originales",
                isFavorite = true
            )
        )
        val existingFuelId = dest.fuels.insert(
            Fuel(
                vehicleId = existingVehicleId,
                name = "95",
                type = FuelType.GASOLINE_95,
                manualConsumption = 7.0,
                activeSource = ConsumptionSource.MANUAL
            )
        )
        dest.refuels.insert(
            Refuel(
                fuelId = existingFuelId,
                date = 500L,
                liters = 20.0,
                kilometers = 300.0,
                notes = "previo"
            )
        )
        val existingStationId = dest.stations.insert(
            Station(
                name = "Estación",
                brand = "Marca",
                latitude = 40.0,
                longitude = -3.0,
                osmId = 777L,
                isFavorite = false
            )
        )
        val backup = BackupData(
            vehicles = listOf(
                BackupVehicle(
                    name = " Coche ",
                    brand = "seat",
                    model = "IBIZA",
                    year = 2020,
                    engine = "1.0",
                    notes = "copia",
                    isFavorite = false,
                    fuels = listOf(
                        BackupFuel(
                            name = "95",
                            type = FuelType.GASOLINE_95,
                            referenceConsumption = 6.2,
                            activeSource = ConsumptionSource.REFERENCE,
                            refuels = listOf(
                                BackupRefuel(
                                    date = 500L,
                                    liters = 20.0,
                                    kilometers = 300.0,
                                    notes = "previo"
                                ),
                                BackupRefuel(
                                    date = 900L,
                                    liters = 25.0,
                                    kilometers = 400.0
                                )
                            )
                        )
                    )
                )
            ),
            stations = listOf(
                BackupStation(
                    name = "Estación",
                    brand = "Marca",
                    latitude = 40.0,
                    longitude = -3.0,
                    osmId = 777L,
                    isFavorite = true
                )
            ),
            favoriteRoutes = listOf(
                BackupRoute(
                    name = "Ruta",
                    originText = "A",
                    destinationText = "B",
                    selectedVehicleIndex = 0
                )
            )
        )

        val summary = dest.repo().importData(backup)

        assertEquals(0, summary.vehiclesAdded)
        assertEquals(1, summary.vehiclesExisting)
        assertEquals(0, summary.fuelsAdded)
        assertEquals(1, summary.fuelsExisting)
        assertEquals(1, summary.refuelsAdded)
        assertEquals(0, summary.stationsAdded)
        assertEquals(1, summary.stationsExisting)
        assertEquals(1, summary.routesAdded)
        val vehicle = dest.vehicles.rows.single()
        assertEquals(existingVehicleId, vehicle.id)
        assertEquals("notas originales", vehicle.notes)
        assertTrue(vehicle.isFavorite)
        val fuel = dest.fuels.rows.single()
        assertEquals(existingFuelId, fuel.id)
        assertEquals(7.0, fuel.manualConsumption!!, 0.0)
        assertEquals(6.2, fuel.referenceConsumption!!, 0.0)
        assertEquals(2, dest.refuels.rows.size)
        val station = dest.stations.rows.single()
        assertEquals(existingStationId, station.id)
        assertTrue(station.isFavorite)
        assertEquals(existingVehicleId, dest.routes.rows.single().selectedVehicleId)
    }

    @Test
    fun `exportacion opcional omite descuentos y ajustes`() = runBlocking {
        val source = Store()
        source.stations.insert(
            Station(
                name = "Fav",
                latitude = 40.0,
                longitude = -3.0,
                ministryId = "M1",
                isFavorite = true
            )
        )
        val extraId = source.stations.insert(
            Station(
                name = "Solo descuento",
                latitude = 41.0,
                longitude = -4.0,
                ministryId = "M2",
                isFavorite = false
            )
        )
        source.discounts.insert(
            Discount(
                scope = DiscountScope.STATION,
                stationId = extraId,
                label = "Desc",
                linearPerLiter = 0.1
            )
        )
        source.settings.put(AppSetting(SettingsRepository.KEY_RADIUS_KM, "5"))
        val repo = source.repo()

        val full = repo.exportData(includeDiscounts = true, includeSettings = true)
        assertEquals(listOf("Fav", "Solo descuento"), full.stations.map { it.name })
        assertEquals(1, full.discounts.size)
        assertEquals(BackupSettings(radiusKm = 5, corridorMeters = 2000), full.settings)

        val minimal = repo.exportData(includeDiscounts = false, includeSettings = false)
        assertEquals(listOf("Fav"), minimal.stations.map { it.name })
        assertTrue(minimal.discounts.isEmpty())
        assertNull(minimal.settings)
    }

    @Test
    fun `transfiere la copia por red local e importa deduplicando`() = runBlocking {
        val source = Store()
        val vehicleId = source.vehicles.insert(
            Vehicle(name = "Coche", brand = "Seat", model = "Ibiza", isFavorite = true)
        )
        val fuelId = source.fuels.insert(
            Fuel(
                vehicleId = vehicleId,
                name = "95",
                type = FuelType.GASOLINE_95,
                manualConsumption = 6.5,
                activeSource = ConsumptionSource.MANUAL
            )
        )
        source.refuels.insert(
            Refuel(fuelId = fuelId, date = 1000L, liters = 30.0, kilometers = 450.0)
        )
        source.routes.insert(
            FavoriteRoute(
                name = "Madrid → Toledo",
                originText = "Madrid",
                destinationText = "Toledo",
                selectedVehicleId = vehicleId
            )
        )

        val json = BackupCodec.encode(source.repo().exportData(), "2026-12-26T00:00:00Z")
        val served = CountDownLatch(1)
        val server = BackupTransferServer(
            payload = json.toByteArray(Charsets.UTF_8),
            token = "654321",
            bindAddress = InetAddress.getByName("127.0.0.1"),
            onServed = { served.countDown() }
        )
        try {
            val port = server.start()
            val received = BackupTransferClient(2_000, 2_000).fetch(
                BackupTransferEndpoint("127.0.0.1", port, "654321")
            )
            assertTrue(served.await(2, TimeUnit.SECONDS))

            val decoded = BackupCodec.decode(String(received, Charsets.UTF_8))
            assertTrue(decoded is BackupDecodeResult.Success)
            val data = (decoded as BackupDecodeResult.Success).data

            val dest = Store()
            val destRepo = dest.repo()
            val first = destRepo.importData(data)
            assertEquals(1, first.vehiclesAdded)
            assertEquals(1, first.fuelsAdded)
            assertEquals(1, first.refuelsAdded)
            assertEquals(1, first.routesAdded)

            val second = destRepo.importData(data)
            assertEquals(0, second.vehiclesAdded)
            assertEquals(1, second.vehiclesExisting)
            assertEquals(0, second.fuelsAdded)
            assertEquals(1, second.fuelsExisting)
            assertEquals(0, second.refuelsAdded)
            assertEquals(0, second.routesAdded)
            assertEquals(1, second.routesExisting)
            assertEquals(1, dest.vehicles.rows.size)
            assertEquals(1, dest.fuels.rows.size)
            assertEquals(1, dest.refuels.rows.size)
            assertEquals(1, dest.routes.rows.size)
        } finally {
            server.stop()
        }
    }

    @Test
    fun `flujo completo guardando el archivo en disco y leyendolo en otro dispositivo`() = runBlocking {
        val source = Store()
        val vehicleId = source.vehicles.insert(
            Vehicle(name = "Coche", brand = "Seat", model = "Ibiza", isFavorite = true)
        )
        val fuelId = source.fuels.insert(
            Fuel(
                vehicleId = vehicleId,
                name = "95",
                type = FuelType.GASOLINE_95,
                manualConsumption = 6.5,
                activeSource = ConsumptionSource.MANUAL
            )
        )
        source.refuels.insert(
            Refuel(fuelId = fuelId, date = 1000L, liters = 30.0, kilometers = 450.0)
        )
        source.routes.insert(
            FavoriteRoute(
                name = "Madrid → Toledo",
                originText = "Madrid",
                destinationText = "Toledo",
                selectedVehicleId = vehicleId
            )
        )

        val json = BackupCodec.encode(source.repo().exportData(), "2026-12-26T00:00:00Z")
        val tempFile = Files.createTempFile("fuelcompare-backup-", ".json")
        try {
            Files.write(tempFile, json.toByteArray(Charsets.UTF_8))
            val fromDisk = String(Files.readAllBytes(tempFile), Charsets.UTF_8)
            val decoded = BackupCodec.decode(fromDisk)
            assertTrue(decoded is BackupDecodeResult.Success)
            val dest = Store()
            val summary = dest.repo().importData((decoded as BackupDecodeResult.Success).data)

            assertEquals(1, summary.vehiclesAdded)
            assertEquals(1, summary.fuelsAdded)
            assertEquals(1, summary.refuelsAdded)
            assertEquals(1, summary.routesAdded)
            assertEquals(dest.vehicles.rows.single().id, dest.routes.rows.single().selectedVehicleId)
            assertTrue(dest.vehicles.rows.single().isFavorite)
            assertEquals(1, dest.refuels.rows.size)
        } finally {
            Files.deleteIfExists(tempFile)
        }
    }
}
