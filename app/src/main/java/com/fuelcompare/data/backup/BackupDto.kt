package com.fuelcompare.data.backup

import com.google.gson.annotations.SerializedName

internal const val BACKUP_FORMAT = "fuelcompare-backup"
internal const val BACKUP_FORMAT_VERSION = 1

// FC-026: DTOs tolerantes a campos ausentes; BackupCodec valida y convierte al modelo.
internal data class BackupFileDto(
    @SerializedName("format") val format: String? = null,
    @SerializedName("version") val version: Int? = null,
    @SerializedName("exported_at") val exportedAt: String? = null,
    @SerializedName("data") val data: BackupDataDto? = null
)

internal data class BackupDataDto(
    @SerializedName("vehicles") val vehicles: List<BackupVehicleDto>? = null,
    @SerializedName("stations") val stations: List<BackupStationDto>? = null,
    @SerializedName("favorite_routes") val favoriteRoutes: List<BackupRouteDto>? = null,
    @SerializedName("discounts") val discounts: List<BackupDiscountDto>? = null,
    @SerializedName("settings") val settings: BackupSettingsDto? = null
)

internal data class BackupVehicleDto(
    @SerializedName("name") val name: String? = null,
    @SerializedName("brand") val brand: String? = null,
    @SerializedName("model") val model: String? = null,
    @SerializedName("year") val year: Int? = null,
    @SerializedName("engine") val engine: String? = null,
    @SerializedName("notes") val notes: String? = null,
    @SerializedName("is_favorite") val isFavorite: Boolean? = null,
    @SerializedName("fuels") val fuels: List<BackupFuelDto>? = null
)

internal data class BackupFuelDto(
    @SerializedName("name") val name: String? = null,
    @SerializedName("type") val type: String? = null,
    @SerializedName("reference_consumption") val referenceConsumption: Double? = null,
    @SerializedName("manual_consumption") val manualConsumption: Double? = null,
    @SerializedName("calculated_consumption") val calculatedConsumption: Double? = null,
    @SerializedName("active_source") val activeSource: String? = null,
    @SerializedName("tank_capacity_liters") val tankCapacityLiters: Double? = null,
    @SerializedName("reference_min") val referenceMin: Double? = null,
    @SerializedName("reference_max") val referenceMax: Double? = null,
    @SerializedName("reference_users") val referenceUsers: Int? = null,
    @SerializedName("refuels") val refuels: List<BackupRefuelDto>? = null
)

internal data class BackupRefuelDto(
    @SerializedName("date") val date: Long? = null,
    @SerializedName("liters") val liters: Double? = null,
    @SerializedName("amount_euros") val amountEuros: Double? = null,
    @SerializedName("kilometers") val kilometers: Double? = null,
    @SerializedName("notes") val notes: String? = null
)

internal data class BackupStationDto(
    @SerializedName("name") val name: String? = null,
    @SerializedName("brand") val brand: String? = null,
    @SerializedName("latitude") val latitude: Double? = null,
    @SerializedName("longitude") val longitude: Double? = null,
    @SerializedName("osm_id") val osmId: Long? = null,
    @SerializedName("ministry_id") val ministryId: String? = null,
    @SerializedName("verified") val verified: Boolean? = null,
    @SerializedName("is_favorite") val isFavorite: Boolean? = null,
    @SerializedName("address") val address: String? = null,
    @SerializedName("town") val town: String? = null,
    @SerializedName("province") val province: String? = null,
    @SerializedName("last_synced_at") val lastSyncedAt: Long? = null
)

internal data class BackupRouteDto(
    @SerializedName("name") val name: String? = null,
    @SerializedName("origin_text") val originText: String? = null,
    @SerializedName("origin_lat") val originLat: Double? = null,
    @SerializedName("origin_lon") val originLon: Double? = null,
    @SerializedName("destination_text") val destinationText: String? = null,
    @SerializedName("destination_lat") val destinationLat: Double? = null,
    @SerializedName("destination_lon") val destinationLon: Double? = null,
    @SerializedName("waypoint_text") val waypointText: String? = null,
    @SerializedName("waypoint_lat") val waypointLat: Double? = null,
    @SerializedName("waypoint_lon") val waypointLon: Double? = null,
    @SerializedName("corridor_meters") val corridorMeters: Int? = null,
    @SerializedName("selected_vehicle_index") val selectedVehicleIndex: Int? = null,
    @SerializedName("created_at") val createdAt: Long? = null
)

internal data class BackupDiscountDto(
    @SerializedName("scope") val scope: String? = null,
    @SerializedName("brand") val brand: String? = null,
    @SerializedName("station_index") val stationIndex: Int? = null,
    @SerializedName("label") val label: String? = null,
    @SerializedName("linear_per_liter") val linearPerLiter: Double? = null,
    @SerializedName("percent") val percent: Double? = null,
    @SerializedName("active") val active: Boolean? = null
)

internal data class BackupSettingsDto(
    @SerializedName("radius_km") val radiusKm: Int? = null,
    @SerializedName("corridor_meters") val corridorMeters: Int? = null
)

internal fun BackupData.toFileDto(exportedAt: String): BackupFileDto = BackupFileDto(
    format = BACKUP_FORMAT,
    version = BACKUP_FORMAT_VERSION,
    exportedAt = exportedAt,
    data = BackupDataDto(
        vehicles = vehicles.map { it.toDto() },
        stations = stations.map { it.toDto() },
        favoriteRoutes = favoriteRoutes.map { it.toDto() },
        discounts = discounts.map { it.toDto() },
        settings = settings?.toDto()
    )
)

private fun BackupVehicle.toDto() = BackupVehicleDto(
    name = name,
    brand = brand,
    model = model,
    year = year,
    engine = engine,
    notes = notes,
    isFavorite = isFavorite,
    fuels = fuels.map { it.toDto() }
)

private fun BackupFuel.toDto() = BackupFuelDto(
    name = name,
    type = type.name,
    referenceConsumption = referenceConsumption,
    manualConsumption = manualConsumption,
    calculatedConsumption = calculatedConsumption,
    activeSource = activeSource.name,
    tankCapacityLiters = tankCapacityLiters,
    referenceMin = referenceMin,
    referenceMax = referenceMax,
    referenceUsers = referenceUsers,
    refuels = refuels.map { it.toDto() }
)

private fun BackupRefuel.toDto() = BackupRefuelDto(
    date = date,
    liters = liters,
    amountEuros = amountEuros,
    kilometers = kilometers,
    notes = notes
)

private fun BackupStation.toDto() = BackupStationDto(
    name = name,
    brand = brand,
    latitude = latitude,
    longitude = longitude,
    osmId = osmId,
    ministryId = ministryId,
    verified = verified,
    isFavorite = isFavorite,
    address = address,
    town = town,
    province = province,
    lastSyncedAt = lastSyncedAt
)

private fun BackupRoute.toDto() = BackupRouteDto(
    name = name,
    originText = originText,
    originLat = originLat,
    originLon = originLon,
    destinationText = destinationText,
    destinationLat = destinationLat,
    destinationLon = destinationLon,
    waypointText = waypointText,
    waypointLat = waypointLat,
    waypointLon = waypointLon,
    corridorMeters = corridorMeters,
    selectedVehicleIndex = selectedVehicleIndex,
    createdAt = createdAt
)

private fun BackupDiscount.toDto() = BackupDiscountDto(
    scope = scope.name,
    brand = brand,
    stationIndex = stationIndex,
    label = label,
    linearPerLiter = linearPerLiter,
    percent = percent,
    active = active
)

private fun BackupSettings.toDto() = BackupSettingsDto(
    radiusKm = radiusKm,
    corridorMeters = corridorMeters
)
