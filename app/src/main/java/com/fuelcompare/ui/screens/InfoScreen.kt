package com.fuelcompare.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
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
import com.fuelcompare.ui.theme.GlassCard
import java.time.LocalDate

/**
 * FC-023: pantalla informativa (antes "Ajustes"). No hay ajustes editables:
 * muestra las fuentes de datos y créditos de la app.
 * FC-026: añade exportar/importar copia de seguridad portable PC-a-PC.
 * FC-031: aviso sobre la ausencia de precios de recarga eléctrica en la fuente oficial.
 * FC-034: nota de privacidad (sin cuenta, servidores propios ni nube; sin cookies de seguimiento).
 */
@Composable
fun InfoScreen(
    padding: PaddingValues,
    viewModel: InfoViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    var includeDiscounts by remember { mutableStateOf(true) }
    var includeSettings by remember { mutableStateOf(true) }

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportTo(uri, includeDiscounts, includeSettings)
        }
    }
    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importFrom(uri)
        }
    }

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

        // FC-034: nota de privacidad: sin cuenta, servidores propios ni nube.
        Spacer(Modifier.height(16.dp))
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            accent = MaterialTheme.colorScheme.primary
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    "Privacidad: tus datos son tuyos",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "FuelCompare no requiere cuenta ni tiene servidores propios. " +
                        "Vehículos, combustibles, repostajes, favoritos, rutas, descuentos " +
                        "y ajustes se guardan solo en este dispositivo, en la base de datos " +
                        "local de la app, y no se replican en ninguna nube. Las copias de " +
                        "seguridad son archivos que tú exportas e importas manualmente.",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "No se usan cookies, cakes ni cucos de seguimiento o publicidad, ni " +
                        "cookies persistentes de terceros. Las únicas cookies técnicas son la " +
                        "sesión temporal que IDAE necesita para sus búsquedas, mantenida solo " +
                        "en memoria y sin rastrear al usuario.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        // FC-031: explicar por qué no hay precios de recarga eléctrica oficiales.
        Spacer(Modifier.height(16.dp))
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            accent = MaterialTheme.colorScheme.error
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    "Aviso: coche eléctrico",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.error
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "La fuente oficial de precios (Geoportal del Ministerio de Industria) " +
                        "solo publica precios de carburantes (€/L); no ofrece tarifas de " +
                        "recarga eléctrica (€/kWh) ni existe una fuente abierta equivalente " +
                        "con cobertura fiable. Por eso la app calcula el consumo eléctrico en " +
                        "kWh/100 km (manual o de referencia IDAE), pero no muestra precios " +
                        "oficiales de recarga eléctrica.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        Text("Copia de seguridad", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        GlassCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    "Exporta tus vehículos, combustibles, repostajes, rutas y gasolineras favoritas a un archivo JSON que puedes guardar en un ordenador y abrir después en otro móvil.",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = includeDiscounts,
                        onCheckedChange = { includeDiscounts = it },
                        enabled = !state.busy
                    )
                    Text("Incluir descuentos", modifier = Modifier.weight(1f))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = includeSettings,
                        onCheckedChange = { includeSettings = it },
                        enabled = !state.busy
                    )
                    Text("Incluir ajustes (radio y corredor)", modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = {
                            createDocumentLauncher.launch(
                                "fuelcompare-backup-${LocalDate.now()}.json"
                            )
                        },
                        enabled = !state.busy,
                        modifier = Modifier.weight(1f)
                    ) { Text("Exportar") }
                    OutlinedButton(
                        onClick = { openDocumentLauncher.launch(arrayOf("*/*")) },
                        enabled = !state.busy,
                        modifier = Modifier.weight(1f)
                    ) { Text("Importar") }
                }
                if (state.busy) {
                    Spacer(Modifier.height(12.dp))
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.dp
                    )
                }
                state.message?.let { message ->
                    Spacer(Modifier.height(12.dp))
                    Text(
                        message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                state.error?.let { error ->
                    Spacer(Modifier.height(12.dp))
                    Text(
                        error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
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
