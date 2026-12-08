package com.fuelcompare.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import kotlin.OptIn
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.fuelcompare.data.model.Vehicle
import com.fuelcompare.data.remote.ConsumptionReference

@Composable
private fun consumption(l100: Double): String =
    String.format("%.1f L/100 km", l100)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReferencePicker(
    results: List<ConsumptionReference>,
    query: String,
    onSelect: (ConsumptionReference) -> Unit,
    onDismiss: () -> Unit
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {},
        title = { Text("Seleccionar vehículo de referencia") },
        text = {
            Column(
                Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    "Resultados para '$query'",
                    style = MaterialTheme.typography.labelSmall
                )
                if (results.isEmpty()) {
                    Text(
                        "No se encontraron resultados para '$query'",
                        style = MaterialTheme.typography.bodySmall
                    )
                } else {
                    results.take(10).forEach { ref ->
                        val consumptionText = ref.averageL100?.let { consumption(it) } ?: "—"
                        TextButton(
                            onClick = { onSelect(ref) }
                        ) {
                            Text(
                                "${ref.vehicleLabel} · $consumptionText",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VehicleEditorDialog(
    isEditing: Boolean,
    name: String,
    brand: String,
    model: String,
    year: String,
    onNameChange: (String) -> Unit,
    onBrandChange: (String) -> Unit,
    onModelChange: (String) -> Unit,
    onYearChange: (String) -> Unit,
    onSearchReference: () -> Unit,
    onConfirm: (String, String, String, Int?) -> Unit,
    onDismiss: () -> Unit
) {
    val query = "$brand $model".trim()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEditing) "Editar vehículo" else "Añadir vehículo") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { onNameChange(it) },
                    label = { Text("Nombre*") },
                )
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = brand,
                        onValueChange = { onBrandChange(it) },
                        label = { Text("Marca") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = model,
                        onValueChange = { onModelChange(it) },
                        label = { Text("Modelo") },
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = onSearchReference,
                        enabled = brand.isNotBlank() && model.isNotBlank()
                    ) {
                        Text("Buscar referencia")
                    }
                }
                OutlinedTextField(
                    value = year,
                    onValueChange = { input -> onYearChange(input.filter(Char::isDigit).take(4)) },
                    label = { Text("Año") },
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = { onConfirm(name, brand, model, year.toIntOrNull()) }
            ) { Text(if (isEditing) "Guardar" else "Añadir") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun VehicleRow(
    vehicle: Vehicle,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen),
    ) {
        Row(
            Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                Modifier.weight(1f).padding(end = 8.dp)
            ) {
                Text(vehicle.name, style = MaterialTheme.typography.titleMedium)
                val subtitle = listOfNotNull(
                    vehicle.brand.takeIf { it.isNotBlank() },
                    vehicle.model.takeIf { it.isNotBlank() },
                    vehicle.year?.toString()
                ).joinToString(" ")
                if (subtitle.isNotBlank()) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall)
                }
                if (vehicle.isFavorite) {
                    Text(
                        "Favorito",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (vehicle.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                        contentDescription = if (vehicle.isFavorite) {
                            "Quitar de favorito"
                        } else {
                            "Marcar como favorito"
                        },
                        tint = if (vehicle.isFavorite) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = "Editar")
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Eliminar")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ConfirmDeleteDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm()
                }
            ) { Text("Eliminar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
// FC-010: marcar un coche como favorito desde la lista.
fun VehiclesScreen(
    padding: PaddingValues,
    onOpenVehicle: (Long) -> Unit,
    viewModel: VehiclesViewModel = hiltViewModel()
) {
    val vehicles by viewModel.vehicles.collectAsState()
    val referenceResults by viewModel.referenceResults.collectAsState()

    var showVehicleDialog by remember { mutableStateOf(false) }
    var showReferencePicker by remember { mutableStateOf(false) }
    var editingVehicle by remember { mutableStateOf<Vehicle?>(null) }
    var deleteVehicle by remember { mutableStateOf<Vehicle?>(null) }
    var referenceQuery by remember { mutableStateOf("") }

    // Campos del vehículo al crear/editar
    var vName by remember { mutableStateOf("") }
    var vBrand by remember { mutableStateOf("") }
    var vModel by remember { mutableStateOf("") }
    var vYear by remember { mutableStateOf("") }
    var vReference by remember { mutableStateOf<ConsumptionReference?>(null) }

    Box(Modifier.fillMaxSize().padding(padding)) {
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            Text("Vehículos", style = MaterialTheme.typography.headlineSmall)
            if (vehicles.isEmpty()) {
                Text(
                    "Todavía no has añadido ningún vehículo.",
                    modifier = Modifier.padding(top = 16.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(vehicles, key = { it.id }) { vehicle ->
                        VehicleRow(
                            vehicle = vehicle,
                            onOpen = { onOpenVehicle(vehicle.id) },
                            onEdit = { editingVehicle = vehicle },
                            onDelete = { deleteVehicle = vehicle },
                            onToggleFavorite = { viewModel.toggleFavoriteVehicle(vehicle) },
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                vName = ""; vBrand = ""; vModel = ""; vYear = ""; vReference = null
                showVehicleDialog = true
            },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = "Añadir vehículo")
        }
    }

    // Diálogo de selección de referencia (tiene prioridad sobre el de vehículo)
    if (showReferencePicker) {
        ReferencePicker(
            results = referenceResults,
            query = referenceQuery,
            onSelect = { ref ->
                vName = ref.vehicleLabel
                val spaceIdx = ref.vehicleLabel.indexOf(' ')
                vBrand = if (spaceIdx > 0) ref.vehicleLabel.substring(0, spaceIdx) else ""
                vModel = if (spaceIdx >= 0 && spaceIdx < ref.vehicleLabel.lastIndex) ref.vehicleLabel.substring(spaceIdx + 1) else ""
                vReference = ref
                showReferencePicker = false
                showVehicleDialog = true
            },
            onDismiss = {
                showReferencePicker = false
                showVehicleDialog = true
            }
        )
    }

    // Diálogo de alta/edición de vehículo
    if (showVehicleDialog) {
        val vehicleToEdit = editingVehicle
        val isEditing = vehicleToEdit != null

        // Inicializar campos si se está editando
        var init by remember { mutableStateOf(false) }
        if (!init && vehicleToEdit != null) {
            vName = vehicleToEdit.name
            vBrand = vehicleToEdit.brand ?: ""
            vModel = vehicleToEdit.model ?: ""
            vYear = vehicleToEdit.year?.toString() ?: ""
            init = true
        }
        // Si se crea nuevo, reiniciar init para permitir rellenar desde referencia
        if (vehicleToEdit == null) {
            init = false
        }

        val query = "$vBrand $vModel".trim()

        VehicleEditorDialog(
            isEditing = isEditing,
            name = vName,
            brand = vBrand,
            model = vModel,
            year = vYear,
            onNameChange = { vName = it },
            onBrandChange = { vBrand = it },
            onModelChange = { vModel = it },
            onYearChange = { vYear = it },
            onSearchReference = {
                referenceQuery = query
                showVehicleDialog = false
                showReferencePicker = true
                viewModel.searchReference(query)
            },
            onConfirm = { name, brand, model, year ->
                if (isEditing) {
                    viewModel.updateVehicle(
                        vehicleToEdit!!.copy(name = name.trim(), brand = brand.trim(), model = model.trim(), year = year)
                    )
                } else {
                    viewModel.addVehicle(name, brand, model, year, vReference)
                }
                showVehicleDialog = false
                editingVehicle = null
                init = false
                vReference = null
            },
            onDismiss = {
                showVehicleDialog = false
                editingVehicle = null
                init = false
                vReference = null
            }
        )
    }

    deleteVehicle?.let { vehicle ->
        ConfirmDeleteDialog(
            title = "Eliminar vehículo",
            message = "¿Eliminar \"${vehicle.name}\" y todos sus combustibles y repostajes?",
            onConfirm = {
                viewModel.deleteVehicle(vehicle)
                deleteVehicle = null
            },
            onDismiss = { deleteVehicle = null }
        )
    }
}
