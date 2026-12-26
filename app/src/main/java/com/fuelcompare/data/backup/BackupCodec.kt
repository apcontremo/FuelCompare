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
 */
object BackupCodec {
    private val gson: Gson = GsonBuilder()
        .setPrettyPrinting()
        .disableHtmlEscaping()
        .create()

    fun encode(data: BackupData, exportedAt: String = Instant.now().toString()): String =
        gson.toJson(data.toFileDto(exportedAt))

    fun decode(json: String): BackupDecodeResult {
        if (json.isBlank()) {
            return BackupDecodeResult.Error("El archivo está vacío.")
        }
        val root = try {
            JsonParser.parseString(json)
        } catch (e: Exception) {
            return BackupDecodeResult.Error("El archivo no contiene JSON válido.")
        }
        if (!root.isJsonObject) {
            return BackupDecodeResult.Error("La copia no tiene el formato esperado de FuelCompare.")
        }
        val rootObject = root.asJsonObject
        val format = rootObject.get("format")
            ?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }
            ?.asString
        if (format != BACKUP_FORMAT) {
            return BackupDecodeResult.Error("El archivo no es una copia de FuelCompare.")
        }
        val version = try {
            rootObject.get("version")
                ?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isNumber }
                ?.asInt
        } catch (e: Exception) {
            null
        } ?: return BackupDecodeResult.Error("La copia no indica una versión válida.")
        if (version != BACKUP_FORMAT_VERSION) {
            return BackupDecodeResult.Error(
                "Versión de copia no soportada: $version. Esta app admite la versión $BACKUP_FORMAT_VERSION."
            )
        }
        val fileDto = try {
            gson.fromJson(rootObject, BackupFileDto::class.java)
        } catch (e: Exception) {
            return BackupDecodeResult.Error("El archivo contiene datos con un formato no válido.")
        } ?: return BackupDecodeResult.Error("La copia no contiene datos.")
        val dataDto = fileDto.data
            ?: return BackupDecodeResult.Error("La copia no contiene datos.")
        return validate(dataDto)
    }

    private fun validate(data: BackupDataDto): BackupDecodeResult {
        val errors = mutableListOf<String>()

        val vehicleDtos = data.vehicles.orEmpty()
        var favoriteVehicles = 0
        val vehicles = mutableListOf<BackupVehicle>()
        vehicleDtos.forEachIndexed { vehicleIndex, vehicle ->
            val vehicleLabel = "Vehículo ${vehicleIndex + 1}"
            val name = vehicle.name?.trim().orEmpty()
            if (name.isBlank()) errors += "$vehicleLabel: falta el nombre."
            if (vehicle.year != null && vehicle.year < 0) {
                errors += "$vehicleLabel: año no válido."
            }
            if (vehicle.isFavorite == true) favoriteVehicles++

            val fuels = mutableListOf<BackupFuel>()
            vehicle.fuels.orEmpty().forEachIndexed { fuelIndex, fuel ->
                val fuelLabel = "$vehicleLabel, combustible ${fuelIndex + 1}"
                val fuelName = fuel.name?.trim().orEmpty()
                if (fuelName.isBlank()) errors += "$fuelLabel: falta el nombre."
                val type = parseEnum<FuelType>(fuel.type)
                if (type == null) {
                    errors += "$fuelLabel: tipo de combustible no válido (${fuel.type ?: "vacío"})."
                }
                val sourceRaw = fuel.activeSource ?: ConsumptionSource.REFERENCE.name
                val source = parseEnum<ConsumptionSource>(sourceRaw)
                if (source == null) {
                    errors += "$fuelLabel: fuente de consumo no válida ($sourceRaw)."
                }
                validateNonNegative(fuel.referenceConsumption, "$fuelLabel: consumo de referencia", errors)
                validateNonNegative(fuel.manualConsumption, "$fuelLabel: consumo manual", errors)
                validateNonNegative(fuel.calculatedConsumption, "$fuelLabel: consumo calculado", errors)
                validateNonNegative(fuel.tankCapacityLiters, "$fuelLabel: capacidad del depósito", errors)
                validateNonNegative(fuel.referenceMin, "$fuelLabel: consumo mínimo", errors)
                validateNonNegative(fuel.referenceMax, "$fuelLabel: consumo máximo", errors)
                fuel.referenceUsers?.let { if (it < 0) errors += "$fuelLabel: número de usuarios no válido." }

                val refuels = mutableListOf<BackupRefuel>()
                fuel.refuels.orEmpty().forEachIndexed { refuelIndex, refuel ->
                    val refuelLabel = "$fuelLabel, repostaje ${refuelIndex + 1}"
                    val date = refuel.date
                    if (date == null || date < 0) errors += "$refuelLabel: fecha no válida."
                    val liters = refuel.liters
                    if (liters == null || !liters.isFinite() || liters <= 0.0) {
                        errors += "$refuelLabel: los litros deben ser mayores que 0."
                    }
                    val kilometers = refuel.kilometers
                    if (kilometers == null || !kilometers.isFinite() || kilometers < 0.0) {
                        errors += "$refuelLabel: los kilómetros no son válidos."
                    }
                    val amount = refuel.amountEuros
                    if (amount != null && (!amount.isFinite() || amount < 0.0)) {
                        errors += "$refuelLabel: el importe no es válido."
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
            errors += "La copia tiene más de un vehículo favorito."
        }

        val stationDtos = data.stations.orEmpty()
        val stations = mutableListOf<BackupStation>()
        stationDtos.forEachIndexed { index, station ->
            val label = "Estación ${index + 1}"
            val name = station.name?.trim().orEmpty()
            if (name.isBlank()) errors += "$label: falta el nombre."
            val latitude = station.latitude
            val longitude = station.longitude
            if (!isValidLatitude(latitude)) errors += "$label: latitud no válida."
            if (!isValidLongitude(longitude)) errors += "$label: longitud no válida."
            if (station.lastSyncedAt != null && station.lastSyncedAt < 0) {
                errors += "$label: fecha de sincronización no válida."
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
            val label = "Ruta favorita ${index + 1}"
            val origin = route.originText?.trim().orEmpty()
            val destination = route.destinationText?.trim().orEmpty()
            if (origin.isBlank()) errors += "$label: falta el origen."
            if (destination.isBlank()) errors += "$label: falta el destino."
            validateCoordinatePair(route.originLat, route.originLon, "$label: coordenadas de origen", errors)
            validateCoordinatePair(
                route.destinationLat,
                route.destinationLon,
                "$label: coordenadas de destino",
                errors
            )
            validateCoordinatePair(route.waypointLat, route.waypointLon, "$label: coordenadas de parada", errors)
            val corridor = route.corridorMeters ?: 2000
            if (corridor <= 0) errors += "$label: el corredor debe ser mayor que 0."
            val selectedVehicle = route.selectedVehicleIndex
            if (selectedVehicle != null && selectedVehicle !in vehicleDtos.indices) {
                errors += "$label: el vehículo asociado no existe."
            }
            if (route.createdAt != null && route.createdAt < 0) {
                errors += "$label: fecha de creación no válida."
            }
            val name = route.name?.trim()?.takeIf { it.isNotEmpty() }
                ?: "${origin.ifBlank { "Origen" }} → ${destination.ifBlank { "Destino" }}"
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
            val label = "Descuento ${index + 1}"
            val scope = parseEnum<DiscountScope>(discount.scope)
            if (scope == null) {
                errors += "$label: ámbito no válido (${discount.scope ?: "vacío"})."
            }
            val brand = discount.brand?.trim()?.takeIf { it.isNotEmpty() }
            val stationIndex = discount.stationIndex
            when (scope) {
                DiscountScope.BRAND -> if (brand == null) errors += "$label: falta la marca."
                DiscountScope.STATION -> {
                    if (stationIndex == null || stationIndex !in stationDtos.indices) {
                        errors += "$label: la estación referenciada no existe."
                    }
                }
                null -> Unit
            }
            val linear = discount.linearPerLiter ?: 0.0
            val percent = discount.percent ?: 0.0
            if (!linear.isFinite() || linear < 0.0) {
                errors += "$label: descuento lineal no válido."
            }
            if (!percent.isFinite() || percent < 0.0) {
                errors += "$label: descuento porcentual no válido."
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
                errors += "Ajustes: radio no válido ($radius). Valores admitidos: " +
                    SettingsRepository.ALLOWED_RADIUS_KM.sorted().joinToString(", ") + "."
            }
            if (corridor != null && corridor !in SettingsRepository.ALLOWED_CORRIDOR_METERS) {
                errors += "Ajustes: corredor no válido ($corridor). Valores admitidos: " +
                    SettingsRepository.ALLOWED_CORRIDOR_METERS.sorted().joinToString(", ") + "."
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

    private fun validateNonNegative(value: Double?, label: String, errors: MutableList<String>) {
        if (value != null && (!value.isFinite() || value < 0.0)) {
            errors += "$label no válido."
        }
    }

    private fun validateCoordinatePair(
        latitude: Double?,
        longitude: Double?,
        label: String,
        errors: MutableList<String>
    ) {
        if ((latitude == null) != (longitude == null)) {
            errors += "$label incompletas."
            return
        }
        if (latitude != null && !isValidLatitude(latitude)) errors += "$label: latitud no válida."
        if (longitude != null && !isValidLongitude(longitude)) errors += "$label: longitud no válida."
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
