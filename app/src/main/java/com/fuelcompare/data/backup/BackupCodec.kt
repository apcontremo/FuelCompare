package com.fuelcompare.data.backup

import com.fuelcompare.data.model.ConsumptionSource
import com.fuelcompare.data.model.DiscountScope
import com.fuelcompare.data.model.FuelType
import com.fuelcompare.data.repository.SettingsRepository
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonParser
import java.time.Instant

/**
 * FC-026: codifica y decodifica la copia de seguridad portable.
 * El formato es JSON legible con cabecera `format` + `version` y validación
 * explícita para devolver siempre mensajes de error claros.
 * FC-033: los mensajes de validación se obtienen de `BackupTextProvider`
 * (español por defecto en tests y recursos Android en la app).
 */
object BackupCodec {
    private val gson: Gson = GsonBuilder()
        .setPrettyPrinting()
        .disableHtmlEscaping()
        .create()

    fun encode(data: BackupData, exportedAt: String = Instant.now().toString()): String =
        gson.toJson(data.toFileDto(exportedAt))

    fun decode(
        json: String,
        textProvider: BackupTextProvider = SpanishBackupTextProvider
    ): BackupDecodeResult {
        if (json.isBlank()) {
            return BackupDecodeResult.Error(textProvider.text(BackupTextKey.FILE_EMPTY))
        }
        val root = try {
            JsonParser.parseString(json)
        } catch (e: Exception) {
            return BackupDecodeResult.Error(textProvider.text(BackupTextKey.INVALID_JSON))
        }
        if (!root.isJsonObject) {
            return BackupDecodeResult.Error(textProvider.text(BackupTextKey.UNEXPECTED_FORMAT))
        }
        val rootObject = root.asJsonObject
        val format = rootObject.get("format")
            ?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }
            ?.asString
        if (format != BACKUP_FORMAT) {
            return BackupDecodeResult.Error(textProvider.text(BackupTextKey.NOT_FUELCOMPARE))
        }
        val version = try {
            rootObject.get("version")
                ?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isNumber }
                ?.asInt
        } catch (e: Exception) {
            null
        } ?: return BackupDecodeResult.Error(textProvider.text(BackupTextKey.INVALID_VERSION))
        if (version != BACKUP_FORMAT_VERSION) {
            return BackupDecodeResult.Error(
                textProvider.text(
                    BackupTextKey.UNSUPPORTED_VERSION,
                    version,
                    BACKUP_FORMAT_VERSION
                )
            )
        }
        val fileDto = try {
            gson.fromJson(rootObject, BackupFileDto::class.java)
        } catch (e: Exception) {
            return BackupDecodeResult.Error(textProvider.text(BackupTextKey.INVALID_DATA_FORMAT))
        } ?: return BackupDecodeResult.Error(textProvider.text(BackupTextKey.NO_DATA))
        val dataDto = fileDto.data
            ?: return BackupDecodeResult.Error(textProvider.text(BackupTextKey.NO_DATA))
        return validate(dataDto, textProvider)
    }

    private fun validate(
        data: BackupDataDto,
        textProvider: BackupTextProvider
    ): BackupDecodeResult {
        val errors = mutableListOf<String>()

        val vehicleDtos = data.vehicles.orEmpty()
        var favoriteVehicles = 0
        val vehicles = mutableListOf<BackupVehicle>()
        vehicleDtos.forEachIndexed { vehicleIndex, vehicle ->
            val vehicleLabel = textProvider.text(BackupTextKey.VEHICLE_LABEL, vehicleIndex + 1)
            val name = vehicle.name?.trim().orEmpty()
            if (name.isBlank()) errors += textProvider.text(BackupTextKey.MISSING_NAME, vehicleLabel)
            if (vehicle.year != null && vehicle.year < 0) {
                errors += textProvider.text(BackupTextKey.INVALID_YEAR, vehicleLabel)
            }
            if (vehicle.isFavorite == true) favoriteVehicles++

            val fuels = mutableListOf<BackupFuel>()
            vehicle.fuels.orEmpty().forEachIndexed { fuelIndex, fuel ->
                val fuelLabel = textProvider.text(
                    BackupTextKey.FUEL_LABEL,
                    vehicleLabel,
                    fuelIndex + 1
                )
                val fuelName = fuel.name?.trim().orEmpty()
                if (fuelName.isBlank()) errors += textProvider.text(BackupTextKey.MISSING_NAME, fuelLabel)
                val type = parseEnum<FuelType>(fuel.type)
                if (type == null) {
                    errors += textProvider.text(
                        BackupTextKey.INVALID_FUEL_TYPE,
                        fuelLabel,
                        fuel.type ?: textProvider.text(BackupTextKey.EMPTY_VALUE)
                    )
                }
                val sourceRaw = fuel.activeSource ?: ConsumptionSource.REFERENCE.name
                val source = parseEnum<ConsumptionSource>(sourceRaw)
                if (source == null) {
                    errors += textProvider.text(
                        BackupTextKey.INVALID_SOURCE,
                        fuelLabel,
                        sourceRaw
                    )
                }
                validateNonNegative(
                    fuel.referenceConsumption,
                    textProvider.text(BackupTextKey.REFERENCE_CONSUMPTION_LABEL, fuelLabel),
                    textProvider,
                    errors
                )
                validateNonNegative(
                    fuel.manualConsumption,
                    textProvider.text(BackupTextKey.MANUAL_CONSUMPTION_LABEL, fuelLabel),
                    textProvider,
                    errors
                )
                validateNonNegative(
                    fuel.calculatedConsumption,
                    textProvider.text(BackupTextKey.CALCULATED_CONSUMPTION_LABEL, fuelLabel),
                    textProvider,
                    errors
                )
                validateNonNegative(
                    fuel.tankCapacityLiters,
                    textProvider.text(BackupTextKey.TANK_CAPACITY_LABEL, fuelLabel),
                    textProvider,
                    errors
                )
                validateNonNegative(
                    fuel.referenceMin,
                    textProvider.text(BackupTextKey.MIN_CONSUMPTION_LABEL, fuelLabel),
                    textProvider,
                    errors
                )
                validateNonNegative(
                    fuel.referenceMax,
                    textProvider.text(BackupTextKey.MAX_CONSUMPTION_LABEL, fuelLabel),
                    textProvider,
                    errors
                )
                fuel.referenceUsers?.let {
                    if (it < 0) {
                        errors += textProvider.text(BackupTextKey.INVALID_REFERENCE_USERS, fuelLabel)
                    }
                }

                val refuels = mutableListOf<BackupRefuel>()
                fuel.refuels.orEmpty().forEachIndexed { refuelIndex, refuel ->
                    val refuelLabel = textProvider.text(
                        BackupTextKey.REFUEL_LABEL,
                        fuelLabel,
                        refuelIndex + 1
                    )
                    val date = refuel.date
                    if (date == null || date < 0) {
                        errors += textProvider.text(BackupTextKey.INVALID_DATE, refuelLabel)
                    }
                    val liters = refuel.liters
                    if (liters == null || !liters.isFinite() || liters <= 0.0) {
                        errors += textProvider.text(BackupTextKey.LITERS_POSITIVE, refuelLabel)
                    }
                    val kilometers = refuel.kilometers
                    if (kilometers == null || !kilometers.isFinite() || kilometers < 0.0) {
                        errors += textProvider.text(BackupTextKey.INVALID_KILOMETERS, refuelLabel)
                    }
                    val amount = refuel.amountEuros
                    if (amount != null && (!amount.isFinite() || amount < 0.0)) {
                        errors += textProvider.text(BackupTextKey.INVALID_AMOUNT, refuelLabel)
                    }
                    refuels += BackupRefuel(
                        date = date ?: 0L,
                        liters = liters ?: 0.0,
                        amountEuros = amount,
                        kilometers = kilometers ?: 0.0,
                        notes = refuel.notes?.trim()?.takeIf { it.isNotEmpty() }
                    )
                }

                if (fuelName.isNotBlank() && type != null && source != null) {
                    fuels += BackupFuel(
                        name = fuelName,
                        type = type,
                        referenceConsumption = fuel.referenceConsumption,
                        manualConsumption = fuel.manualConsumption,
                        calculatedConsumption = fuel.calculatedConsumption,
                        activeSource = source,
                        tankCapacityLiters = fuel.tankCapacityLiters,
                        referenceMin = fuel.referenceMin,
                        referenceMax = fuel.referenceMax,
                        referenceUsers = fuel.referenceUsers,
                        refuels = refuels
                    )
                }
            }

            vehicles += BackupVehicle(
                name = name,
                brand = vehicle.brand?.trim().orEmpty(),
                model = vehicle.model?.trim().orEmpty(),
                year = vehicle.year,
                engine = vehicle.engine?.trim()?.takeIf { it.isNotEmpty() },
                notes = vehicle.notes?.trim()?.takeIf { it.isNotEmpty() },
                isFavorite = vehicle.isFavorite == true,
                fuels = fuels
            )
        }
        if (favoriteVehicles > 1) {
            errors += textProvider.text(BackupTextKey.MULTIPLE_FAVORITES)
        }

        val stationDtos = data.stations.orEmpty()
        val stations = mutableListOf<BackupStation>()
        stationDtos.forEachIndexed { index, station ->
            val label = textProvider.text(BackupTextKey.STATION_LABEL, index + 1)
            val name = station.name?.trim().orEmpty()
            if (name.isBlank()) errors += textProvider.text(BackupTextKey.MISSING_NAME, label)
            val latitude = station.latitude
            val longitude = station.longitude
            if (!isValidLatitude(latitude)) {
                errors += textProvider.text(BackupTextKey.INVALID_LATITUDE, label)
            }
            if (!isValidLongitude(longitude)) {
                errors += textProvider.text(BackupTextKey.INVALID_LONGITUDE, label)
            }
            if (station.lastSyncedAt != null && station.lastSyncedAt < 0) {
                errors += textProvider.text(BackupTextKey.INVALID_SYNC_DATE, label)
            }
            stations += BackupStation(
                name = name,
                brand = station.brand?.trim()?.takeIf { it.isNotEmpty() },
                latitude = latitude ?: 0.0,
                longitude = longitude ?: 0.0,
                osmId = station.osmId,
                ministryId = station.ministryId?.trim()?.takeIf { it.isNotEmpty() },
                verified = station.verified == true,
                isFavorite = station.isFavorite == true,
                address = station.address?.trim()?.takeIf { it.isNotEmpty() },
                town = station.town?.trim()?.takeIf { it.isNotEmpty() },
                province = station.province?.trim()?.takeIf { it.isNotEmpty() },
                lastSyncedAt = station.lastSyncedAt
            )
        }

        val routeDtos = data.favoriteRoutes.orEmpty()
        val routes = mutableListOf<BackupRoute>()
        routeDtos.forEachIndexed { index, route ->
            val label = textProvider.text(BackupTextKey.ROUTE_LABEL, index + 1)
            val origin = route.originText?.trim().orEmpty()
            val destination = route.destinationText?.trim().orEmpty()
            if (origin.isBlank()) {
                errors += textProvider.text(BackupTextKey.MISSING_ORIGIN, label)
            }
            if (destination.isBlank()) {
                errors += textProvider.text(BackupTextKey.MISSING_DESTINATION, label)
            }
            validateCoordinatePair(
                route.originLat,
                route.originLon,
                textProvider.text(BackupTextKey.ORIGIN_COORDINATES_LABEL, label),
                textProvider,
                errors
            )
            validateCoordinatePair(
                route.destinationLat,
                route.destinationLon,
                textProvider.text(BackupTextKey.DESTINATION_COORDINATES_LABEL, label),
                textProvider,
                errors
            )
            validateCoordinatePair(
                route.waypointLat,
                route.waypointLon,
                textProvider.text(BackupTextKey.WAYPOINT_COORDINATES_LABEL, label),
                textProvider,
                errors
            )
            val corridor = route.corridorMeters ?: 2000
            if (corridor <= 0) {
                errors += textProvider.text(BackupTextKey.INVALID_CORRIDOR, label)
            }
            val selectedVehicle = route.selectedVehicleIndex
            if (selectedVehicle != null && selectedVehicle !in vehicleDtos.indices) {
                errors += textProvider.text(BackupTextKey.MISSING_VEHICLE, label)
            }
            if (route.createdAt != null && route.createdAt < 0) {
                errors += textProvider.text(BackupTextKey.INVALID_CREATED_DATE, label)
            }
            val originFallback = textProvider.text(BackupTextKey.ORIGIN)
            val destinationFallback = textProvider.text(BackupTextKey.DESTINATION)
            val name = route.name?.trim()?.takeIf { it.isNotEmpty() }
                ?: "${origin.ifBlank { originFallback }} → ${destination.ifBlank { destinationFallback }}"
            routes += BackupRoute(
                name = name,
                originText = origin,
                originLat = route.originLat,
                originLon = route.originLon,
                destinationText = destination,
                destinationLat = route.destinationLat,
                destinationLon = route.destinationLon,
                waypointText = route.waypointText?.trim()?.takeIf { it.isNotEmpty() },
                waypointLat = route.waypointLat,
                waypointLon = route.waypointLon,
                corridorMeters = corridor,
                selectedVehicleIndex = selectedVehicle,
                createdAt = route.createdAt ?: 0L
            )
        }

        val discountDtos = data.discounts.orEmpty()
        val discounts = mutableListOf<BackupDiscount>()
        discountDtos.forEachIndexed { index, discount ->
            val label = textProvider.text(BackupTextKey.DISCOUNT_LABEL, index + 1)
            val scope = parseEnum<DiscountScope>(discount.scope)
            if (scope == null) {
                errors += textProvider.text(
                    BackupTextKey.INVALID_SCOPE,
                    label,
                    discount.scope ?: textProvider.text(BackupTextKey.EMPTY_VALUE)
                )
            }
            val brand = discount.brand?.trim()?.takeIf { it.isNotEmpty() }
            val stationIndex = discount.stationIndex
            when (scope) {
                DiscountScope.BRAND -> if (brand == null) {
                    errors += textProvider.text(BackupTextKey.MISSING_BRAND, label)
                }
                DiscountScope.STATION -> {
                    if (stationIndex == null || stationIndex !in stationDtos.indices) {
                        errors += textProvider.text(BackupTextKey.MISSING_STATION_REF, label)
                    }
                }
                null -> Unit
            }
            val linear = discount.linearPerLiter ?: 0.0
            val percent = discount.percent ?: 0.0
            if (!linear.isFinite() || linear < 0.0) {
                errors += textProvider.text(BackupTextKey.INVALID_LINEAR, label)
            }
            if (!percent.isFinite() || percent < 0.0) {
                errors += textProvider.text(BackupTextKey.INVALID_PERCENT, label)
            }
            if (scope != null) {
                discounts += BackupDiscount(
                    scope = scope,
                    brand = if (scope == DiscountScope.BRAND) brand else null,
                    stationIndex = if (scope == DiscountScope.STATION) stationIndex else null,
                    label = discount.label?.trim()?.takeIf { it.isNotEmpty() },
                    linearPerLiter = linear,
                    percent = percent,
                    active = discount.active ?: true
                )
            }
        }

        val settingsDto = data.settings
        var settings: BackupSettings? = null
        if (settingsDto != null) {
            val radius = settingsDto.radiusKm
            val corridor = settingsDto.corridorMeters
            if (radius != null && radius !in SettingsRepository.ALLOWED_RADIUS_KM) {
                errors += textProvider.text(
                    BackupTextKey.INVALID_SETTING_RADIUS,
                    radius,
                    SettingsRepository.ALLOWED_RADIUS_KM.sorted().joinToString(", ")
                )
            }
            if (corridor != null && corridor !in SettingsRepository.ALLOWED_CORRIDOR_METERS) {
                errors += textProvider.text(
                    BackupTextKey.INVALID_SETTING_CORRIDOR,
                    corridor,
                    SettingsRepository.ALLOWED_CORRIDOR_METERS.sorted().joinToString(", ")
                )
            }
            settings = BackupSettings(radiusKm = radius, corridorMeters = corridor)
        }

        if (errors.isNotEmpty()) {
            return BackupDecodeResult.Error(errors.joinToString("\n"))
        }
        return BackupDecodeResult.Success(
            BackupData(
                vehicles = vehicles,
                stations = stations,
                favoriteRoutes = routes,
                discounts = discounts,
                settings = settings
            )
        )
    }

    private fun validateNonNegative(
        value: Double?,
        label: String,
        textProvider: BackupTextProvider,
        errors: MutableList<String>
    ) {
        if (value != null && (!value.isFinite() || value < 0.0)) {
            errors += textProvider.text(BackupTextKey.INVALID_VALUE, label)
        }
    }

    private fun validateCoordinatePair(
        latitude: Double?,
        longitude: Double?,
        label: String,
        textProvider: BackupTextProvider,
        errors: MutableList<String>
    ) {
        if ((latitude == null) != (longitude == null)) {
            errors += textProvider.text(BackupTextKey.INCOMPLETE_COORDINATES, label)
            return
        }
        if (latitude != null && !isValidLatitude(latitude)) {
            errors += textProvider.text(BackupTextKey.INVALID_LATITUDE, label)
        }
        if (longitude != null && !isValidLongitude(longitude)) {
            errors += textProvider.text(BackupTextKey.INVALID_LONGITUDE, label)
        }
    }

    private fun isValidLatitude(value: Double?): Boolean =
        value != null && value.isFinite() && value in -90.0..90.0

    private fun isValidLongitude(value: Double?): Boolean =
        value != null && value.isFinite() && value in -180.0..180.0

    private inline fun <reified T : Enum<T>> parseEnum(raw: String?): T? {
        val normalized = raw?.trim()?.uppercase() ?: return null
        return enumValues<T>().firstOrNull { it.name == normalized }
    }
}
