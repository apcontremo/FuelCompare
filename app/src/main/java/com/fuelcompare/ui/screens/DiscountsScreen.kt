package com.fuelcompare.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.fuelcompare.data.model.Discount
import com.fuelcompare.data.model.DiscountScope
import com.fuelcompare.data.model.Station
import com.fuelcompare.ui.theme.GlassCard
import java.util.Locale

// FC-004: pantalla de descuentos (alta, activación y borrado).
// FC-037: edición de un descuento existente reutilizando el diálogo de alta.
@Composable
fun DiscountsScreen(
    padding: PaddingValues,
    viewModel: DiscountsViewModel = hiltViewModel()
) {
    val discounts by viewModel.discounts.collectAsState()
    val stations by viewModel.stations.collectAsState()
    val stationsById = remember(stations) { stations.associateBy { it.id } }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingDiscount by remember { mutableStateOf<Discount?>(null) }

    // FC-036: carga las estaciones para mostrar su nombre en el listado.
    LaunchedEffect(Unit) { viewModel.loadStations() }

    Box(Modifier.fillMaxSize().padding(padding)) {
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            Text("Descuentos", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(8.dp))
            Text(
                "Descuentos por marca o estación. Se aplican automáticamente al calcular el coste por km.",
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(12.dp))

            if (discounts.isEmpty()) {
                Text(
                    "No hay descuentos configurados.",
                    modifier = Modifier.padding(top = 16.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(discounts, key = { it.id }) { discount ->
                        DiscountCard(
                            discount = discount,
                            stationName = discount.stationId?.let { stationsById[it]?.name },
                            onToggle = { viewModel.toggleActive(discount) },
                            onEdit = {
                                editingDiscount = discount
                                showAddDialog = true
                            },
                            onDelete = { viewModel.deleteDiscount(discount) }
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                editingDiscount = null
                showAddDialog = true
            },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = "Añadir descuento")
        }
    }

    if (showAddDialog) {
        DiscountEditorDialog(
            editing = editingDiscount,
            initialStation = editingDiscount?.stationId?.let { stationsById[it] },
            stations = stations,
            onLoadStations = { viewModel.loadStations() },
            onDismiss = {
                showAddDialog = false
                editingDiscount = null
            },
            onConfirm = { scope, brand, stationId, label, linear, percent ->
                viewModel.saveDiscount(
                    scope, brand, stationId, label, linear, percent,
                    id = editingDiscount?.id ?: 0L,
                    active = editingDiscount?.active ?: true
                )
                showAddDialog = false
                editingDiscount = null
            }
        )
    }
}

// FC-036: título del descuento en el listado. Si no hay etiqueta, para una
// estación se usa el nombre de la estación seguido de su id (sin población,
// para no repetir "Repsol Madrid" entre decenas de gasolineras).
internal fun discountTitle(discount: Discount, stationName: String?): String {
    val label = discount.label?.takeIf { it.isNotBlank() }
    if (label != null) return label
    return when (discount.scope) {
        DiscountScope.BRAND -> discount.brand?.takeIf { it.isNotBlank() } ?: "Descuento"
        DiscountScope.STATION -> {
            val name = stationName?.takeIf { it.isNotBlank() }
            val id = discount.stationId
            when {
                name != null && id != null -> "$name #$id"
                name != null -> name
                id != null -> "Estación #$id"
                else -> "Descuento"
            }
        }
    }
}

@Composable
private fun DiscountCard(
    discount: Discount,
    stationName: String?,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    GlassCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        discountTitle(discount, stationName),
                        style = MaterialTheme.typography.titleMedium
                    )
                    val subtitle = when (discount.scope) {
                        DiscountScope.BRAND -> "Marca: ${discount.brand ?: "—"}"
                        DiscountScope.STATION -> if (discount.label.isNullOrBlank()) {
                            null
                        } else {
                            "Estación #${discount.stationId ?: "—"}"
                        }
                    }
                    if (subtitle != null) {
                        Text(subtitle, style = MaterialTheme.typography.bodySmall)
                    }
                    Spacer(Modifier.height(4.dp))
                    if (discount.linearPerLiter > 0) {
                        Text(
                            "Lineal: ${String.format(Locale.US, "%.0f", discount.linearPerLiter * 100)} cts/L",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    if (discount.percent > 0) {
                        Text(
                            "Porcentual: ${String.format(Locale.US, "%.1f", discount.percent * 100)} %",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Switch(checked = discount.active, onCheckedChange = { onToggle() })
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
}

private fun parseNullableDouble(raw: String): Double? =
    raw.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it > 0.0 }

@Composable
private fun DiscountEditorDialog(
    editing: Discount?,
    initialStation: Station?,
    stations: List<Station>,
    onLoadStations: () -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (DiscountScope, String?, Long?, String?, Double, Double) -> Unit
) {
    var scope by remember(editing) { mutableStateOf(editing?.scope ?: DiscountScope.BRAND) }
    var brand by remember(editing) { mutableStateOf(editing?.brand.orEmpty()) }
    var stationQuery by remember(editing) { mutableStateOf(initialStation?.name.orEmpty()) }
    var selectedStation by remember(editing) { mutableStateOf(initialStation) }
    var label by remember(editing) { mutableStateOf(editing?.label.orEmpty()) }
    var linearText by remember(editing) {
        mutableStateOf(formatDiscountInput(editing?.linearPerLiter?.times(100.0)))
    }
    var percentText by remember(editing) {
        mutableStateOf(formatDiscountInput(editing?.percent?.times(100.0)))
    }

    LaunchedEffect(Unit) { onLoadStations() }

    // FC-037: si las estaciones llegan después de abrir la edición, selecciona
    // la estación guardada para no perder el descuento de estación.
    LaunchedEffect(stations, editing) {
        if (selectedStation == null && editing?.scope == DiscountScope.STATION) {
            val station = editing.stationId?.let { id -> stations.firstOrNull { it.id == id } }
            if (station != null) {
                selectedStation = station
                if (stationQuery.isBlank()) stationQuery = station.name
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (editing != null) "Editar descuento" else "Añadir descuento") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Ámbito", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = scope == DiscountScope.BRAND,
                        onClick = { scope = DiscountScope.BRAND },
                        label = { Text("Marca") }
                    )
                    FilterChip(
                        selected = scope == DiscountScope.STATION,
                        onClick = { scope = DiscountScope.STATION },
                        label = { Text("Estación") }
                    )
                }
                if (scope == DiscountScope.BRAND) {
                    OutlinedTextField(
                        value = brand,
                        onValueChange = { brand = it },
                        label = { Text("Marca (ej. Repsol, Carrefour)") }
                    )
                } else {
                    // FC-036: buscador de estaciones (nombre/marca/población/dirección)
                    // en lugar de escribir a mano el id de la estación.
                    OutlinedTextField(
                        value = stationQuery,
                        onValueChange = {
                            stationQuery = it
                            selectedStation = null
                        },
                        label = { Text("Buscar estación de servicio") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    val matchingStations = filterStationsByName(stations, stationQuery)
                    val selected = selectedStation
                    if (selected != null) {
                        Text(
                            "Estación seleccionada: ${selected.name}",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                        val details = listOfNotNull(selected.brand, selected.town, selected.address)
                            .filter { it.isNotBlank() }
                            .joinToString(" · ")
                        if (details.isNotBlank()) {
                            Text(
                                details,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    } else if (stationQuery.isNotBlank()) {
                        if (matchingStations.isEmpty()) {
                            Text(
                                "Sin resultados",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        } else {
                            Text(
                                "Resultados (${matchingStations.size})",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                            Column(Modifier.fillMaxWidth()) {
                                matchingStations.take(5).forEach { station ->
                                    Column(
                                        Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                selectedStation = station
                                                stationQuery = station.name
                                            }
                                            .padding(vertical = 4.dp)
                                    ) {
                                        Text(
                                            station.name,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        val details = listOfNotNull(
                                            station.brand,
                                            station.town,
                                            station.address
                                        )
                                            .filter { it.isNotBlank() }
                                            .joinToString(" · ")
                                        if (details.isNotBlank()) {
                                            Text(
                                                details,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Etiqueta (opcional)") }
                )
                OutlinedTextField(
                    value = linearText,
                    onValueChange = { linearText = it },
                    label = { Text("Descuento lineal (cts/L)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                OutlinedTextField(
                    value = percentText,
                    onValueChange = { percentText = it },
                    label = { Text("Descuento porcentual (%)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                Text(
                    "Al menos uno de los dos descuentos debe ser mayor que 0.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        confirmButton = {
            val linearCents = parseNullableDouble(linearText) ?: 0.0
            val linearEuros = linearCents / 100.0
            val percent = (parseNullableDouble(percentText) ?: 0.0) / 100.0
            TextButton(
                enabled = canSaveDiscount(scope, selectedStation?.id, linearCents, percent),
                onClick = {
                    onConfirm(
                        scope,
                        brand.takeIf { scope == DiscountScope.BRAND },
                        discountStationId(scope, selectedStation?.id),
                        label,
                        linearEuros,
                        percent
                    )
                }
            ) { Text("Guardar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
