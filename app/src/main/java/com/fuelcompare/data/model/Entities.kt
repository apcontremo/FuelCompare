package com.fuelcompare.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Tipos de combustible soportados. OTHER permite cualquier caso especial. */
enum class FuelType {
    GASOLINE_95, GASOLINE_98, DIESEL_A, DIESEL_B, GLP, GNC, HYDROGEN, ELECTRIC, OTHER
}

/** Origen del consumo que se está usando para los cálculos. */
enum class ConsumptionSource { REFERENCE, MANUAL, CALCULATED }

/** Un descuento puede aplicarse a toda una marca o a una estación concreta. */
enum class DiscountScope { BRAND, STATION }

@Entity(tableName = "vehicles")
data class Vehicle(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val brand: String = "",
    val model: String = "",
    val year: Int? = null,
    val engine: String? = null,
    val notes: String? = null,
    /** Solo puede haber un vehículo favorito; se preselecciona al entrar en la app. */
    val isFavorite: Boolean = false
)

@Entity(
    tableName = "fuels",
    foreignKeys = [
        ForeignKey(
            entity = Vehicle::class,
            parentColumns = ["id"],
            childColumns = ["vehicleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("vehicleId")]
)
data class Fuel(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val vehicleId: Long,
    val name: String,
    val type: FuelType = FuelType.OTHER,
    /** Consumo obtenido de la fuente de referencia online (IDAE WLTP): L/100 km o kWh/100 km según tipo (FC-031). */
    val referenceConsumption: Double? = null,
    /** Consumo fijado manualmente por el usuario: L/100 km o kWh/100 km según tipo (FC-031). */
    val manualConsumption: Double? = null,
    /** Consumo calculado a partir de repostajes: L/100 km o kWh/100 km según tipo (FC-031). */
    val calculatedConsumption: Double? = null,
    val activeSource: ConsumptionSource = ConsumptionSource.REFERENCE,
    /** Capacidad de depósito o batería: L o kWh según tipo (FC-031). */
    val tankCapacityLiters: Double? = null,
    /** Rango de consumos y nº de usuarios de la fuente de referencia. */
    val referenceMin: Double? = null,
    val referenceMax: Double? = null,
    val referenceUsers: Int? = null
) {
    /** Consumo que debe usarse en los cálculos. Null si la fuente activa no tiene dato. */
    val activeConsumption: Double?
        get() = when (activeSource) {
            ConsumptionSource.REFERENCE -> referenceConsumption
            ConsumptionSource.MANUAL -> manualConsumption
            ConsumptionSource.CALCULATED -> calculatedConsumption
        }

    /** Fallback ordenado: fuente activa -> manual -> referencia -> calculado. */
    val effectiveConsumption: Double?
        get() = activeConsumption ?: manualConsumption ?: referenceConsumption ?: calculatedConsumption
}

@Entity(
    tableName = "refuels",
    foreignKeys = [
        ForeignKey(
            entity = Fuel::class,
            parentColumns = ["id"],
            childColumns = ["fuelId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("fuelId")]
)
data class Refuel(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fuelId: Long,
    /** Epoch millis. */
    val date: Long,
    /** Energía repostada: litros o kWh según el combustible (FC-031). */
    val liters: Double,
    val amountEuros: Double? = null,
    /** Kilómetros recorridos desde el repostaje anterior. */
    val kilometers: Double,
    val notes: String? = null
) {
    /** Consumo de este repostaje en L/100 km o kWh/100 km según el combustible (FC-031). */
    val consumption: Double?
        get() = if (kilometers > 0.0) liters / kilometers * 100.0 else null
}

@Entity(
    tableName = "stations",
    indices = [Index(value = ["ministryId"], unique = true), Index("brand")]
)
data class Station(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Identificador del nodo/way de OpenStreetMap. */
    val osmId: Long? = null,
    val name: String,
    val brand: String? = null,
    val latitude: Double,
    val longitude: Double,
    /** IDEESS del Ministerio de Industria, si se ha cruzado con su base de datos. */
    val ministryId: String? = null,
    /** false => precios manuales / sin correspondencia oficial. */
    val verified: Boolean = false,
    val isFavorite: Boolean = false,
    val address: String? = null,
    val town: String? = null,
    val province: String? = null,
    val lastSyncedAt: Long? = null
)

@Entity(
    tableName = "station_prices",
    foreignKeys = [
        ForeignKey(
            entity = Station::class,
            parentColumns = ["id"],
            childColumns = ["stationId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["stationId", "fuelType"], unique = true)]
)
data class StationPrice(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val stationId: Long,
    val fuelType: FuelType,
    /** Precio por unidad de energía: €/L o €/kWh según fuelType (FC-031). */
    val pricePerLiter: Double,
    val isManual: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "discounts",
    foreignKeys = [
        ForeignKey(
            entity = Station::class,
            parentColumns = ["id"],
            childColumns = ["stationId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("brand"), Index("stationId")]
)
data class Discount(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val scope: DiscountScope,
    /** Marca a la que aplica cuando scope == BRAND (ej. "Repsol"). */
    val brand: String? = null,
    /** Estación concreta cuando scope == STATION. */
    val stationId: Long? = null,
    val label: String? = null,
    /** Descuento lineal en € por unidad de energía (€/L o €/kWh según el combustible; FC-031). */
    val linearPerLiter: Double = 0.0,
    /** Descuento porcentual en tanto por uno (0.10 = 10 %). */
    val percent: Double = 0.0,
    val active: Boolean = true
)

/** Configuración ligera clave-valor (radio de búsqueda, ajustes futuros...). */
@Entity(tableName = "app_settings")
data class AppSetting(
    @PrimaryKey val key: String,
    val value: String
)

/**
 * FC-025: ruta guardada como favorita para cargarla rápidamente desde Ruta
 * sin volver a escribir origen, destino y punto intermedio.
 */
@Entity(tableName = "favorite_routes")
data class FavoriteRoute(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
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
    val selectedVehicleId: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)
