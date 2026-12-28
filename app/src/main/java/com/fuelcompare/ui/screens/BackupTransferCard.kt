package com.fuelcompare.ui.screens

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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.fuelcompare.R
import com.fuelcompare.data.transfer.BackupBluetoothDevice
import com.fuelcompare.data.transfer.BackupTransferDevice
import com.fuelcompare.ui.theme.GlassCard

// FC-032: tarjeta de transferencia directa móvil-a-móvil desde Info.
// FC-038: añade Bluetooth (RFCOMM) como modo alternativo al Wi-Fi/NSD.
@Composable
internal fun BackupTransferCard(
    state: TransferUiState,
    backupBusy: Boolean,
    onStartSend: () -> Unit,
    onStopSend: () -> Unit,
    onStartDiscovery: () -> Unit,
    onStopDiscovery: () -> Unit,
    onReceiveDevice: (BackupTransferDevice, String) -> Unit,
    onReceiveManual: (String) -> Unit,
    onStartBluetoothSend: () -> Unit,
    onStopBluetoothSend: () -> Unit,
    onStartBluetoothDiscovery: () -> Unit,
    onStopBluetoothDiscovery: () -> Unit,
    onConnectBluetoothDevice: (BackupBluetoothDevice, String) -> Unit,
    onCancelBluetoothReceive: () -> Unit,
    onBluetoothModeChange: (Boolean) -> Unit
) {
    var manualAddress by remember { mutableStateOf("") }
    var selectedDevice by remember { mutableStateOf<BackupTransferDevice?>(null) }
    var deviceCode by remember { mutableStateOf("") }
    val bluetoothMode = state.bluetoothMode
    val wifiActive = state.sending || state.discovering || state.receiving
    val bluetoothActive = state.bluetoothSending || state.bluetoothDiscovering ||
        state.bluetoothReceiving
    val anyActive = wifiActive || bluetoothActive
    val busy = backupBusy || state.receiving || bluetoothActive

    LaunchedEffect(state.discovering) {
        if (state.discovering) {
            selectedDevice = null
            deviceCode = ""
        }
    }

    // FC-032: si hay un único móvil (o aún no hay selección), se elige
    // automáticamente para mostrar directamente el campo del código.
    LaunchedEffect(state.discovering, state.devices) {
        if (!state.discovering) return@LaunchedEffect
        val current = selectedDevice
        val match = state.devices.firstOrNull { it.serviceName == current?.serviceName }
        if (match != null) {
            if (match != current) selectedDevice = match
        } else {
            selectedDevice = state.devices.firstOrNull()
            deviceCode = ""
        }
    }

    GlassCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!bluetoothMode) {
                    Button(
                        onClick = { },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.transfer_transport_wifi))
                    }
                    OutlinedButton(
                        onClick = { onBluetoothModeChange(true) },
                        enabled = !anyActive && !backupBusy,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.transfer_transport_bluetooth))
                    }
                } else {
                    Button(
                        onClick = { },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.transfer_transport_bluetooth))
                    }
                    OutlinedButton(
                        onClick = { onBluetoothModeChange(false) },
                        enabled = !bluetoothActive && !backupBusy,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.transfer_transport_wifi))
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            if (!bluetoothMode) {
                Text(
                    stringResource(R.string.transfer_description),
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = { if (state.sending) onStopSend() else onStartSend() },
                        enabled = if (state.sending) !backupBusy
                        else !busy && !state.discovering,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            stringResource(
                                if (state.sending) R.string.transfer_cancel_send
                                else R.string.transfer_send
                            )
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            if (state.discovering) onStopDiscovery() else onStartDiscovery()
                        },
                        enabled = if (state.discovering) !backupBusy
                        else !busy && !state.sending,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            stringResource(
                                if (state.discovering) R.string.transfer_stop_search
                                else R.string.transfer_receive
                            )
                        )
                    }
                }

                if (state.sending) {
                    Spacer(Modifier.height(12.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                        Text(
                            stringResource(
                                if (state.sendCode == null) R.string.transfer_preparing
                                else R.string.transfer_waiting_peer
                            ),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    state.sendCode?.let { code ->
                        Spacer(Modifier.height(8.dp))
                        Text(
                            stringResource(R.string.transfer_code, code),
                            style = MaterialTheme.typography.titleMedium
                        )
                        if (state.sendUrls.isEmpty()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                stringResource(R.string.transfer_no_network),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                stringResource(R.string.transfer_manual_hint),
                                style = MaterialTheme.typography.bodySmall
                            )
                            state.sendUrls.forEach { url ->
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    url,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                if (state.discovering) {
                    Spacer(Modifier.height(12.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                        Text(
                            stringResource(R.string.transfer_searching),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    if (state.devices.isEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            stringResource(R.string.transfer_no_devices),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            stringResource(R.string.transfer_device_hint),
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(Modifier.height(4.dp))
                        state.devices.forEach { device ->
                            if (selectedDevice?.serviceName == device.serviceName) {
                                Button(
                                    onClick = { },
                                    enabled = !busy,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp)
                                ) {
                                    Text(device.serviceName)
                                }
                            } else {
                                OutlinedButton(
                                    onClick = {
                                        selectedDevice = device
                                        deviceCode = ""
                                    },
                                    enabled = !busy,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp)
                                ) {
                                    Text(device.serviceName)
                                }
                            }
                            if (selectedDevice?.serviceName == device.serviceName) {
                                Spacer(Modifier.height(4.dp))
                                OutlinedTextField(
                                    value = deviceCode,
                                    onValueChange = { value ->
                                        deviceCode = value.filter(Char::isDigit).take(6)
                                    },
                                    label = { Text(stringResource(R.string.transfer_code_label)) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    enabled = !busy,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(4.dp))
                                Button(
                                    onClick = { onReceiveDevice(device, deviceCode) },
                                    enabled = !busy && deviceCode.length == 6,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(stringResource(R.string.transfer_connect))
                                }
                                Spacer(Modifier.height(4.dp))
                            }
                        }
                    }
                }

                if (state.receiving) {
                    Spacer(Modifier.height(12.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                        Text(
                            stringResource(R.string.transfer_receiving),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                if (!state.sending) {
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = manualAddress,
                        onValueChange = { manualAddress = it },
                        label = { Text(stringResource(R.string.transfer_manual_label)) },
                        singleLine = true,
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { onReceiveManual(manualAddress) },
                        enabled = !busy && manualAddress.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.transfer_connect))
                    }
                }
            } else {
                BackupBluetoothControls(
                    state = state,
                    backupBusy = backupBusy,
                    onStartSend = onStartBluetoothSend,
                    onStopSend = onStopBluetoothSend,
                    onStartDiscovery = onStartBluetoothDiscovery,
                    onStopDiscovery = onStopBluetoothDiscovery,
                    onConnectDevice = onConnectBluetoothDevice,
                    onCancelReceive = onCancelBluetoothReceive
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
