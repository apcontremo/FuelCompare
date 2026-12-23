package com.fuelcompare.ui.screens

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
import com.fuelcompare.ui.theme.GlassCard
import java.util.Locale

// FC-004: pantalla de descuentos (alta, activación y borrado).
@Composable
fun DiscountsScreen(
    padding: PaddingValues,
    viewModel: DiscountsViewModel = hiltViewModel()
) {
    val discounts by viewModel.discounts.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }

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
                            onToggle = { viewModel.toggleActive(discount) },
                            onDelete = { viewModel.deleteDiscount(discount) }
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showAddDialog = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = "Añadir descuento")
        }
    }

    if (showAddDialog) {
        AddDiscountDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { scope, brand, stationId, label, linear, percent ->
                viewModel.saveDiscount(scope, brand, stationId, label, linear, percent)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun DiscountCard(
    discount: Discount,
    onToggle: () -> Unit,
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
                        discount.label ?: (discount.brand ?: "Descuento"),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        when (discount.scope) {
                            DiscountScope.BRAND -> "Marca: ${discount.brand ?: "—"}"
                            DiscountScope.STATION -> "Estación #${discount.stationId ?: "—"}"
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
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
private fun AddDiscountDialog(
    onDismiss: () -> Unit,
    onConfirm: (DiscountScope, String?, Long?, String?, Double, Double) -> Unit
) {
    var scope by remember { mutableStateOf(DiscountScope.BRAND) }
    var brand by remember { mutableStateOf("") }
    var stationIdText by remember { mutableStateOf("") }
    var label by remember { mutableStateOf("") }
    var linearText by remember { mutableStateOf("") }
    var percentText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Añadir descuento") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    OutlinedTextField(
                        value = stationIdText,
                        onValueChange = { stationIdText = it.filter(Char::isDigit) },
                        label = { Text("ID de estación") }
                    )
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
                enabled = linearCents > 0.0 || percent > 0.0,
                onClick = {
                    onConfirm(
                        scope,
                        brand.takeIf { scope == DiscountScope.BRAND },
                        stationIdText.toLongOrNull()?.takeIf { scope == DiscountScope.STATION },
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
