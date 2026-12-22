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

// FC-025: los precios por litro se muestran con 3 decimales para no redondear
// 1.299 €/L a 1.30 €/L y evitar confusiones.
fun pricePerLiter(value: Double): String =
    String.format(Locale.US, "%.3f €/L", value)

fun liters(value: Double): String = String.format(Locale.US, "%.2f", value) + " L"

fun consumption(value: Double): String = String.format(Locale.US, "%.1f", value) + " L/100 km"

fun dateLabel(millis: Long): String =
    java.text.SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(java.util.Date(millis))
