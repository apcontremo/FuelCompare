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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.fuelcompare.R
import com.fuelcompare.data.model.Discount
import com.fuelcompare.data.model.DiscountScope
import com.fuelcompare.data.model.Station
import com.fuelcompare.ui.discountScopeLabel
import com.fuelcompare.ui.parseLocalizedDouble
import com.fuelcompare.ui.theme.GlassCard
import java.util.Locale

// FC-004: pantalla de descuentos (alta, activación y borrado).
// FC-037: edición de un descuento existente reutilizando el diálogo de alta.
// FC-033: textos visibles y títulos de descuento localizados con recursos.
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
            Text(stringResource(R.string.discounts_title), style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.discounts_subtitle),
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(12.dp))

            if (discounts.isEmpty()) {
                Text(
                    stringResource(R.string.no_discounts),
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
            Icon(Icons.Default.Add, contentDescription = stringResource(R.string.add_discount))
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
internal fun discountTitle(
    discount: Discount,
    stationName: String?,
    fallbackDiscount: String = "Descuento",
    stationFallback: String = "Estación"
): String {
    val label = discount.label?.takeIf { it.isNotBlank() }
    if (label != null) return label
    return when (discount.scope) {
        DiscountScope.BRAND -> discount.brand?.takeIf { it.isNotBlank() } ?: fallbackDiscount
        DiscountScope.STATION -> {
            val name = stationName?.takeIf { it.isNotBlank() }
            val id = discount.stationId
            when {
                name != null && id != null -> "$name #$id"
                name != null -> name
                id != null -> "$stationFallback #$id"
                else -> fallbackDiscount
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
                        discountTitle(
                            discount,
                            stationName,
                            fallbackDiscount = stringResource(R.string.discount_default),
                            stationFallback = stringResource(R.string.station_default)
                        ),
                        style = MaterialTheme.typography.titleMedium
                    )
                    val subtitle = when (discount.scope) {
                        DiscountScope.BRAND -> stringResource(R.string.brand_subtitle, discount.brand ?: "—")
                        DiscountScope.STATION -> if (discount.label.isNullOrBlank()) {
                            null
                        } else {
                            stringResource(R.string.station_id, (discount.stationId ?: "—").toString())
                        }
                    }
                    if (subtitle != null) {
                        Text(subtitle, style = MaterialTheme.typography.bodySmall)
                    }
                    Spacer(Modifier.height(4.dp))
                    if (discount.linearPerLiter > 0) {
                        Text(
                            stringResource(
                                R.string.linear_prefix,
                                String.format(Locale.getDefault(), "%.0f", discount.linearPerLiter * 100)
                            ),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    if (discount.percent > 0) {
                        Text(
                            stringResource(
                                R.string.percent_prefix,
                                String.format(Locale.getDefault(), "%.1f", discount.percent * 100)
                            ),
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
                        Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.common_edit))
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.common_delete))
                    }
                }
            }
        }
    }
}

private fun parseNullableDouble(raw: String): Double? =
    parseLocalizedDouble(raw)?.takeIf { it > 0.0 }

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
        title = {
            Text(
                stringResource(
                    if (editing != null) R.string.edit_discount else R.string.add_discount
                )
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(stringResource(R.string.scope_label), style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = scope == DiscountScope.BRAND,
                        onClick = { scope = DiscountScope.BRAND },
                        label = { Text(discountScopeLabel(DiscountScope.BRAND)) }
                    )
                    FilterChip(
                        selected = scope == DiscountScope.STATION,
                        onClick = { scope = DiscountScope.STATION },
                        label = { Text(discountScopeLabel(DiscountScope.STATION)) }
                    )
                }
                if (scope == DiscountScope.BRAND) {
                    OutlinedTextField(
                        value = brand,
                        onValueChange = { brand = it },
                        label = { Text(stringResource(R.string.brand_example)) }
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
                        label = { Text(stringResource(R.string.search_station)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    val matchingStations = filterStationsByName(stations, stationQuery)
                    val selected = selectedStation
                    if (selected != null) {
                        Text(
                            stringResource(R.string.selected_station, selected.name),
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
                                stringResource(R.string.no_results),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        } else {
                            Text(
                                pluralStringResource(
                                    R.plurals.search_results_count,
                                    matchingStations.size,
                                    matchingStations.size
                                ),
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
                    label = { Text(stringResource(R.string.label_optional)) }
                )
                OutlinedTextField(
                    value = linearText,
                    onValueChange = { linearText = it },
                    label = { Text(stringResource(R.string.linear_discount)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                OutlinedTextField(
                    value = percentText,
                    onValueChange = { percentText = it },
                    label = { Text(stringResource(R.string.percent_discount)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                Text(
                    stringResource(R.string.at_least_one_discount),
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
            ) { Text(stringResource(R.string.common_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) }
        }
    )
}
