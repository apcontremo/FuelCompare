package com.fuelcompare.ui

import com.fuelcompare.data.model.ConsumptionSource
import com.fuelcompare.data.model.DiscountScope
import com.fuelcompare.data.model.FuelType
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.text.DecimalFormatSymbols
import java.util.Date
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
    String.format(Locale.getDefault(), "%.${decimals}f", value) + " €"

// FC-031: unidad de energía según el combustible (kWh para eléctrico, L para el resto).
fun FuelType.energyUnit(): String = if (this == FuelType.ELECTRIC) "kWh" else "L"

fun FuelType.consumptionUnit(): String = "${energyUnit()}/100 km"

fun FuelType.priceUnit(): String = "€/${energyUnit()}"

// FC-025: los precios por unidad se muestran con 3 decimales para no redondear
// 1.299 €/L a 1.30 €/L y evitar confusiones.
fun pricePerLiter(value: Double): String =
    String.format(Locale.getDefault(), "%.3f €/L", value)

// FC-031: precio por unidad de energía del combustible (€/L o €/kWh).
fun pricePerUnit(value: Double, fuelType: FuelType): String =
    String.format(Locale.getDefault(), "%.3f", value) + " " + fuelType.priceUnit()

fun liters(value: Double): String = String.format(Locale.getDefault(), "%.2f", value) + " L"

// FC-031: consumo por 100 km en la unidad del combustible (L o kWh).
fun consumption(value: Double, fuelType: FuelType): String =
    String.format(Locale.getDefault(), "%.1f", value) + " " + fuelType.consumptionUnit()

fun consumption(value: Double): String = consumption(value, FuelType.GASOLINE_95)

// FC-031: cantidad de energía repostada (L o kWh).
fun energy(value: Double, fuelType: FuelType): String =
    String.format(Locale.getDefault(), "%.2f", value) + " " + fuelType.energyUnit()

// FC-033: fechas en el formato corto del locale del dispositivo, forzando
// año de 4 dígitos para que la edición y la visualización coincidan.
fun localizedDatePattern(locale: Locale = Locale.getDefault()): String {
    val pattern = (DateFormat.getDateInstance(DateFormat.SHORT, locale) as? SimpleDateFormat)
        ?.toPattern()
        ?: "dd/MM/yyyy"
    return pattern.replace(Regex("y+"), "yyyy")
}

fun dateLabel(millis: Long): String {
    val locale = Locale.getDefault()
    return SimpleDateFormat(localizedDatePattern(locale), locale).format(Date(millis))
}

fun parseDateLabel(text: String): Long? {
    val locale = Locale.getDefault()
    return try {
        SimpleDateFormat(localizedDatePattern(locale), locale).apply {
            isLenient = false
        }.parse(text.trim())?.time
    } catch (e: Exception) {
        null
    }
}

// FC-033: acepta coma o punto como separador decimal al editar valores.
fun parseLocalizedDouble(text: String): Double? =
    text.trim().replace(" ", "").replace(',', '.').toDoubleOrNull()

fun parseLocalizedInt(text: String): Int? =
    text.trim().toIntOrNull()

// FC-033: formatea un número para un campo editable en el locale actual.
fun formatLocalizedNumber(value: Double?, decimals: Int = 2): String {
    if (value == null) return ""
    val locale = Locale.getDefault()
    val text = String.format(locale, "%.${decimals}f", value)
    val separator = DecimalFormatSymbols.getInstance(locale).decimalSeparator
    return text.trimEnd('0').trimEnd(separator)
}
