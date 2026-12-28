package com.fuelcompare.ui.screens

import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.fuelcompare.R
import com.fuelcompare.data.transfer.BackupBluetoothDevice
import com.fuelcompare.data.transfer.BackupBluetoothPermissions

// FC-038: controles de envío/recepción por Bluetooth dentro de la tarjeta de
// transferencia de Info. Se encargan también de pedir permisos, activar el
// Bluetooth y solicitar la visibilidad del móvil origen.
@Composable
internal fun BackupBluetoothControls(
    state: TransferUiState,
    backupBusy: Boolean,
    onStartSend: () -> Unit,
    onStopSend: () -> Unit,
    onStartDiscovery: () -> Unit,
    onStopDiscovery: () -> Unit,
    onConnectDevice: (BackupBluetoothDevice, String) -> Unit,
    onCancelReceive: () -> Unit
) {
    val context = LocalContext.current
    val adapter = remember(context) {
        (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter
    }
    var uiError by remember { mutableStateOf<String?>(null) }
    var selectedDevice by remember { mutableStateOf<BackupBluetoothDevice?>(null) }
    var deviceCode by remember { mutableStateOf("") }
    var pendingAfterPermission by remember { mutableStateOf<(() -> Unit)?>(null) }
    var pendingAfterEnable by remember { mutableStateOf<(() -> Unit)?>(null) }
    var pendingAfterDiscoverable by remember { mutableStateOf<(() -> Unit)?>(null) }
    var permissionsDenied by remember { mutableStateOf(false) }

    val permissionDeniedMessage = stringResource(R.string.transfer_bluetooth_permission_denied)
    val unavailableMessage = stringResource(R.string.transfer_bluetooth_unavailable)
    val enableRequiredMessage = stringResource(R.string.transfer_bluetooth_enable_required)
    val discoverableDeniedMessage = stringResource(R.string.transfer_bluetooth_discoverable_denied)

    fun openPermissionSettings() {
        Log.w(BT_TAG, "openPermissionSettings: abriendo ajustes de permisos")
        if (!openAppPermissionSettings(context)) {
            Log.w(BT_TAG, "openPermissionSettings: no se pudo abrir ningún ajuste")
            uiError = permissionDeniedMessage
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val action = pendingAfterPermission
        pendingAfterPermission = null
        val missingNow = BackupBluetoothPermissions.missingPermissions(context)
        Log.w(BT_TAG, "permisos resultado=$grants faltan=$missingNow action=${action != null}")
        if (action == null) return@rememberLauncherForActivityResult
        if (missingNow.isEmpty()) {
            permissionsDenied = false
            action.invoke()
        } else {
            val wasDenied = permissionsDenied
            permissionsDenied = true
            uiError = permissionDeniedMessage
            // Si ya se había denegado antes (o Android no vuelve a mostrar el
            // diálogo), llevamos directamente a los ajustes de permisos.
            if (wasDenied) openPermissionSettings()
        }
    }

    val enableLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val action = pendingAfterEnable
        pendingAfterEnable = null
        if (action == null) return@rememberLauncherForActivityResult
        val enabled = try {
            adapter?.isEnabled == true
        } catch (e: SecurityException) {
            false
        }
        if (result.resultCode == Activity.RESULT_OK || enabled) {
            action.invoke()
        } else {
            uiError = enableRequiredMessage
        }
    }

    val discoverableLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val action = pendingAfterDiscoverable
        pendingAfterDiscoverable = null
        if (action == null) return@rememberLauncherForActivityResult
        if (result.resultCode != Activity.RESULT_CANCELED) {
            action.invoke()
        } else {
            uiError = discoverableDeniedMessage
        }
    }

    fun ensureBluetoothEnabled(onReady: () -> Unit) {
        if (adapter == null) {
            uiError = unavailableMessage
            return
        }
        val enabled = try {
            adapter.isEnabled
        } catch (e: SecurityException) {
            false
        }
        if (enabled) {
            onReady()
            return
        }
        pendingAfterEnable = onReady
        try {
            enableLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
        } catch (e: Exception) {
            pendingAfterEnable = null
            uiError = enableRequiredMessage
        }
    }

    fun requestBluetoothReady(onReady: () -> Unit) {
        val missing = BackupBluetoothPermissions.missingPermissions(context)
        Log.w(BT_TAG, "requestBluetoothReady faltan=$missing denegado=$permissionsDenied")
        if (missing.isEmpty()) {
            permissionsDenied = false
            ensureBluetoothEnabled(onReady)
            return
        }
        if (permissionsDenied) {
            openPermissionSettings()
            return
        }
        pendingAfterPermission = { ensureBluetoothEnabled(onReady) }
        try {
            permissionLauncher.launch(missing.toTypedArray())
        } catch (e: Exception) {
            Log.w(BT_TAG, "No se pudo lanzar la petición de permisos", e)
            pendingAfterPermission = null
            permissionsDenied = true
            uiError = permissionDeniedMessage
        }
    }

    fun requestDiscoverable(onReady: () -> Unit) {
        pendingAfterDiscoverable = onReady
        val intent = Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE).apply {
            putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, DISCOVERABLE_DURATION_SECONDS)
        }
        try {
            discoverableLauncher.launch(intent)
        } catch (e: Exception) {
            pendingAfterDiscoverable = null
            uiError = discoverableDeniedMessage
        }
    }

    LaunchedEffect(state.bluetoothDiscovering) {
        selectedDevice = null
        deviceCode = ""
    }

    LaunchedEffect(state.bluetoothDiscovering, state.bluetoothDevices) {
        if (!state.bluetoothDiscovering) return@LaunchedEffect
        val current = selectedDevice ?: return@LaunchedEffect
        val match = state.bluetoothDevices.firstOrNull { it.address == current.address }
        if (match == null) {
            selectedDevice = null
            deviceCode = ""
        } else if (match != current) {
            selectedDevice = match
        }
    }

    val otherBusy = backupBusy || state.sending || state.discovering || state.receiving
    val sendEnabled = if (state.bluetoothSending) {
        !backupBusy
    } else {
        !otherBusy && !state.bluetoothDiscovering && !state.bluetoothReceiving
    }
    val receiveEnabled = if (state.bluetoothDiscovering) {
        !backupBusy
    } else {
        !otherBusy && !state.bluetoothSending && !state.bluetoothReceiving
    }
    val connectBusy = otherBusy || state.bluetoothSending || state.bluetoothReceiving

    Column {
        Text(
            stringResource(R.string.transfer_bluetooth_description),
            style = MaterialTheme.typography.bodySmall
        )
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = {
                    uiError = null
                    if (state.bluetoothSending) {
                        onStopSend()
                    } else {
                        requestBluetoothReady {
                            requestDiscoverable { onStartSend() }
                        }
                    }
                },
                enabled = sendEnabled,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    stringResource(
                        if (state.bluetoothSending) R.string.transfer_cancel_send
                        else R.string.transfer_send
                    )
                )
            }
            OutlinedButton(
                onClick = {
                    uiError = null
                    if (state.bluetoothDiscovering) {
                        onStopDiscovery()
                    } else {
                        requestBluetoothReady { onStartDiscovery() }
                    }
                },
                enabled = receiveEnabled,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    stringResource(
                        if (state.bluetoothDiscovering) R.string.transfer_stop_search
                        else R.string.transfer_receive
                    )
                )
            }
        }

        if (state.bluetoothSending) {
            Spacer(Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                Text(
                    stringResource(
                        if (state.bluetoothSendCode == null) R.string.transfer_preparing
                        else R.string.transfer_bluetooth_waiting_peer
                    ),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            state.bluetoothSendCode?.let { code ->
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.transfer_code, code),
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.transfer_bluetooth_discoverable_hint),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            state.bluetoothProgress?.let { progress ->
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { progress / 100f },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.transfer_bluetooth_sending_progress, progress),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        if (state.bluetoothDiscovering) {
            Spacer(Modifier.height(12.dp))
            if (state.bluetoothScanning) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                    Text(
                        stringResource(R.string.transfer_bluetooth_searching),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            } else {
                Text(
                    stringResource(R.string.transfer_bluetooth_search_finished),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            if (state.bluetoothDevices.isEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.transfer_bluetooth_no_devices),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.transfer_bluetooth_device_hint),
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(4.dp))
                state.bluetoothDevices.forEach { device ->
                    val selected = selectedDevice?.address == device.address
                    val label = if (device.bonded) {
                        stringResource(R.string.transfer_bluetooth_device_bonded, device.name)
                    } else {
                        device.name
                    }
                    if (selected) {
                        Button(
                            onClick = { },
                            enabled = !connectBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                        ) {
                            Text(label)
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                uiError = null
                                selectedDevice = device
                                deviceCode = ""
                            },
                            enabled = !connectBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                        ) {
                            Text(label)
                        }
                    }
                    if (selected) {
                        if (!device.bonded) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                stringResource(R.string.transfer_bluetooth_pairing_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        OutlinedTextField(
                            value = deviceCode,
                            onValueChange = { value ->
                                deviceCode = value.filter(Char::isDigit).take(6)
                            },
                            label = { Text(stringResource(R.string.transfer_code_label)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            enabled = !connectBusy,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = {
                                uiError = null
                                onConnectDevice(device, deviceCode)
                            },
                            enabled = !connectBusy && deviceCode.length == 6,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.transfer_connect))
                        }
                        Spacer(Modifier.height(4.dp))
                    }
                }
            }
            if (!state.bluetoothScanning) {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        uiError = null
                        requestBluetoothReady { onStartDiscovery() }
                    },
                    enabled = !backupBusy && !state.bluetoothSending &&
                        !state.bluetoothReceiving,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.transfer_bluetooth_scan_again))
                }
            }
        }

        if (state.bluetoothReceiving) {
            Spacer(Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                Text(
                    stringResource(R.string.transfer_bluetooth_receiving),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            state.bluetoothProgress?.let { progress ->
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { progress / 100f },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.transfer_bluetooth_receiving_progress, progress),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    uiError = null
                    onCancelReceive()
                },
                enabled = !backupBusy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.transfer_bluetooth_cancel_receive))
            }
        }

        uiError?.let { error ->
            Spacer(Modifier.height(12.dp))
            Text(
                error,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
        // Muestra siempre el acceso a ajustes cuando el error de permisos esté
        // visible, venga del estado local o de una operación anterior.
        val showOpenSettings = permissionsDenied ||
            uiError == permissionDeniedMessage ||
            state.error == permissionDeniedMessage
        if (showOpenSettings) {
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { openPermissionSettings() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.transfer_bluetooth_open_settings))
            }
        }
    }
}

private const val DISCOVERABLE_DURATION_SECONDS = 300
private const val BT_TAG = "FuelCompareBT"

/**
 * FC-038: en Android estándar abre la ficha de la app; en MIUI/HyperOS abre
 * directamente el editor de permisos de la app y, si no está disponible,
 * recurre a la ficha estándar.
 */
private fun openAppPermissionSettings(context: Context): Boolean {
    val packageName = context.packageName
    val packageUri = Uri.fromParts("package", packageName, null)
    val isXiaomi = listOf(Build.MANUFACTURER, Build.BRAND).any {
        it.equals("Xiaomi", ignoreCase = true) ||
            it.equals("Redmi", ignoreCase = true) ||
            it.equals("POCO", ignoreCase = true)
    }
    val candidates = buildList {
        if (isXiaomi) {
            add(
                Intent("miui.intent.action.APP_PERM_EDITOR").apply {
                    setClassName(
                        "com.miui.securitycenter",
                        "com.miui.permcenter.permissions.PermissionsEditorActivity"
                    )
                    putExtra("extra_pkgname", packageName)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
            add(
                Intent("miui.intent.action.APP_PERM_EDITOR").apply {
                    setPackage("com.miui.securitycenter")
                    putExtra("extra_pkgname", packageName)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }
        add(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    }
    // No usar resolveActivity(): en Android 11+ la visibilidad de paquetes
    // devuelve null para componentes de otras apps (como Security Center de
    // MIUI) aunque startActivity funcione. Lanzamos a ciegas con try/catch.
    for ((index, intent) in candidates.withIndex()) {
        val label = intent.component?.flattenToShortString() ?: intent.action
        try {
            context.startActivity(intent)
            Log.w(BT_TAG, "openAppPermissionSettings: abierto candidato $index ($label)")
            return true
        } catch (e: Exception) {
            Log.w(BT_TAG, "openAppPermissionSettings: fallo candidato $index ($label)", e)
        }
    }
    return false
}
