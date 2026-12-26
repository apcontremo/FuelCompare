package com.fuelcompare.ui

import com.fuelcompare.data.model.ConsumptionSource
import com.fuelcompare.data.model.DiscountScope
import com.fuelcompare.data.model.FuelType
import java.util.Locale

fun FuelType.labelEs(): String = when (this) {
    FuelType.GASOLINE_95 -> "Gasolina 95"
    FuelType.GASOLINE_98 -> "Gasolina 98"
    FuelType.DIESEL_A -> "Diésel A"
    FuelType.DIESEL_B -> "Diésel Premium"
    FuelType.GLP -> "GLP"
    FuelType.GNC -> "GNC"
    FuelType.HYDROGEN -> "Hidrógeno"
    FuelType.ELECTRIC -> "Eléctrico"
    FuelType.OTHER -> "Otro"
}

fun ConsumptionSource.labelEs(): String = when (this) {
    ConsumptionSource.REFERENCE -> "Referencia"
    ConsumptionSource.MANUAL -> "Manual"
    ConsumptionSource.CALCULATED -> "Calculado"
}

fun DiscountScope.labelEs(): String = when (this) {
    DiscountScope.BRAND -> "Marca"
    DiscountScope.STATION -> "Estación"
}

fun money(value: Double, decimals: Int = 3): String =
    String.format(Locale.US, "%.${decimals}f", value) + " €"

// FC-031: unidad de energía según el combustible (kWh para eléctrico, L para el resto).
fun FuelType.energyUnit(): String = if (this == FuelType.ELECTRIC) "kWh" else "L"

fun FuelType.consumptionUnit(): String = "${energyUnit()}/100 km"

fun FuelType.priceUnit(): String = "€/${energyUnit()}"

// FC-025: los precios por unidad se muestran con 3 decimales para no redondear
// 1.299 €/L a 1.30 €/L y evitar confusiones.
fun pricePerLiter(value: Double): String =
    String.format(Locale.US, "%.3f €/L", value)

// FC-031: precio por unidad de energía del combustible (€/L o €/kWh).
fun pricePerUnit(value: Double, fuelType: FuelType): String =
    String.format(Locale.US, "%.3f", value) + " " + fuelType.priceUnit()

fun liters(value: Double): String = String.format(Locale.US, "%.2f", value) + " L"

// FC-031: consumo por 100 km en la unidad del combustible (L o kWh).
fun consumption(value: Double, fuelType: FuelType): String =
    String.format(Locale.US, "%.1f", value) + " " + fuelType.consumptionUnit()

fun consumption(value: Double): String = consumption(value, FuelType.GASOLINE_95)

// FC-031: cantidad de energía repostada (L o kWh).
fun energy(value: Double, fuelType: FuelType): String =
    String.format(Locale.US, "%.2f", value) + " " + fuelType.energyUnit()

fun dateLabel(millis: Long): String =
    java.text.SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(java.util.Date(millis))
