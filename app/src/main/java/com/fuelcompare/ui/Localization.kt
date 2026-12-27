package com.fuelcompare.ui

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.fuelcompare.R
import com.fuelcompare.data.model.ConsumptionSource
import com.fuelcompare.data.model.DiscountScope
import com.fuelcompare.data.model.FuelType

// FC-033: etiquetas localizadas para la interfaz. `labelEs()` sigue siendo la
// etiqueta estable (filtros, ordenación y persistencia); estos helpers solo se
// usan al pintar o componer mensajes visibles.

@StringRes
fun fuelTypeLabelRes(type: FuelType): Int = when (type) {
    FuelType.GASOLINE_95 -> R.string.fuel_gasoline_95
    FuelType.GASOLINE_98 -> R.string.fuel_gasoline_98
    FuelType.DIESEL_A -> R.string.fuel_diesel_a
    FuelType.DIESEL_B -> R.string.fuel_diesel_b
    FuelType.GLP -> R.string.fuel_glp
    FuelType.GNC -> R.string.fuel_gnc
    FuelType.HYDROGEN -> R.string.fuel_hydrogen
    FuelType.ELECTRIC -> R.string.fuel_electric
    FuelType.OTHER -> R.string.fuel_other
}

fun Context.fuelTypeLabel(type: FuelType): String = getString(fuelTypeLabelRes(type))

@Composable
fun fuelTypeLabel(type: FuelType): String = stringResource(fuelTypeLabelRes(type))

@StringRes
fun consumptionSourceLabelRes(source: ConsumptionSource): Int = when (source) {
    ConsumptionSource.REFERENCE -> R.string.source_reference
    ConsumptionSource.MANUAL -> R.string.source_manual
    ConsumptionSource.CALCULATED -> R.string.source_calculated
}

fun Context.consumptionSourceLabel(source: ConsumptionSource): String =
    getString(consumptionSourceLabelRes(source))

@Composable
fun consumptionSourceLabel(source: ConsumptionSource): String =
    stringResource(consumptionSourceLabelRes(source))

@StringRes
fun discountScopeLabelRes(scope: DiscountScope): Int = when (scope) {
    DiscountScope.BRAND -> R.string.scope_brand
    DiscountScope.STATION -> R.string.scope_station
}

fun Context.discountScopeLabel(scope: DiscountScope): String =
    getString(discountScopeLabelRes(scope))

@Composable
fun discountScopeLabel(scope: DiscountScope): String =
    stringResource(discountScopeLabelRes(scope))

/** FC-033: un nombre automático de combustible se traduce; uno personalizado se conserva. */
fun Context.displayFuelName(name: String, type: FuelType): String =
    if (name == type.labelEs()) fuelTypeLabel(type) else name

@Composable
fun displayFuelName(name: String, type: FuelType): String =
    if (name == type.labelEs()) fuelTypeLabel(type) else name
