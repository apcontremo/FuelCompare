package com.fuelcompare.ui.screens

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.hilt.navigation.compose.hiltViewModel
import com.fuelcompare.R
import com.fuelcompare.data.remote.ConsumptionReference
import com.fuelcompare.data.remote.displayLabel
import com.fuelcompare.data.model.ConsumptionSource
import com.fuelcompare.data.model.Fuel
import com.fuelcompare.data.model.FuelType
import com.fuelcompare.data.model.Refuel
import com.fuelcompare.ui.consumption
import com.fuelcompare.ui.consumptionSourceLabel
import com.fuelcompare.ui.consumptionUnit
import com.fuelcompare.ui.dateLabel
import com.fuelcompare.ui.displayFuelName
import com.fuelcompare.ui.energy
import com.fuelcompare.ui.energyUnit
import com.fuelcompare.ui.formatLocalizedNumber
import com.fuelcompare.ui.fuelTypeLabel
import com.fuelcompare.ui.localizedDatePattern
import com.fuelcompare.ui.parseDateLabel
import com.fuelcompare.ui.parseLocalizedDouble
import com.fuelcompare.ui.theme.GlassCard
import java.util.Calendar

// FC-033: formularios, fechas, unidades y textos de detalle localizados.
@Composable
fun VehicleDetailScreen(
    padding: PaddingValues,
    onBack: () -> Unit,
    viewModel: VehicleDetailViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val referenceResults by viewModel.referenceResults.collectAsState()
    val referenceLoading by viewModel.referenceLoading.collectAsState()
    val referenceError by viewModel.referenceError.collectAsState()
    var showAddFuel by remember { mutableStateOf(false) }
    var refuelForFuel by remember { mutableStateOf<Fuel?>(null) }
    var manualForFuel by remember { mutableStateOf<Fuel?>(null) }
    var confirmDeleteFuel by remember { mutableStateOf<Fuel?>(null) }

    Box(Modifier.fillMaxSize().padding(padding)) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, contentDescription = stringResource(R.string.back))
                }
                Column {
                    Text(
                        state.vehicle?.name ?: stringResource(R.string.vehicle_default),
                        style = MaterialTheme.typography.titleLarge
                    )
                    state.vehicle?.let { vehicle ->
                        val subtitle = listOfNotNull(
                            vehicle.brand.takeIf { it.isNotBlank() },
                            vehicle.model.takeIf { it.isNotBlank() },
                            vehicle.year?.toString()
                        ).joinToString(" ")
                        if (subtitle.isNotBlank()) {
                            Text(subtitle, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            if (!state.loading && state.fuels.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.no_fuels))
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.fuels, key = { it.id }) { fuel ->
                        FuelCard(
                            fuel = fuel,
                            refuels = state.refuelsByFuel[fuel.id].orEmpty(),
                            onSetSource = { viewModel.setSource(fuel, it) },
                            onRestoreReference = { viewModel.restoreReference(fuel) },
                            onEditManual = { manualForFuel = fuel },
                            onAddRefuel = { refuelForFuel = fuel },
                            onDeleteRefuel = viewModel::deleteRefuel,
                            onDeleteFuel = { confirmDeleteFuel = fuel }
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showAddFuel = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = stringResource(R.string.add_fuel))
        }
    }

    if (showAddFuel) {
        AddFuelDialog(
            onDismiss = { showAddFuel = false },
            onConfirm = { type, reference, manual, tank, selectedReference ->
                viewModel.addFuel(
                    "",
                    type,
                    reference,
                    manual,
                    tank,
                    referenceMin = selectedReference?.minConsumption,
                    referenceMax = selectedReference?.maxConsumption,
                    referenceUsers = selectedReference?.users
                )
                showAddFuel = false
            },
            vehicle = state.vehicle,
            referenceResults = referenceResults,
            referenceLoading = referenceLoading,
            referenceError = referenceError,
            onSearchReference = { query ->
                viewModel.searchReference(query)
            }
        )
    }

    refuelForFuel?.let { fuel ->
        AddRefuelDialog(
            fuel = fuel,
            onDismiss = { refuelForFuel = null },
            onConfirm = { date, litersValue, amount, km ->
                viewModel.addRefuel(fuel.id, date, litersValue, amount, km)
                refuelForFuel = null
            }
        )
    }

    manualForFuel?.let { fuel ->
        EditManualDialog(
            fuel = fuel,
            onDismiss = { manualForFuel = null },
            onConfirm = { value ->
                viewModel.setManualConsumption(fuel, value)
                manualForFuel = null
            }
        )
    }

    confirmDeleteFuel?.let { fuel ->
        AlertDialog(
            onDismissRequest = { confirmDeleteFuel = null },
            title = { Text(stringResource(R.string.delete_fuel)) },
            text = { Text(stringResource(R.string.delete_fuel_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteFuel(fuel)
                    confirmDeleteFuel = null
                }) { Text(stringResource(R.string.common_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteFuel = null }) { Text(stringResource(R.string.common_cancel)) }
            }
        )
    }
}

@Composable
private fun FuelCard(
    fuel: Fuel,
    refuels: List<Refuel>,
    onSetSource: (ConsumptionSource) -> Unit,
    onRestoreReference: () -> Unit,
    onEditManual: () -> Unit,
    onAddRefuel: () -> Unit,
    onDeleteRefuel: (Refuel) -> Unit,
    onDeleteFuel: () -> Unit
) {
    GlassCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        displayFuelName(fuel.name, fuel.type),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(fuelTypeLabel(fuel.type), style = MaterialTheme.typography.bodySmall)
                }
                IconButton(onClick = onDeleteFuel) {
                    Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.delete_fuel))
                }
            }

            val active = fuel.activeConsumption
            val used = fuel.effectiveConsumption
            Spacer(Modifier.height(6.dp))
            Text(
                used?.let {
                    stringResource(R.string.consumption_used, consumption(it, fuel.type))
                } ?: stringResource(R.string.no_consumption),
                style = MaterialTheme.typography.titleSmall
            )
            if (active == null && used != null) {
                Text(
                    stringResource(R.string.source_fallback_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ConsumptionSource.entries.forEach { source ->
                    FilterChip(
                        selected = fuel.activeSource == source,
                        onClick = { onSetSource(source) },
                        label = { Text(consumptionSourceLabel(source)) }
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(
                    R.string.fuel_values_summary,
                    fuel.referenceConsumption?.let { consumption(it, fuel.type) } ?: "—",
                    fuel.manualConsumption?.let { consumption(it, fuel.type) } ?: "—",
                    fuel.calculatedConsumption?.let { consumption(it, fuel.type) } ?: "—"
                ),
                style = MaterialTheme.typography.bodySmall
            )
            fuel.tankCapacityLiters?.let {
                val label = stringResource(
                    if (fuel.type == FuelType.ELECTRIC) R.string.battery_label else R.string.tank_label
                )
                Text("$label: ${energy(it, fuel.type)}", style = MaterialTheme.typography.bodySmall)
            }

            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onEditManual) { Text(stringResource(R.string.manual_consumption)) }
                OutlinedButton(onClick = onRestoreReference) { Text(stringResource(R.string.restore_reference)) }
            }

            HorizontalDivider(Modifier.padding(vertical = 8.dp))

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    pluralStringResource(R.plurals.refuels_count, refuels.size, refuels.size),
                    style = MaterialTheme.typography.titleSmall
                )
                Button(onClick = onAddRefuel) { Text(stringResource(R.string.common_add)) }
            }

            refuels.take(5).forEach { refuel ->
                Row(
                    Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            "${dateLabel(refuel.date)} · ${energy(refuel.liters, fuel.type)} · " +
                                "${refuel.kilometers.toInt()} km",
                            style = MaterialTheme.typography.bodySmall
                        )
                        refuel.consumption?.let {
                            Text(consumption(it, fuel.type), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    IconButton(onClick = { onDeleteRefuel(refuel) }) {
                        Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.delete_refuel))
                    }
                }
            }
        }
    }
}

@Composable
private fun AddFuelDialog(
    onDismiss: () -> Unit,
    onConfirm: (FuelType, Double?, Double?, Double?, ConsumptionReference?) -> Unit,
    vehicle: com.fuelcompare.data.model.Vehicle?,
    referenceResults: List<ConsumptionReference>,
    referenceLoading: Boolean,
    referenceError: String?,
    onSearchReference: (String) -> Unit
) {
    var type by remember { mutableStateOf(FuelType.GASOLINE_95) }
    var reference by remember { mutableStateOf("") }
    var selectedReference by remember { mutableStateOf<ConsumptionReference?>(null) }
    var manual by remember { mutableStateOf("") }
    var tank by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }
    var showReferenceSearch by remember { mutableStateOf(false) }

    val defaultQuery = remember(vehicle) {
        val b = vehicle?.brand?.takeIf { it.isNotBlank() } ?: ""
        val m = vehicle?.model?.takeIf { it.isNotBlank() } ?: ""
        listOf(b, m).filter { it.isNotBlank() }.joinToString(" ")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.add_fuel)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.type_label), style = MaterialTheme.typography.labelLarge)
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FuelType.entries.forEach { candidate ->
                        FilterChip(
                            selected = type == candidate,
                            onClick = { type = candidate },
                            label = { Text(fuelTypeLabel(candidate)) }
                        )
                    }
                }
                OutlinedTextField(
                    value = reference,
                    onValueChange = {
                        reference = it
                        selectedReference = null
                    },
                    label = { Text(stringResource(R.string.reference_consumption_unit, type.consumptionUnit())) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        searchQuery = defaultQuery
                        showReferenceSearch = true
                        onSearchReference(defaultQuery)
                    },
                    enabled = defaultQuery.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.search_reference))
                }
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text(stringResource(R.string.search_by_brand_model)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text)
                )
                Button(
                    onClick = {
                        showReferenceSearch = true
                        onSearchReference(searchQuery)
                    }
                ) {
                    Text(stringResource(R.string.common_search))
                }
                if (showReferenceSearch && searchQuery.isNotBlank()) {
                    when {
                        referenceLoading -> Text(
                            stringResource(R.string.searching_idae),
                            style = MaterialTheme.typography.bodySmall
                        )
                        referenceError != null -> Text(
                            referenceError,
                            style = MaterialTheme.typography.bodySmall
                        )
                        referenceResults.isNotEmpty() -> {
                            Column(
                                Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    stringResource(R.string.results_online_for, searchQuery),
                                    style = MaterialTheme.typography.labelSmall
                                )
                                referenceResults.take(8).forEach { ref ->
                                    val consumptionText = ref.averageConsumption
                                        ?.let { consumption(it, ref.fuelType) } ?: "—"
                                    TextButton(
                                        onClick = {
                                            selectedReference = ref
                                            reference = formatLocalizedNumber(ref.averageConsumption)
                                            type = ref.fuelType
                                            showReferenceSearch = false
                                        }
                                    ) {
                                        Text(
                                            "${ref.displayLabel()} · $consumptionText",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            }
                        }
                        else -> Text(
                            stringResource(R.string.no_reference_results, searchQuery),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                OutlinedTextField(
                    value = manual,
                    onValueChange = { manual = it },
                    label = { Text(stringResource(R.string.manual_consumption_unit, type.consumptionUnit())) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                OutlinedTextField(
                    value = tank,
                    onValueChange = { tank = it },
                    label = {
                        Text(
                            stringResource(
                                if (type == FuelType.ELECTRIC) R.string.battery_optional
                                else R.string.tank_optional,
                                type.energyUnit()
                            )
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(
                        type,
                        parseNullableDouble(reference),
                        parseNullableDouble(manual),
                        parseNullableDouble(tank),
                        selectedReference
                    )
                }
            ) { Text(stringResource(R.string.common_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) }
        }
    )
}

@Composable
private fun AddRefuelDialog(
    fuel: Fuel,
    onDismiss: () -> Unit,
    onConfirm: (Long, Double, Double?, Double) -> Unit
) {
    val today = remember { todayMillis() }
    var date by remember { mutableStateOf(dateLabel(today)) }
    var litersText by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var kmText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.refuel_title, displayFuelName(fuel.name, fuel.type))) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text(stringResource(R.string.date_label_hint, localizedDatePattern())) }
                )
                OutlinedTextField(
                    value = litersText,
                    onValueChange = { litersText = it },
                    label = {
                        Text(
                            if (fuel.type == FuelType.ELECTRIC) "${fuel.type.energyUnit()}*"
                            else stringResource(R.string.liters_required)
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text(stringResource(R.string.amount_euros)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                OutlinedTextField(
                    value = kmText,
                    onValueChange = { kmText = it },
                    label = { Text(stringResource(R.string.km_since_last)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                Text(
                    stringResource(
                        R.string.consumption_calc_note,
                        if (fuel.type == FuelType.ELECTRIC) fuel.type.energyUnit()
                        else stringResource(R.string.liters_word)
                    ),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = parseNullableDouble(litersText) != null &&
                    parseNullableDouble(kmText) != null,
                onClick = {
                    val litersValue = parseNullableDouble(litersText)
                    val kmValue = parseNullableDouble(kmText)
                    if (litersValue != null && kmValue != null) {
                        onConfirm(
                            parseDateLabel(date) ?: today,
                            litersValue,
                            parseNullableDouble(amountText),
                            kmValue
                        )
                    }
                }
            ) { Text(stringResource(R.string.common_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) }
        }
    )
}

@Composable
private fun EditManualDialog(
    fuel: Fuel,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    var value by remember {
        mutableStateOf(formatLocalizedNumber(fuel.manualConsumption))
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.manual_consumption_title, displayFuelName(fuel.name, fuel.type))) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(
                        R.string.reference_prefix,
                        fuel.referenceConsumption?.let { consumption(it, fuel.type) } ?: "—"
                    ),
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    label = { Text(fuel.type.consumptionUnit()) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = parseNullableDouble(value) != null,
                onClick = {
                    parseNullableDouble(value)?.let(onConfirm)
                }
            ) { Text(stringResource(R.string.common_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) }
        }
    )
}

private fun parseNullableDouble(raw: String): Double? =
    parseLocalizedDouble(raw)?.takeIf { it > 0.0 }

private fun todayMillis(): Long = Calendar.getInstance().timeInMillis

