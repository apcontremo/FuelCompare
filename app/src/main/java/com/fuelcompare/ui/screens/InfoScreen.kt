package com.fuelcompare.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.fuelcompare.R
import com.fuelcompare.domain.UpdateNotice
import com.fuelcompare.ui.theme.GlassCard
import java.time.LocalDate

/**
 * FC-023: pantalla informativa (antes "Ajustes"). No hay ajustes editables:
 * muestra las fuentes de datos y créditos de la app.
 * FC-026: añade exportar/importar copia de seguridad portable PC-a-PC.
 * FC-031: aviso sobre la ausencia de precios de recarga eléctrica en la fuente oficial.
 * FC-034: nota de privacidad (sin cuenta, servidores propios ni nube; sin cookies de seguimiento).
 * FC-032: transferencia directa móvil-a-móvil por la red local.
 * FC-038: transferencia directa alternativa por Bluetooth RFCOMM.
 */
// FC-033: textos de información, avisos y copia de seguridad localizados.
@Composable
fun InfoScreen(
    padding: PaddingValues,
    viewModel: InfoViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val transferState by viewModel.transferState.collectAsState()
    val backupControlsEnabled = !state.busy &&
        !transferState.sending &&
        !transferState.discovering &&
        !transferState.receiving &&
        !transferState.bluetoothSending &&
        !transferState.bluetoothDiscovering &&
        !transferState.bluetoothReceiving
    var includeDiscounts by remember { mutableStateOf(true) }
    var includeSettings by remember { mutableStateOf(true) }

    // FC-032: no dejar el servidor temporal ni la búsqueda NSD activos al salir.
    DisposableEffect(viewModel) {
        onDispose { viewModel.onScreenDisposed() }
    }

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
        Text(stringResource(R.string.info_title), style = MaterialTheme.typography.headlineSmall)

        // FC-039: aviso destacado si GitHub publica una versión más reciente.
        state.update?.let { update ->
            Spacer(Modifier.height(16.dp))
            UpdateAvailableCard(update)
        }

        // Copia de seguridad arriba: es la acción principal de esta pantalla.
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.backup_title), style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        GlassCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    stringResource(R.string.backup_description),
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = includeDiscounts,
                        onCheckedChange = { includeDiscounts = it },
                        enabled = backupControlsEnabled
                    )
                    Text(stringResource(R.string.include_discounts), modifier = Modifier.weight(1f))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = includeSettings,
                        onCheckedChange = { includeSettings = it },
                        enabled = backupControlsEnabled
                    )
                    Text(stringResource(R.string.include_settings), modifier = Modifier.weight(1f))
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
                        enabled = backupControlsEnabled,
                        modifier = Modifier.weight(1f)
                    ) { Text(stringResource(R.string.export)) }
                    OutlinedButton(
                        onClick = { openDocumentLauncher.launch(arrayOf("*/*")) },
                        enabled = backupControlsEnabled,
                        modifier = Modifier.weight(1f)
                    ) { Text(stringResource(R.string.import_label)) }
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

        // FC-032/FC-038: transferencia directa entre móviles por Wi-Fi local o Bluetooth.
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.transfer_title), style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        BackupTransferCard(
            state = transferState,
            backupBusy = state.busy,
            onStartSend = { viewModel.startSendTransfer(includeDiscounts, includeSettings) },
            onStopSend = viewModel::stopSendTransfer,
            onStartDiscovery = viewModel::startReceiveDiscovery,
            onStopDiscovery = viewModel::stopReceiveDiscovery,
            onReceiveDevice = viewModel::receiveFromDevice,
            onReceiveManual = viewModel::receiveFromManual,
            onStartBluetoothSend = {
                viewModel.startBluetoothSend(includeDiscounts, includeSettings)
            },
            onStopBluetoothSend = viewModel::stopBluetoothSend,
            onStartBluetoothDiscovery = viewModel::startBluetoothDiscovery,
            onStopBluetoothDiscovery = viewModel::stopBluetoothDiscovery,
            onConnectBluetoothDevice = viewModel::connectBluetoothDevice,
            onCancelBluetoothReceive = viewModel::cancelBluetoothReceive,
            onBluetoothModeChange = viewModel::setTransferBluetoothMode
        )

        // FC-034: nota de privacidad: sin cuenta, servidores propios ni nube.
        // Plegada por defecto para no alargar Info; se despliega al pulsar.
        Spacer(Modifier.height(16.dp))
        CollapsibleInfoCard(
            stateKey = "privacy",
            title = stringResource(R.string.privacy_title),
            accent = MaterialTheme.colorScheme.primary
        ) {
            Text(
                stringResource(R.string.privacy_body_1),
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.privacy_body_2),
                style = MaterialTheme.typography.bodySmall
            )
        }

        // FC-031: explicar por qué no hay precios de recarga eléctrica oficiales.
        Spacer(Modifier.height(16.dp))
        CollapsibleInfoCard(
            stateKey = "electric_notice",
            title = stringResource(R.string.electric_notice_title),
            accent = MaterialTheme.colorScheme.error
        ) {
            Text(
                stringResource(R.string.electric_notice_body),
                style = MaterialTheme.typography.bodySmall
            )
        }

        // Créditos y fuentes al final de la pantalla.
        Spacer(Modifier.height(16.dp))
        GlassCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                InfoRow(
                    stringResource(R.string.info_search_radius_title),
                    stringResource(R.string.info_search_radius_value)
                )
                InfoRow(
                    stringResource(R.string.info_price_source_title),
                    stringResource(R.string.info_price_source_value)
                )
                InfoRow(
                    stringResource(R.string.info_stations_title),
                    stringResource(R.string.info_stations_value)
                )
                InfoRow(
                    stringResource(R.string.info_routes_title),
                    stringResource(R.string.info_routes_value)
                )
                InfoRow(
                    stringResource(R.string.info_geocoding_title),
                    stringResource(R.string.info_geocoding_value)
                )
                InfoRow(
                    stringResource(R.string.info_reference_title),
                    stringResource(R.string.info_reference_value)
                )
                InfoRow(
                    stringResource(R.string.info_how_title),
                    stringResource(R.string.info_how_value)
                )
            }
        }
    }
}

// FC-039: tarjeta plegable de nueva versión o de novedades si ya está al día,
// con descarga del APK cuando hay actualización.
@Composable
private fun UpdateAvailableCard(update: UpdateNotice) {
    val uriHandler = LocalUriHandler.current
    CollapsibleInfoCard(
        stateKey = "update",
        title = if (update.hasUpdate) {
            stringResource(R.string.update_available_title, update.latestVersion)
        } else {
            stringResource(R.string.update_current_title, update.currentVersion)
        },
        accent = MaterialTheme.colorScheme.primary
    ) {
        Text(
            if (update.hasUpdate) {
                stringResource(
                    R.string.update_available_body,
                    update.currentVersion,
                    update.latestVersion
                )
            } else {
                stringResource(R.string.update_current_body, update.currentVersion)
            },
            style = MaterialTheme.typography.bodySmall
        )
        if (update.sections.isEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.update_no_details),
                style = MaterialTheme.typography.bodySmall
            )
        } else {
            Spacer(Modifier.height(8.dp))
            update.sections.forEachIndexed { index, section ->
                if (index > 0) Spacer(Modifier.height(8.dp))
                if (update.sections.size > 1) {
                    Text(
                        stringResource(R.string.update_version_heading, section.version),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(2.dp))
                }
                section.highlights.forEach { highlight ->
                    Row(Modifier.padding(vertical = 2.dp)) {
                        Text(
                            "•",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(end = 6.dp)
                        )
                        Text(
                            highlight,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
        val apkUrl = update.apkUrl.takeIf { update.hasUpdate }
        if (apkUrl != null) {
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { runCatching { uriHandler.openUri(apkUrl) } },
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(R.string.update_download_apk)) }
        }
    }
}

// FC-039: tarjeta informativa plegable para que los avisos largos no ocupen
// toda la pantalla; empieza cerrada y se abre/cierra al pulsar la cabecera.
@Composable
private fun CollapsibleInfoCard(
    stateKey: String,
    title: String,
    accent: Color,
    content: @Composable ColumnScope.() -> Unit
) {
    // Clave estable por tarjeta para que el estado no salte al aparecer el aviso de versión.
    var expanded by rememberSaveable(key = stateKey) { mutableStateOf(false) }
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        accent = accent
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = 16.dp,
                        bottom = if (expanded) 8.dp else 16.dp
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    color = accent,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (expanded) {
                        Icons.Default.ExpandLess
                    } else {
                        Icons.Default.ExpandMore
                    },
                    contentDescription = stringResource(
                        if (expanded) R.string.info_collapse else R.string.info_expand
                    ),
                    tint = accent
                )
            }
            if (expanded) {
                Column(
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    content = content
                )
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
