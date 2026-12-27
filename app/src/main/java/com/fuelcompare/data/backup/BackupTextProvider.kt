package com.fuelcompare.data.backup

import android.content.Context
import androidx.annotation.StringRes
import com.fuelcompare.R
import java.util.Locale

// FC-033: claves de texto de copia de seguridad; los defaults españoles
// mantienen intactos los tests JVM y la API pública del codec.
enum class BackupTextKey(
    @StringRes val resId: Int,
    val spanishTemplate: String
) {
    FILE_EMPTY(R.string.backup_file_empty, "El archivo está vacío."),
    INVALID_JSON(R.string.backup_invalid_json, "El archivo no contiene JSON válido."),
    UNEXPECTED_FORMAT(R.string.backup_unexpected_format, "La copia no tiene el formato esperado de FuelCompare."),
    NOT_FUELCOMPARE(R.string.backup_not_fuelcompare, "El archivo no es una copia de FuelCompare."),
    INVALID_VERSION(R.string.backup_invalid_version, "La copia no indica una versión válida."),
    UNSUPPORTED_VERSION(R.string.backup_unsupported_version, "Versión de copia no soportada: %1\$d. Esta app admite la versión %2\$d."),
    INVALID_DATA_FORMAT(R.string.backup_invalid_data_format, "El archivo contiene datos con un formato no válido."),
    NO_DATA(R.string.backup_no_data, "La copia no contiene datos."),
    VEHICLE_LABEL(R.string.backup_vehicle_label, "Vehículo %1\$d"),
    MISSING_NAME(R.string.backup_missing_name, "%1\$s: falta el nombre."),
    INVALID_YEAR(R.string.backup_invalid_year, "%1\$s: año no válido."),
    FUEL_LABEL(R.string.backup_fuel_label, "%1\$s, combustible %2\$d"),
    INVALID_FUEL_TYPE(R.string.backup_invalid_fuel_type, "%1\$s: tipo de combustible no válido (%2\$s)."),
    EMPTY_VALUE(R.string.backup_empty_value, "vacío"),
    INVALID_SOURCE(R.string.backup_invalid_source, "%1\$s: fuente de consumo no válida (%2\$s)."),
    REFERENCE_CONSUMPTION_LABEL(R.string.backup_reference_consumption_label, "%1\$s: consumo de referencia"),
    MANUAL_CONSUMPTION_LABEL(R.string.backup_manual_consumption_label, "%1\$s: consumo manual"),
    CALCULATED_CONSUMPTION_LABEL(R.string.backup_calculated_consumption_label, "%1\$s: consumo calculado"),
    TANK_CAPACITY_LABEL(R.string.backup_tank_capacity_label, "%1\$s: capacidad del depósito"),
    MIN_CONSUMPTION_LABEL(R.string.backup_min_consumption_label, "%1\$s: consumo mínimo"),
    MAX_CONSUMPTION_LABEL(R.string.backup_max_consumption_label, "%1\$s: consumo máximo"),
    INVALID_VALUE(R.string.backup_invalid_value, "%1\$s no válido."),
    INVALID_REFERENCE_USERS(R.string.backup_invalid_reference_users, "%1\$s: número de usuarios no válido."),
    REFUEL_LABEL(R.string.backup_refuel_label, "%1\$s, repostaje %2\$d"),
    INVALID_DATE(R.string.backup_invalid_date, "%1\$s: fecha no válida."),
    LITERS_POSITIVE(R.string.backup_liters_positive, "%1\$s: los litros deben ser mayores que 0."),
    INVALID_KILOMETERS(R.string.backup_invalid_kilometers, "%1\$s: los kilómetros no son válidos."),
    INVALID_AMOUNT(R.string.backup_invalid_amount, "%1\$s: el importe no es válido."),
    MULTIPLE_FAVORITES(R.string.backup_multiple_favorites, "La copia tiene más de un vehículo favorito."),
    STATION_LABEL(R.string.backup_station_label, "Estación %1\$d"),
    INVALID_LATITUDE(R.string.backup_invalid_latitude, "%1\$s: latitud no válida."),
    INVALID_LONGITUDE(R.string.backup_invalid_longitude, "%1\$s: longitud no válida."),
    INVALID_SYNC_DATE(R.string.backup_invalid_sync_date, "%1\$s: fecha de sincronización no válida."),
    ROUTE_LABEL(R.string.backup_route_label, "Ruta favorita %1\$d"),
    MISSING_ORIGIN(R.string.backup_missing_origin, "%1\$s: falta el origen."),
    MISSING_DESTINATION(R.string.backup_missing_destination, "%1\$s: falta el destino."),
    ORIGIN_COORDINATES_LABEL(R.string.backup_origin_coordinates_label, "%1\$s: coordenadas de origen"),
    DESTINATION_COORDINATES_LABEL(R.string.backup_destination_coordinates_label, "%1\$s: coordenadas de destino"),
    WAYPOINT_COORDINATES_LABEL(R.string.backup_waypoint_coordinates_label, "%1\$s: coordenadas de parada"),
    INCOMPLETE_COORDINATES(R.string.backup_incomplete_coordinates, "%1\$s incompletas."),
    INVALID_CORRIDOR(R.string.backup_invalid_corridor, "%1\$s: el corredor debe ser mayor que 0."),
    MISSING_VEHICLE(R.string.backup_missing_vehicle, "%1\$s: el vehículo asociado no existe."),
    INVALID_CREATED_DATE(R.string.backup_invalid_created_date, "%1\$s: fecha de creación no válida."),
    DISCOUNT_LABEL(R.string.backup_discount_label, "Descuento %1\$d"),
    INVALID_SCOPE(R.string.backup_invalid_scope, "%1\$s: ámbito no válido (%2\$s)."),
    MISSING_BRAND(R.string.backup_missing_brand, "%1\$s: falta la marca."),
    MISSING_STATION_REF(R.string.backup_missing_station_ref, "%1\$s: la estación referenciada no existe."),
    INVALID_LINEAR(R.string.backup_invalid_linear, "%1\$s: descuento lineal no válido."),
    INVALID_PERCENT(R.string.backup_invalid_percent, "%1\$s: descuento porcentual no válido."),
    INVALID_SETTING_RADIUS(R.string.backup_invalid_setting_radius, "Ajustes: radio no válido (%1\$d). Valores admitidos: %2\$s."),
    INVALID_SETTING_CORRIDOR(R.string.backup_invalid_setting_corridor, "Ajustes: corredor no válido (%1\$d). Valores admitidos: %2\$s."),
    ORIGIN(R.string.backup_origin, "Origen"),
    DESTINATION(R.string.backup_destination, "Destino"),
    SUMMARY_VEHICLES(R.string.backup_summary_vehicles, "Vehículos: %1\$d nuevos, %2\$d ya existían"),
    SUMMARY_FUELS(R.string.backup_summary_fuels, "Combustibles: %1\$d nuevos, %2\$d ya existían"),
    SUMMARY_REFUELS(R.string.backup_summary_refuels, "Repostajes: %1\$d nuevos"),
    SUMMARY_STATIONS(R.string.backup_summary_stations, "Estaciones: %1\$d nuevas, %2\$d ya existían"),
    SUMMARY_ROUTES(R.string.backup_summary_routes, "Rutas favoritas: %1\$d nuevas, %2\$d ya existían"),
    SUMMARY_DISCOUNTS(R.string.backup_summary_discounts, "Descuentos: %1\$d nuevos, %2\$d ya existían"),
    SUMMARY_SETTINGS(R.string.backup_summary_settings, "Ajustes: radio y corredor aplicados"),
    SUMMARY_EMPTY(R.string.backup_summary_empty, "La copia no contiene datos que importar.")
}

interface BackupTextProvider {
    fun text(key: BackupTextKey, vararg args: Any): String
}

object SpanishBackupTextProvider : BackupTextProvider {
    override fun text(key: BackupTextKey, vararg args: Any): String =
        if (args.isEmpty()) {
            key.spanishTemplate
        } else {
            String.format(Locale.ROOT, key.spanishTemplate, *args)
        }
}

class AndroidBackupTextProvider(private val context: Context) : BackupTextProvider {
    override fun text(key: BackupTextKey, vararg args: Any): String =
        context.getString(key.resId, *args)
}
