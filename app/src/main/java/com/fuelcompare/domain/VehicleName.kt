package com.fuelcompare.domain

/**
 * FC-019: el nombre del vehículo es un campo opcional del formulario.
 *
 * - Si el usuario escribe un nombre, se respeta.
 * - Si lo deja vacío, se compone de marca y modelo ("Volkswagen Passat").
 *
 * Así el usuario común no tiene que inventar nombres y quien tenga dos coches
 * iguales o quiera un alias ("Coche de papá") puede ponerlo.
 */
fun derivedVehicleName(brand: String, model: String): String =
    listOf(brand.trim(), model.trim())
        .filter { it.isNotEmpty() }
        .joinToString(" ")

/** Nombre final a guardar: el escrito por el usuario o, si está vacío, marca + modelo. */
fun effectiveVehicleName(name: String, brand: String, model: String): String =
    name.trim().ifBlank { derivedVehicleName(brand, model) }
