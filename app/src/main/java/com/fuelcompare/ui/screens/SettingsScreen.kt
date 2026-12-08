package com.fuelcompare.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun SettingsScreen(padding: PaddingValues) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(padding)
            .padding(16.dp)
    ) {
        Text("Ajustes", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(16.dp))
        SettingRow("Radio de búsqueda", "10 km (por defecto, no se guarda todavía)")
        SettingRow("Fuente de precios", "Ministerio de Industria (Geoportal)")
        SettingRow("Gasolineras", "OpenStreetMap / Overpass")
        SettingRow("Rutas", "Valhalla")
        SettingRow("Geocodificación", "Photon · CartoCiudad · Nominatim")
        SettingRow("Consumos de referencia", "Catálogo local IDAE (12 modelos)")
        SettingRow("Funcionamiento", "Sin backend propio, servicios gratuitos")
    }
}

@Composable
private fun SettingRow(title: String, value: String) {
    Column(Modifier.padding(vertical = 8.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        Text(value, style = MaterialTheme.typography.bodyMedium)
        HorizontalDivider(Modifier.padding(top = 8.dp))
    }
}
