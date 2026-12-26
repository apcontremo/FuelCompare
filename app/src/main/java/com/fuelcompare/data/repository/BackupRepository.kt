package com.fuelcompare.data.repository

import com.fuelcompare.data.backup.BackupData
import com.fuelcompare.data.backup.BackupDiscount
import com.fuelcompare.data.backup.BackupFuel
import com.fuelcompare.data.backup.BackupImportSummary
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
import com.fuelcompare.data.model.Discount
import com.fuelcompare.data.model.DiscountScope
import com.fuelcompare.data.model.FavoriteRoute
import com.fuelcompare.data.model.Fuel
import com.fuelcompare.data.model.FuelType
import com.fuelcompare.data.model.Refuel
import com.fuelcompare.data.model.Station
import com.fuelcompare.data.model.Vehicle
import javax.inject.Inject
import kotlin.math.abs

// FC-026: exporta e importa vehículos, repostajes, favoritos, rutas, descuentos y ajustes.
interface BackupRepository {
    suspend fun exportData(
        includeDiscounts: Boolean = true,
        includeSettings: Boolean = true
    ): BackupData

    suspend fun importData(data: BackupData): BackupImportSummary
}

class BackupRepositoryImpl @Inject constructor(
    private val vehicleDao: VehicleDao,
    private val fuelDao: FuelDao,
    private val refuelDao: RefuelDao,
    private val stationDao: StationDao,
    private val discountDao: DiscountDao,
    private val favoriteRouteDao: FavoriteRouteDao,
    private val appSettingsDao: AppSettingsDao,
    private val transactionRunner: TransactionRunner
) : BackupRepository {

    override suspend fun exportData(
        includeDiscounts: Boolean,
        includeSettings: Boolean
    ): BackupData {
        val vehicles = vehicleDao.getAll()
        val fuelsByVehicle = fuelDao.getAll().groupBy { it.vehicleId }
        val backupVehicles = vehicles.map { vehicle ->
            BackupVehicle(
                name = vehicle.name,
                brand = vehicle.brand,
                model = vehicle.model,
                year = vehicle.year,
                engine = vehicle.engine,
                notes = vehicle.notes,
                isFavorite = vehicle.isFavorite,
                fuels = fuelsByVehicle[vehicle.id].orEmpty().map { fuel ->
                    BackupFuel(
                        name = fuel.name,
                        type = fuel.type,
                        referenceConsumption = fuel.referenceConsumption,
                        manualConsumption = fuel.manualConsumption,
                        calculatedConsumption = fuel.calculatedConsumption,
                        activeSource = fuel.activeSource,
                        tankCapacityLiters = fuel.tankCapacityLiters,
                        referenceMin = fuel.referenceMin,
                        referenceMax = fuel.referenceMax,
                        referenceUsers = fuel.referenceUsers,
                        refuels = refuelDao.getByFuel(fuel.id)
                            .sortedBy { it.date }
                            .map { refuel ->
                                BackupRefuel(
                                    date = refuel.date,
                                    liters = refuel.liters,
                                    amountEuros = refuel.amountEuros,
                                    kilometers = refuel.kilometers,
                                    notes = refuel.notes
                                )
                            }
                    )
                }
            )
        }

        val allStations = stationDao.getAll()
        val allDiscounts = if (includeDiscounts) discountDao.getAll() else emptyList()
        val neededStationIds = LinkedHashSet<Long>()
        allStations.filter { it.isFavorite }.forEach { neededStationIds += it.id }
        allDiscounts.filter { it.scope == DiscountScope.STATION }
            .forEach { discount -> discount.stationId?.let { neededStationIds += it } }
        val stationsById = allStations.associateBy { it.id }
        val exportedStations = neededStationIds.mapNotNull { stationsById[it] }
        val stationIndexById = exportedStations
            .mapIndexed { index, station -> station.id to index }
            .toMap()
        val backupStations = exportedStations.map { station ->
            BackupStation(
                name = station.name,
                brand = station.brand,
                latitude = station.latitude,
                longitude = station.longitude,
                osmId = station.osmId,
                ministryId = station.ministryId,
                verified = station.verified,
                isFavorite = station.isFavorite,
                address = station.address,
                town = station.town,
                province = station.province,
                lastSyncedAt = station.lastSyncedAt
            )
        }

        val vehicleIndexById = vehicles
            .mapIndexed { index, vehicle -> vehicle.id to index }
            .toMap()
        val backupRoutes = favoriteRouteDao.getAll().map { route ->
            BackupRoute(
                name = route.name,
                originText = route.originText,
                originLat = route.originLat,
                originLon = route.originLon,
                destinationText = route.destinationText,
                destinationLat = route.destinationLat,
                destinationLon = route.destinationLon,
                waypointText = route.waypointText,
                waypointLat = route.waypointLat,
                waypointLon = route.waypointLon,
                corridorMeters = route.corridorMeters,
                selectedVehicleIndex = route.selectedVehicleId?.let { vehicleIndexById[it] },
                createdAt = route.createdAt
            )
        }

        val backupDiscounts = allDiscounts.mapNotNull { discount ->
            when (discount.scope) {
                DiscountScope.BRAND -> BackupDiscount(
                    scope = discount.scope,
                    brand = discount.brand,
                    stationIndex = null,
                    label = discount.label,
                    linearPerLiter = discount.linearPerLiter,
                    percent = discount.percent,
                    active = discount.active
                )

                DiscountScope.STATION -> {
                    val stationId = discount.stationId ?: return@mapNotNull null
                    val stationIndex = stationIndexById[stationId] ?: return@mapNotNull null
                    BackupDiscount(
                        scope = discount.scope,
                        brand = null,
                        stationIndex = stationIndex,
                        label = discount.label,
                        linearPerLiter = discount.linearPerLiter,
                        percent = discount.percent,
                        active = discount.active
                    )
                }
            }
        }

        val backupSettings = if (includeSettings) {
            BackupSettings(
                radiusKm = parseStoredRadiusKm(
                    appSettingsDao.get(SettingsRepository.KEY_RADIUS_KM)
                ),
                corridorMeters = parseStoredCorridorMeters(
                    appSettingsDao.get(SettingsRepository.KEY_CORRIDOR_METERS)
                )
            )
        } else {
            null
        }

        return BackupData(
            vehicles = backupVehicles,
            stations = backupStations,
            favoriteRoutes = backupRoutes,
            discounts = backupDiscounts,
            settings = backupSettings
        )
    }

    override suspend fun importData(data: BackupData): BackupImportSummary = transactionRunner.run {
        var vehiclesAdded = 0
        var vehiclesExisting = 0
        var fuelsAdded = 0
        var fuelsExisting = 0
        var refuelsAdded = 0
        var stationsAdded = 0
        var stationsExisting = 0
        var routesAdded = 0
        var routesExisting = 0
        var discountsAdded = 0
        var discountsExisting = 0
        var settingsApplied = false

        val existingVehicles = vehicleDao.getAll().toMutableList()
        val vehicleByKey = existingVehicles.associateBy { vehicleKey(it) }.toMutableMap()
        val resolvedVehicleIds = LongArray(data.vehicles.size)
        var importedFavoriteVehicleId: Long? = null

        data.vehicles.forEachIndexed { index, backupVehicle ->
            val key = vehicleKey(
                backupVehicle.name,
                backupVehicle.brand,
                backupVehicle.model,
                backupVehicle.year,
                backupVehicle.engine
            )
            val existing = vehicleByKey[key]
            val vehicleId: Long
            if (existing != null) {
                vehicleId = existing.id
                vehiclesExisting++
                if (backupVehicle.isFavorite) importedFavoriteVehicleId = existing.id
            } else {
                val newVehicle = Vehicle(
                    name = backupVehicle.name.trim(),
                    brand = backupVehicle.brand.trim(),
                    model = backupVehicle.model.trim(),
                    year = backupVehicle.year,
                    engine = backupVehicle.engine?.trim()?.takeIf { it.isNotEmpty() },
                    notes = backupVehicle.notes?.trim()?.takeIf { it.isNotEmpty() },
                    isFavorite = false
                )
                vehicleId = vehicleDao.insert(newVehicle)
                vehiclesAdded++
                if (backupVehicle.isFavorite) importedFavoriteVehicleId = vehicleId
                val inserted = newVehicle.copy(id = vehicleId)
                vehicleByKey[key] = inserted
                existingVehicles += inserted
            }
            resolvedVehicleIds[index] = vehicleId

            val fuelByKey = fuelDao.getByVehicle(vehicleId)
                .associateBy { fuelKey(it) }
                .toMutableMap()
            backupVehicle.fuels.forEach { backupFuel ->
                val fKey = fuelKey(backupFuel.name, backupFuel.type)
                val existingFuel = fuelByKey[fKey]
                val fuelId: Long
                if (existingFuel != null) {
                    fuelsExisting++
                    fuelId = existingFuel.id
                    val withMissing = existingFuel.copy(
                        referenceConsumption = existingFuel.referenceConsumption
                            ?: backupFuel.referenceConsumption,
                        manualConsumption = existingFuel.manualConsumption
                            ?: backupFuel.manualConsumption,
                        calculatedConsumption = existingFuel.calculatedConsumption
                            ?: backupFuel.calculatedConsumption,
                        tankCapacityLiters = existingFuel.tankCapacityLiters
                            ?: backupFuel.tankCapacityLiters,
                        referenceMin = existingFuel.referenceMin ?: backupFuel.referenceMin,
                        referenceMax = existingFuel.referenceMax ?: backupFuel.referenceMax,
                        referenceUsers = existingFuel.referenceUsers ?: backupFuel.referenceUsers
                    )
                    val activeMissing = when (withMissing.activeSource) {
                        com.fuelcompare.data.model.ConsumptionSource.REFERENCE ->
                            withMissing.referenceConsumption == null
                        com.fuelcompare.data.model.ConsumptionSource.MANUAL ->
                            withMissing.manualConsumption == null
                        com.fuelcompare.data.model.ConsumptionSource.CALCULATED ->
                            withMissing.calculatedConsumption == null
                    }
                    val merged = if (activeMissing) {
                        withMissing.copy(activeSource = backupFuel.activeSource)
                    } else {
                        withMissing
                    }
                    if (merged != existingFuel) {
                        fuelDao.update(merged)
                        fuelByKey[fKey] = merged
                    }
                } else {
                    val newFuel = Fuel(
                        vehicleId = vehicleId,
                        name = backupFuel.name.trim(),
                        type = backupFuel.type,
                        referenceConsumption = backupFuel.referenceConsumption,
                        manualConsumption = backupFuel.manualConsumption,
                        calculatedConsumption = backupFuel.calculatedConsumption,
                        activeSource = backupFuel.activeSource,
                        tankCapacityLiters = backupFuel.tankCapacityLiters,
                        referenceMin = backupFuel.referenceMin,
                        referenceMax = backupFuel.referenceMax,
                        referenceUsers = backupFuel.referenceUsers
                    )
                    fuelId = fuelDao.insert(newFuel)
                    fuelsAdded++
                    fuelByKey[fKey] = newFuel.copy(id = fuelId)
                }

                val refuelKeys = refuelDao.getByFuel(fuelId).map { refuelKey(it) }.toMutableSet()
                backupFuel.refuels.forEach { backupRefuel ->
                    if (refuelKeys.add(refuelKey(backupRefuel))) {
                        refuelDao.insert(
                            Refuel(
                                fuelId = fuelId,
                                date = backupRefuel.date,
                                liters = backupRefuel.liters,
                                amountEuros = backupRefuel.amountEuros,
                                kilometers = backupRefuel.kilometers,
                                notes = backupRefuel.notes
                            )
                        )
                        refuelsAdded++
                    }
                }
            }
        }
        if (importedFavoriteVehicleId != null) {
            vehicleDao.clearFavorite()
            vehicleDao.markFavorite(importedFavoriteVehicleId!!)
        }

        val allStations = stationDao.getAll().toMutableList()
        val stationByMinistry = allStations
            .mapNotNull { station -> station.ministryId?.let { it to station } }
            .toMap()
            .toMutableMap()
        val stationByOsm = allStations
            .mapNotNull { station -> station.osmId?.let { it to station } }
            .toMap()
            .toMutableMap()
        val resolvedStationIds = LongArray(data.stations.size)
        data.stations.forEachIndexed { index, backupStation ->
            val existing = findExistingStation(
                backupStation,
                stationByMinistry,
                stationByOsm,
                allStations
            )
            if (existing != null) {
                stationsExisting++
                resolvedStationIds[index] = existing.id
                val merged = mergeStation(existing, backupStation)
                if (merged != existing) {
                    stationDao.update(merged)
                    replaceStation(allStations, merged)
                    merged.ministryId?.let { stationByMinistry[it] = merged }
                    merged.osmId?.let { stationByOsm[it] = merged }
                }
            } else {
                val newStation = Station(
                    osmId = backupStation.osmId,
                    name = backupStation.name.trim(),
                    brand = backupStation.brand?.trim()?.takeIf { it.isNotEmpty() },
                    latitude = backupStation.latitude,
                    longitude = backupStation.longitude,
                    ministryId = backupStation.ministryId?.trim()?.takeIf { it.isNotEmpty() },
                    verified = backupStation.verified,
                    isFavorite = backupStation.isFavorite,
                    address = backupStation.address?.trim()?.takeIf { it.isNotEmpty() },
                    town = backupStation.town?.trim()?.takeIf { it.isNotEmpty() },
                    province = backupStation.province?.trim()?.takeIf { it.isNotEmpty() },
                    lastSyncedAt = backupStation.lastSyncedAt
                )
                val stationId = stationDao.insert(newStation)
                val inserted = newStation.copy(id = stationId)
                resolvedStationIds[index] = stationId
                stationsAdded++
                allStations += inserted
                inserted.ministryId?.let { stationByMinistry[it] = inserted }
                inserted.osmId?.let { stationByOsm[it] = inserted }
            }
        }

        val existingRoutes = favoriteRouteDao.getAll().toMutableList()
        data.favoriteRoutes.forEach { backupRoute ->
            val existing = existingRoutes.firstOrNull {
                it.matchesRoute(
                    backupRoute.originText,
                    backupRoute.destinationText,
                    backupRoute.waypointText
                )
            }
            if (existing != null) {
                routesExisting++
            } else {
                val vehicleId = backupRoute.selectedVehicleIndex
                    ?.let { resolvedVehicleIds.getOrNull(it) }
                val name = backupRoute.name.trim().ifBlank {
                    favoriteRouteName(backupRoute.originText, backupRoute.destinationText)
                }
                val route = FavoriteRoute(
                    name = name,
                    originText = backupRoute.originText.trim(),
                    originLat = backupRoute.originLat,
                    originLon = backupRoute.originLon,
                    destinationText = backupRoute.destinationText.trim(),
                    destinationLat = backupRoute.destinationLat,
                    destinationLon = backupRoute.destinationLon,
                    waypointText = backupRoute.waypointText?.trim()?.takeIf { it.isNotEmpty() },
                    waypointLat = backupRoute.waypointLat,
                    waypointLon = backupRoute.waypointLon,
                    corridorMeters = backupRoute.corridorMeters,
                    selectedVehicleId = vehicleId,
                    createdAt = backupRoute.createdAt
                )
                val routeId = favoriteRouteDao.insert(route)
                existingRoutes += route.copy(id = routeId)
                routesAdded++
            }
        }

        val existingDiscounts = discountDao.getAll().toMutableList()
        data.discounts.forEach { backupDiscount ->
            val stationId = if (backupDiscount.scope == DiscountScope.STATION) {
                backupDiscount.stationIndex?.let { resolvedStationIds.getOrNull(it) }
            } else {
                null
            }
            if (backupDiscount.scope == DiscountScope.STATION && stationId == null) return@forEach
            val duplicate = existingDiscounts.any { existing ->
                matchesDiscount(existing, backupDiscount, stationId)
            }
            if (duplicate) {
                discountsExisting++
            } else {
                val discount = Discount(
                    scope = backupDiscount.scope,
                    brand = if (backupDiscount.scope == DiscountScope.BRAND) {
                        backupDiscount.brand?.trim()?.takeIf { it.isNotEmpty() }
                    } else {
                        null
                    },
                    stationId = stationId,
                    label = backupDiscount.label?.trim()?.takeIf { it.isNotEmpty() },
                    linearPerLiter = backupDiscount.linearPerLiter,
                    percent = backupDiscount.percent,
                    active = backupDiscount.active
                )
                val discountId = discountDao.insert(discount)
                existingDiscounts += discount.copy(id = discountId)
                discountsAdded++
            }
        }

        data.settings?.let { settings ->
            var applied = false
            settings.radiusKm
                ?.takeIf { it in SettingsRepository.ALLOWED_RADIUS_KM }
                ?.let {
                    appSettingsDao.put(AppSetting(SettingsRepository.KEY_RADIUS_KM, it.toString()))
                    applied = true
                }
            settings.corridorMeters
                ?.takeIf { it in SettingsRepository.ALLOWED_CORRIDOR_METERS }
                ?.let {
                    appSettingsDao.put(AppSetting(SettingsRepository.KEY_CORRIDOR_METERS, it.toString()))
                    applied = true
                }
            settingsApplied = applied
        }

        BackupImportSummary(
            vehiclesAdded = vehiclesAdded,
            vehiclesExisting = vehiclesExisting,
            fuelsAdded = fuelsAdded,
            fuelsExisting = fuelsExisting,
            refuelsAdded = refuelsAdded,
            stationsAdded = stationsAdded,
            stationsExisting = stationsExisting,
            routesAdded = routesAdded,
            routesExisting = routesExisting,
            discountsAdded = discountsAdded,
            discountsExisting = discountsExisting,
            settingsApplied = settingsApplied
        )
    }

    private fun findExistingStation(
        incoming: BackupStation,
        byMinistry: Map<String, Station>,
        byOsm: Map<Long, Station>,
        all: List<Station>
    ): Station? {
        val ministry = incoming.ministryId?.trim()?.takeIf { it.isNotEmpty() }
        if (ministry != null) byMinistry[ministry]?.let { return it }
        incoming.osmId?.let { osmId -> byOsm[osmId]?.let { return it } }
        return all.firstOrNull { existing ->
            existing.name.trim().equals(incoming.name.trim(), ignoreCase = true) &&
                abs(existing.latitude - incoming.latitude) <= COORD_TOLERANCE &&
                abs(existing.longitude - incoming.longitude) <= COORD_TOLERANCE
        }
    }

    private fun mergeStation(existing: Station, incoming: BackupStation): Station = existing.copy(
        osmId = existing.osmId ?: incoming.osmId,
        ministryId = existing.ministryId ?: incoming.ministryId?.trim()?.takeIf { it.isNotEmpty() },
        brand = existing.brand?.takeIf { it.isNotBlank() }
            ?: incoming.brand?.trim()?.takeIf { it.isNotEmpty() },
        verified = existing.verified || incoming.verified,
        isFavorite = existing.isFavorite || incoming.isFavorite,
        address = existing.address?.takeIf { it.isNotBlank() }
            ?: incoming.address?.trim()?.takeIf { it.isNotEmpty() },
        town = existing.town?.takeIf { it.isNotBlank() }
            ?: incoming.town?.trim()?.takeIf { it.isNotEmpty() },
        province = existing.province?.takeIf { it.isNotBlank() }
            ?: incoming.province?.trim()?.takeIf { it.isNotEmpty() },
        lastSyncedAt = existing.lastSyncedAt ?: incoming.lastSyncedAt
    )

    private fun replaceStation(stations: MutableList<Station>, updated: Station) {
        val index = stations.indexOfFirst { it.id == updated.id }
        if (index >= 0) stations[index] = updated
    }

    private fun matchesDiscount(
        existing: Discount,
        incoming: BackupDiscount,
        stationId: Long?
    ): Boolean {
        if (existing.scope != incoming.scope) return false
        val sameTarget = when (existing.scope) {
            DiscountScope.BRAND -> existing.brand.orEmpty().trim()
                .equals(incoming.brand.orEmpty().trim(), ignoreCase = true)
            DiscountScope.STATION -> existing.stationId == stationId
        }
        if (!sameTarget) return false
        return existing.label.orEmpty().trim()
            .equals(incoming.label.orEmpty().trim(), ignoreCase = true)
    }

    private fun vehicleKey(vehicle: Vehicle): String = vehicleKey(
        vehicle.name,
        vehicle.brand,
        vehicle.model,
        vehicle.year,
        vehicle.engine
    )

    private fun vehicleKey(
        name: String,
        brand: String,
        model: String,
        year: Int?,
        engine: String?
    ): String = listOf(
        name.trim().lowercase(),
        brand.trim().lowercase(),
        model.trim().lowercase(),
        year?.toString().orEmpty(),
        engine.orEmpty().trim().lowercase()
    ).joinToString("|")

    private fun fuelKey(fuel: Fuel): String = fuelKey(fuel.name, fuel.type)

    private fun fuelKey(name: String, type: FuelType): String =
        "${name.trim().lowercase()}|${type.name}"

    private fun refuelKey(refuel: Refuel): String = refuelKey(
        refuel.date,
        refuel.liters,
        refuel.amountEuros,
        refuel.kilometers,
        refuel.notes
    )

    private fun refuelKey(refuel: BackupRefuel): String = refuelKey(
        refuel.date,
        refuel.liters,
        refuel.amountEuros,
        refuel.kilometers,
        refuel.notes
    )

    private fun refuelKey(
        date: Long,
        liters: Double,
        amountEuros: Double?,
        kilometers: Double,
        notes: String?
    ): String = "$date|$liters|${amountEuros.orEmpty()}|$kilometers|${notes.orEmpty().trim()}"

    private fun Double?.orEmpty(): String = this?.toString().orEmpty()

    private companion object {
        const val COORD_TOLERANCE = 0.00001
    }
}
