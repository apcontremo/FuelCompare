package com.fuelcompare.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.fuelcompare.R
import com.fuelcompare.data.model.Fuel
import com.fuelcompare.data.model.FuelType
import com.fuelcompare.data.model.Vehicle
import com.fuelcompare.ui.labelEs
import com.fuelcompare.ui.fuelTypeLabel

// FC-029: selector de combustible y combustibles disponibles por vehículo,
// compartidos entre "Hoy" y "Ruta" para usar la misma mecánica en ambas.
// FC-033: las etiquetas visibles del selector se localizan con recursos.

/**
 * FC-030: sin vehículos (o con un vehículo sin combustibles con consumo)
 * se muestran todas las estaciones y todos los precios, como en el modo
 * "Todos", en lugar de quedarse sin opciones y ocultar las gasolineras.
 */
// FC-030: sin vehículos ni combustible válido, la selección efectiva es Todos.
internal fun effectiveVehicleSelection(
    selection: VehicleSelection,
    vehicles: List<Vehicle>,
    fuels: List<Fuel>
): VehicleSelection {
    val activeVehicles = when (selection) {
        is VehicleSelection.Single -> vehicles.filter { it.id == selection.vehicleId }
        VehicleSelection.AllVehicles, VehicleSelection.AllPrices -> vehicles
    }
    val hasUsableFuel = activeVehicles.any { vehicle ->
        fuels.any { fuel ->
            fuel.vehicleId == vehicle.id &&
                (fuel.effectiveConsumption ?: 0.0) > 0.0
        }
    }
    return if (activeVehicles.isEmpty() || !hasUsableFuel) {
        VehicleSelection.AllPrices
    } else {
        selection
    }
}

/** Tipos de combustible distintos configurados para el vehículo (o todos si es null). */
internal fun fuelTypesForVehicle(fuels: List<Fuel>, vehicleId: Long?): List<FuelType> =
    fuels.filter { vehicleId == null || it.vehicleId == vehicleId }
        .map { it.type }
        .distinct()
        .sortedBy { it.labelEs() }

/** "Todos" + un chip por combustible disponible; selección única con null = todos. */
@Composable
internal fun FuelTypeSelector(
    selectedFuelType: FuelType?,
    availableFuelTypes: List<FuelType>,
    onSelect: (FuelType?) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxWidth()) {
        Text(
            stringResource(R.string.fuel_selector_title),
            style = MaterialTheme.typography.labelMedium
        )
        Spacer(Modifier.height(4.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            FilterChip(
                selected = selectedFuelType == null,
                onClick = { onSelect(null) },
                label = { Text(stringResource(R.string.common_all_m)) }
            )
            availableFuelTypes.forEach { fuelType ->
                FilterChip(
                    selected = selectedFuelType == fuelType,
                    onClick = { onSelect(fuelType) },
                    label = { Text(fuelTypeLabel(fuelType)) }
                )
            }
        }
    }
}
