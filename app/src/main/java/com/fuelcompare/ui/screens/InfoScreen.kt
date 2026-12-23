package com.fuelcompare.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.fuelcompare.ui.theme.GlassCard

/**
 * FC-023: pantalla informativa (antes "Ajustes"). No hay ajustes editables:
 * muestra las fuentes de datos y créditos de la app.
 */
@Composable
fun InfoScreen(padding: PaddingValues) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(padding)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text("Información y créditos", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(16.dp))
        GlassCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                InfoRow("Radio de búsqueda", "Se recuerda el último elegido en Hoy (10 km por defecto)")
                InfoRow("Fuente de precios", "Ministerio de Industria (Geoportal)")
                InfoRow("Gasolineras", "OpenStreetMap / Overpass")
                InfoRow("Rutas", "Valhalla")
                InfoRow("Geocodificación", "Photon · CartoCiudad · Nominatim")
                InfoRow("Consumos de referencia", "Búsqueda online en la base de datos IDAE (coches.idae.es); la referencia elegida se guarda en tu vehículo")
                InfoRow("Funcionamiento", "Sin backend propio, servicios gratuitos")
            }
        }
    }
}

@Composable
private fun InfoRow(title: String, value: String) {
    Column(Modifier.padding(vertical = 8.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        Text(value, style = MaterialTheme.typography.bodyMedium)
        HorizontalDivider(Modifier.padding(top = 8.dp))
    }
}
