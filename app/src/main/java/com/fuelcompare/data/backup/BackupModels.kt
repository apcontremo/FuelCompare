package com.fuelcompare.data.backup

import com.fuelcompare.data.model.ConsumptionSource
import com.fuelcompare.data.model.DiscountScope
import com.fuelcompare.data.model.FuelType

// FC-026: modelo portable de copia de seguridad (JSON versionado, válido PC-a-PC).
// FC-033: el resumen de importación se localiza con `BackupTextProvider`.
data class BackupData(
    val vehicles: List<BackupVehicle> = emptyList(),
    val stations: List<BackupStation> = emptyList(),
    val favoriteRoutes: List<BackupRoute> = emptyList(),
    val discounts: List<BackupDiscount> = emptyList(),
    val settings: BackupSettings? = null
)

data class BackupVehicle(
    val name: String,
    val brand: String = "",
    val model: String = "",
    val year: Int? = null,
    val engine: String? = null,
    val notes: String? = null,
    val isFavorite: Boolean = false,
    val fuels: List<BackupFuel> = emptyList()
)

data class BackupFuel(
    val name: String,
    val type: FuelType,
    val referenceConsumption: Double? = null,
    val manualConsumption: Double? = null,
    val calculatedConsumption: Double? = null,
    val activeSource: ConsumptionSource = ConsumptionSource.REFERENCE,
    val tankCapacityLiters: Double? = null,
    val referenceMin: Double? = null,
    val referenceMax: Double? = null,
    val referenceUsers: Int? = null,
    val refuels: List<BackupRefuel> = emptyList()
)

data class BackupRefuel(
    val date: Long,
    val liters: Double,
    val amountEuros: Double? = null,
    val kilometers: Double,
    val notes: String? = null
)

data class BackupStation(
    val name: String,
    val brand: String? = null,
    val latitude: Double,
    val longitude: Double,
    val osmId: Long? = null,
    val ministryId: String? = null,
    val verified: Boolean = false,
    val isFavorite: Boolean = false,
    val address: String? = null,
    val town: String? = null,
    val province: String? = null,
    val lastSyncedAt: Long? = null
)

data class BackupRoute(
    val name: String,
    val originText: String,
    val originLat: Double? = null,
    val originLon: Double? = null,
    val destinationText: String,
    val destinationLat: Double? = null,
    val destinationLon: Double? = null,
    val waypointText: String? = null,
    val waypointLat: Double? = null,
    val waypointLon: Double? = null,
    val corridorMeters: Int = 2000,
    val selectedVehicleIndex: Int? = null,
    val createdAt: Long = 0L
)

data class BackupDiscount(
    val scope: DiscountScope,
    val brand: String? = null,
    val stationIndex: Int? = null,
    val label: String? = null,
    val linearPerLiter: Double = 0.0,
    val percent: Double = 0.0,
    val active: Boolean = true
)

data class BackupSettings(
    val radiusKm: Int? = null,
    val corridorMeters: Int? = null
)

sealed class BackupDecodeResult {
    data class Success(val data: BackupData) : BackupDecodeResult()
    data class Error(val message: String) : BackupDecodeResult()
}

// FC-026: resumen legible de lo importado (nuevo frente a ya existente).
data class BackupImportSummary(
    val vehiclesAdded: Int = 0,
    val vehiclesExisting: Int = 0,
    val fuelsAdded: Int = 0,
    val fuelsExisting: Int = 0,
    val refuelsAdded: Int = 0,
    val stationsAdded: Int = 0,
    val stationsExisting: Int = 0,
    val routesAdded: Int = 0,
    val routesExisting: Int = 0,
    val discountsAdded: Int = 0,
    val discountsExisting: Int = 0,
    val settingsApplied: Boolean = false
) {
    fun toMessage(
        textProvider: BackupTextProvider = SpanishBackupTextProvider
    ): String = buildList {
        if (vehiclesAdded + vehiclesExisting > 0) {
            add(
                textProvider.text(
                    BackupTextKey.SUMMARY_VEHICLES,
                    vehiclesAdded,
                    vehiclesExisting
                )
            )
        }
        if (fuelsAdded + fuelsExisting > 0) {
            add(
                textProvider.text(
                    BackupTextKey.SUMMARY_FUELS,
                    fuelsAdded,
                    fuelsExisting
                )
            )
        }
        if (refuelsAdded > 0) {
            add(textProvider.text(BackupTextKey.SUMMARY_REFUELS, refuelsAdded))
        }
        if (stationsAdded + stationsExisting > 0) {
            add(
                textProvider.text(
                    BackupTextKey.SUMMARY_STATIONS,
                    stationsAdded,
                    stationsExisting
                )
            )
        }
        if (routesAdded + routesExisting > 0) {
            add(
                textProvider.text(
                    BackupTextKey.SUMMARY_ROUTES,
                    routesAdded,
                    routesExisting
                )
            )
        }
        if (discountsAdded + discountsExisting > 0) {
            add(
                textProvider.text(
                    BackupTextKey.SUMMARY_DISCOUNTS,
                    discountsAdded,
                    discountsExisting
                )
            )
        }
        if (settingsApplied) {
            add(textProvider.text(BackupTextKey.SUMMARY_SETTINGS))
        }
    }.joinToString("\n").ifBlank {
        textProvider.text(BackupTextKey.SUMMARY_EMPTY)
    }
}
