package com.fuelcompare.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fuelcompare.data.model.Vehicle

// FC-029: modo de selección de vehículo compartido entre "Hoy" y "Ruta".
sealed class VehicleSelection {
    object AllVehicles : VehicleSelection()   // "Mis coches" → todos los coches y sus combustibles
    object AllPrices : VehicleSelection()     // "Todos" → todas las estaciones y precios sin filtrar
    data class Single(val vehicleId: Long) : VehicleSelection() // un coche concreto
}

/** Id del vehículo cuando la selección es un coche concreto; null en los modos globales. */
internal val VehicleSelection.singleVehicleId: Long?
    get() = (this as? VehicleSelection.Single)?.vehicleId

/**
 * Selector de vehículo para el cálculo, compartido por "Hoy" y "Ruta":
 * chips "Mis coches"/"Todos" y desplegable para elegir un coche concreto.
 */
@Composable
internal fun VehicleSelector(
    vehicles: List<Vehicle>,
    selection: VehicleSelection,
    onSelect: (VehicleSelection) -> Unit,
    modifier: Modifier = Modifier,
    onOpenVehicles: () -> Unit = {}
) {
    var showVehiclePicker by remember { mutableStateOf(false) }
    val selectedVehicleId = selection.singleVehicleId
    val selectedVehicle = vehicles.firstOrNull { it.id == selectedVehicleId }

    Column(modifier.fillMaxWidth()) {
        Text(
            "Vehículo para el cálculo",
            style = MaterialTheme.typography.labelMedium
        )
        Spacer(Modifier.height(4.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            FilterChip(
                selected = selection == VehicleSelection.AllVehicles,
                onClick = { onSelect(VehicleSelection.AllVehicles) },
                label = { Text("Mis coches") }
            )
            FilterChip(
                selected = selection == VehicleSelection.AllPrices,
                onClick = { onSelect(VehicleSelection.AllPrices) },
                label = { Text("Todos") }
            )
        }
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = { showVehiclePicker = true },
            enabled = vehicles.isNotEmpty(),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    selectedVehicle?.name ?: "Coche específico",
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (selectedVehicle?.isFavorite == true) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = "Favorito"
                    )
                }
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = "Desplegar"
                )
            }
        }
        if (showVehiclePicker && vehicles.isNotEmpty()) {
            VehiclePicker(
                vehicles = vehicles,
                selectedId = selectedVehicleId,
                onSelect = { id ->
                    onSelect(VehicleSelection.Single(id))
                    showVehiclePicker = false
                }
            )
        } else if (showVehiclePicker && vehicles.isEmpty()) {
            Text(
                "Añade un vehículo primero",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(
                onClick = {
                    showVehiclePicker = false
                    onOpenVehicles()
                }
            ) {
                Text("Ir a vehículos")
            }
        }
    }
}

@Composable
private fun VehiclePicker(
    vehicles: List<Vehicle>,
    selectedId: Long?,
    onSelect: (Long) -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            "Selecciona un coche",
            style = MaterialTheme.typography.labelSmall
        )
        vehicles.forEach { vehicle ->
            val isSelected = vehicle.id == selectedId
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(onClick = { onSelect(vehicle.id) }),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isSelected) {
                    Icon(Icons.Default.Check, contentDescription = null)
                }
                Spacer(Modifier.width(4.dp))
                // FC-019: el nombre ya suele incluir la marca; muestra marca/año solo si aportan.
                val vehicleLabel = buildString {
                    append(vehicle.name)
                    if (vehicle.brand.isNotBlank() && !vehicle.name.contains(vehicle.brand, ignoreCase = true)) {
                        append(" · ${vehicle.brand}")
                    }
                    vehicle.year?.let { y ->
                        if (!vehicle.name.contains(y.toString())) append(" · $y")
                    }
                }
                Text(
                    vehicleLabel,
                    style = MaterialTheme.typography.bodyMedium
                )
                if (vehicle.isFavorite) {
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        Icons.Default.Star,
                        contentDescription = "Favorito",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
