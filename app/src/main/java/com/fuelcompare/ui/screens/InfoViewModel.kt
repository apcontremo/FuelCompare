package com.fuelcompare.ui.screens

import android.content.Context
import android.net.Uri
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fuelcompare.BuildConfig
import com.fuelcompare.R
import com.fuelcompare.data.backup.AndroidBackupTextProvider
import com.fuelcompare.data.backup.BackupCodec
import com.fuelcompare.data.backup.BackupDecodeResult
import com.fuelcompare.data.remote.ReleaseNotesSource
import com.fuelcompare.data.repository.BackupRepository
import com.fuelcompare.data.repository.SettingsRepository
import com.fuelcompare.data.transfer.BackupBluetoothClient
import com.fuelcompare.data.transfer.BackupBluetoothDevice
import com.fuelcompare.data.transfer.BackupBluetoothDiscovery
import com.fuelcompare.data.transfer.BackupBluetoothException
import com.fuelcompare.data.transfer.BackupBluetoothServer
import com.fuelcompare.data.transfer.BackupNsdDiscovery
import com.fuelcompare.data.transfer.BackupNsdRegistrar
import com.fuelcompare.data.transfer.BackupTransferClient
import com.fuelcompare.data.transfer.BackupTransferDevice
import com.fuelcompare.data.transfer.BackupTransferEndpoint
import com.fuelcompare.data.transfer.BackupTransferException
import com.fuelcompare.data.transfer.BackupTransferProtocol
import com.fuelcompare.data.transfer.BackupTransferServer
import com.fuelcompare.data.transfer.LocalNetworkAddresses
import com.fuelcompare.domain.UpdateNotice
import com.fuelcompare.domain.buildUpdateNotice
import com.fuelcompare.utils.AppLogger
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class InfoUiState(
    val busy: Boolean = false,
    val message: String? = null,
    val error: String? = null,
    // FC-039: aviso de nueva versión disponible en GitHub.
    val update: UpdateNotice? = null
)

data class TransferUiState(
    val sending: Boolean = false,
    val sendCode: String? = null,
    val sendUrls: List<String> = emptyList(),
    val discovering: Boolean = false,
    val devices: List<BackupTransferDevice> = emptyList(),
    val receiving: Boolean = false,
    // FC-038: modo de transporte elegido (persistido en ajustes).
    val bluetoothMode: Boolean = false,
    val bluetoothSending: Boolean = false,
    val bluetoothSendCode: String? = null,
    val bluetoothDiscovering: Boolean = false,
    val bluetoothScanning: Boolean = false,
    val bluetoothDevices: List<BackupBluetoothDevice> = emptyList(),
    val bluetoothReceiving: Boolean = false,
    val bluetoothProgress: Int? = null,
    val message: String? = null,
    val error: String? = null
)

private class BackupDecodeException(message: String) : Exception(message)

// FC-026: exporta e importa la copia de seguridad en JSON portable vía SAF.
// FC-032: transferencia directa móvil-a-móvil por red local (servidor HTTP temporal + NSD).
// FC-033: mensajes y validaciones localizados con recursos y AndroidBackupTextProvider.
// FC-038: transferencia directa alternativa por Bluetooth RFCOMM con código de 6 dígitos.
@HiltViewModel
class InfoViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val backupRepository: BackupRepository,
    private val settingsRepository: SettingsRepository,
    private val releaseNotesSource: ReleaseNotesSource
) : ViewModel() {

    private val _state = MutableStateFlow(InfoUiState())
    val state: StateFlow<InfoUiState> = _state.asStateFlow()

    private val _transferState = MutableStateFlow(TransferUiState())
    val transferState: StateFlow<TransferUiState> = _transferState.asStateFlow()

    init {
        viewModelScope.launch {
            settingsRepository.observeTransferBluetoothMode().collect { enabled ->
                _transferState.update { current ->
                    val bluetoothActive = current.bluetoothSending ||
                        current.bluetoothDiscovering || current.bluetoothReceiving
                    if (bluetoothActive) current else current.copy(bluetoothMode = enabled)
                }
            }
        }
        checkForUpdate()
    }

    // FC-039: consulta las releases públicas y reúne las novedades de todas
    // las posteriores a la instalada; un fallo de red no interfiere con Info.
    private fun checkForUpdate() {
        viewModelScope.launch {
            try {
                val language = context.resources.configuration.locales[0].language
                    .ifBlank { "es" }
                val notice = buildUpdateNotice(
                    currentVersion = BuildConfig.VERSION_NAME,
                    releases = releaseNotesSource.fetchReleases(),
                    language = language
                ) ?: return@launch
                _state.update { it.copy(update = notice) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AppLogger.warning(
                    "InfoViewModel",
                    "No se pudo comprobar si hay una nueva versión",
                    e
                )
            }
        }
    }

    // FC-038: conserva el modo Wi-Fi/Bluetooth al rotar, cambiar de pestaña o
    // volver de los ajustes de permisos (que pueden recrear la actividad).
    fun setTransferBluetoothMode(enabled: Boolean) {
        val current = _transferState.value
        if (current.bluetoothSending || current.bluetoothDiscovering ||
            current.bluetoothReceiving
        ) {
            return
        }
        _transferState.update { it.copy(bluetoothMode = enabled) }
        viewModelScope.launch {
            settingsRepository.setTransferBluetoothMode(enabled)
        }
    }

    private var transferServer: BackupTransferServer? = null
    private var nsdRegistrar: BackupNsdRegistrar? = null
    private var nsdDiscovery: BackupNsdDiscovery? = null
    private var sendJob: Job? = null
    private var bluetoothServer: BackupBluetoothServer? = null
    private var bluetoothDiscovery: BackupBluetoothDiscovery? = null
    private var bluetoothClient: BackupBluetoothClient? = null
    private var bluetoothSendJob: Job? = null
    private var bluetoothReceiveJob: Job? = null

    fun exportTo(uri: Uri, includeDiscounts: Boolean, includeSettings: Boolean) {
        viewModelScope.launch {
            _state.value = InfoUiState(busy = true)
            try {
                val json = encodeBackup(includeDiscounts, includeSettings)
                withContext(Dispatchers.IO) {
                    val output = context.contentResolver.openOutputStream(uri, "wt")
                        ?: error(context.getString(R.string.open_destination_failed))
                    output.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                }
                _state.value = InfoUiState(message = context.getString(R.string.export_ok))
            } catch (e: Exception) {
                _state.value = InfoUiState(
                    error = context.getString(
                        R.string.export_failed,
                        e.message ?: context.getString(R.string.common_unknown)
                    )
                )
            }
        }
    }

    fun importFrom(uri: Uri) {
        viewModelScope.launch {
            _state.value = InfoUiState(busy = true)
            try {
                val json = withContext(Dispatchers.IO) {
                    val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
                        val output = ByteArrayOutputStream()
                        val buffer = ByteArray(8192)
                        var total = 0
                        while (true) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            total += read
                            if (total > BackupTransferProtocol.MAX_BACKUP_BYTES) {
                                error(context.getString(R.string.backup_too_large))
                            }
                            output.write(buffer, 0, read)
                        }
                        output.toByteArray()
                    } ?: error(context.getString(R.string.open_selected_failed))
                    String(bytes, Charsets.UTF_8)
                }
                _state.value = InfoUiState(message = decodeAndImport(json))
            } catch (e: BackupDecodeException) {
                _state.value = InfoUiState(error = e.message)
            } catch (e: Exception) {
                _state.value = InfoUiState(
                    error = context.getString(
                        R.string.import_failed,
                        e.message ?: context.getString(R.string.common_unknown)
                    )
                )
            }
        }
    }

    fun startSendTransfer(includeDiscounts: Boolean, includeSettings: Boolean) {
        val current = _transferState.value
        if (current.receiving || current.bluetoothSending || current.bluetoothDiscovering ||
            current.bluetoothReceiving
        ) {
            return
        }
        stopSendTransfer()
        stopReceiveDiscovery()
        _transferState.update {
            it.copy(
                sending = true,
                sendCode = null,
                sendUrls = emptyList(),
                message = null,
                error = null
            )
        }
        sendJob = viewModelScope.launch {
            try {
                val json = encodeBackup(includeDiscounts, includeSettings)
                if (!isActive) return@launch
                val payload = json.toByteArray(Charsets.UTF_8)
                if (payload.size > BackupTransferProtocol.MAX_BACKUP_BYTES) {
                    _transferState.update {
                        it.copy(
                            sending = false,
                            error = context.getString(R.string.transfer_too_large)
                        )
                    }
                    return@launch
                }
                val token = BackupTransferProtocol.generateCode()
                var newServer: BackupTransferServer? = null
                newServer = BackupTransferServer(
                    payload = payload,
                    token = token,
                    onServed = {
                        viewModelScope.launch(Dispatchers.Main) {
                            if (transferServer != null && transferServer === newServer) {
                                stopSendResources()
                                _transferState.update {
                                    it.copy(
                                        sending = false,
                                        sendCode = null,
                                        sendUrls = emptyList(),
                                        message = context.getString(R.string.transfer_sent_ok)
                                    )
                                }
                            }
                        }
                    },
                    onError = { error ->
                        AppLogger.warning(
                            "InfoViewModel",
                            "Error en el servidor de transferencia local",
                            error
                        )
                    }
                )
                val port = withContext(Dispatchers.IO) { newServer.start() }
                if (!isActive) {
                    newServer.stop()
                    return@launch
                }
                transferServer = newServer
                val urls = LocalNetworkAddresses.ipv4Addresses().map { host ->
                    BackupTransferProtocol.url(
                        BackupTransferEndpoint(host = host, port = port, token = token)
                    )
                }
                _transferState.update {
                    it.copy(sending = true, sendCode = token, sendUrls = urls)
                }
                val registrar = BackupNsdRegistrar(context)
                nsdRegistrar = registrar
                registrar.register(
                    serviceName = transferServiceName(),
                    port = port,
                    onError = {
                        viewModelScope.launch(Dispatchers.Main) {
                            if (transferServer === newServer && nsdRegistrar === registrar) {
                                _transferState.update {
                                    it.copy(
                                        error = context.getString(R.string.transfer_nsd_unavailable)
                                    )
                                }
                            }
                        }
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                stopSendResources()
                _transferState.update {
                    it.copy(
                        sending = false,
                        sendCode = null,
                        sendUrls = emptyList(),
                        error = context.getString(
                            R.string.transfer_send_failed,
                            e.message ?: context.getString(R.string.common_unknown)
                        )
                    )
                }
            }
        }
    }

    fun stopSendTransfer() {
        sendJob?.cancel()
        sendJob = null
        stopSendResources()
        _transferState.update {
            it.copy(
                sending = false,
                sendCode = null,
                sendUrls = emptyList(),
                message = null,
                error = null
            )
        }
    }

    /** Detiene el anuncio/búsqueda local si el usuario sale de la pantalla Info. */
    fun onScreenDisposed() {
        val current = _transferState.value
        if (current.sending) stopSendTransfer()
        if (current.discovering) stopReceiveDiscovery()
        if (current.bluetoothSending) stopBluetoothSend()
        if (current.bluetoothDiscovering) stopBluetoothDiscovery()
        if (current.bluetoothReceiving) cancelBluetoothReceive()
    }

    fun startReceiveDiscovery() {
        val current = _transferState.value
        if (current.sending || current.receiving || current.bluetoothSending ||
            current.bluetoothDiscovering || current.bluetoothReceiving
        ) {
            return
        }
        stopReceiveDiscovery()
        _transferState.update {
            it.copy(
                discovering = true,
                devices = emptyList(),
                message = null,
                error = null
            )
        }
        var discovery: BackupNsdDiscovery? = null
        discovery = BackupNsdDiscovery(
            context = context,
            onDevicesChanged = { devices ->
                _transferState.update { state ->
                    if (state.discovering) state.copy(devices = devices) else state
                }
            },
            onDiscoveryError = {
                viewModelScope.launch(Dispatchers.Main) {
                    if (nsdDiscovery === discovery) {
                        nsdDiscovery = null
                        _transferState.update {
                            it.copy(
                                discovering = false,
                                devices = emptyList(),
                                error = context.getString(R.string.transfer_discovery_failed)
                            )
                        }
                    }
                }
            }
        )
        nsdDiscovery = discovery
        discovery.start()
    }

    fun stopReceiveDiscovery() {
        val discovery = nsdDiscovery
        nsdDiscovery = null
        discovery?.stop()
        _transferState.update {
            if (it.discovering) it.copy(discovering = false, devices = emptyList()) else it
        }
    }

    // FC-038: envío por Bluetooth RFCOMM. El móvil origen queda a la escucha
    // con el código de 6 dígitos y entrega la copia una sola vez.
    fun startBluetoothSend(includeDiscounts: Boolean, includeSettings: Boolean) {
        val current = _transferState.value
        if (current.sending || current.discovering || current.receiving ||
            current.bluetoothSending || current.bluetoothDiscovering ||
            current.bluetoothReceiving
        ) {
            return
        }
        _transferState.update {
            it.copy(
                bluetoothMode = true,
                bluetoothSending = true,
                bluetoothSendCode = null,
                bluetoothProgress = null,
                message = null,
                error = null
            )
        }
        bluetoothSendJob = viewModelScope.launch {
            var server: BackupBluetoothServer? = null
            try {
                val json = encodeBackup(includeDiscounts, includeSettings)
                if (!isActive) return@launch
                val payload = json.toByteArray(Charsets.UTF_8)
                if (payload.size > BackupTransferProtocol.MAX_BACKUP_BYTES) {
                    _transferState.update {
                        it.copy(
                            bluetoothSending = false,
                            bluetoothSendCode = null,
                            bluetoothProgress = null,
                            error = context.getString(R.string.transfer_too_large)
                        )
                    }
                    return@launch
                }
                val token = BackupTransferProtocol.generateCode()
                _transferState.update {
                    if (it.bluetoothSending) it.copy(bluetoothSendCode = token) else it
                }
                val newServer = BackupBluetoothServer(
                    context = context,
                    payload = payload,
                    token = token,
                    onProgress = { sent, total -> updateBluetoothProgress(sent, total) }
                )
                server = newServer
                bluetoothServer = newServer
                val served = withContext(Dispatchers.IO) { newServer.serve() }
                if (bluetoothServer !== newServer) return@launch
                bluetoothServer = null
                if (served) {
                    _transferState.update {
                        it.copy(
                            bluetoothSending = false,
                            bluetoothSendCode = null,
                            bluetoothProgress = null,
                            message = context.getString(R.string.transfer_sent_ok)
                        )
                    }
                } else if (isActive) {
                    _transferState.update {
                        it.copy(
                            bluetoothSending = false,
                            bluetoothSendCode = null,
                            bluetoothProgress = null,
                            error = context.getString(
                                R.string.transfer_bluetooth_connection_error
                            )
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: BackupBluetoothException) {
                if (server == null || bluetoothServer === server) {
                    bluetoothServer = null
                    _transferState.update {
                        it.copy(
                            bluetoothSending = false,
                            bluetoothSendCode = null,
                            bluetoothProgress = null,
                            error = bluetoothErrorMessage(e)
                        )
                    }
                }
            } catch (e: Exception) {
                if (server == null || bluetoothServer === server) {
                    bluetoothServer = null
                    _transferState.update {
                        it.copy(
                            bluetoothSending = false,
                            bluetoothSendCode = null,
                            bluetoothProgress = null,
                            error = context.getString(
                                R.string.transfer_send_failed,
                                e.message ?: context.getString(R.string.common_unknown)
                            )
                        )
                    }
                }
            }
        }
    }

    fun stopBluetoothSend() {
        bluetoothSendJob?.cancel()
        bluetoothSendJob = null
        val server = bluetoothServer
        bluetoothServer = null
        server?.stop()
        _transferState.update {
            it.copy(
                bluetoothSending = false,
                bluetoothSendCode = null,
                bluetoothProgress = null,
                message = null,
                error = null
            )
        }
    }

    // FC-038: descubrimiento de móviles Bluetooth cercanos (emparejados y nuevos).
    fun startBluetoothDiscovery() {
        val current = _transferState.value
        if (current.sending || current.discovering || current.receiving ||
            current.bluetoothSending || current.bluetoothReceiving
        ) {
            return
        }
        stopBluetoothDiscovery()
        _transferState.update {
            it.copy(
                bluetoothMode = true,
                bluetoothDiscovering = true,
                bluetoothScanning = true,
                bluetoothDevices = emptyList(),
                bluetoothProgress = null,
                message = null,
                error = null
            )
        }
        var discovery: BackupBluetoothDiscovery? = null
        discovery = BackupBluetoothDiscovery(
            context = context,
            onDevicesChanged = { devices ->
                _transferState.update { state ->
                    if (state.bluetoothDiscovering && bluetoothDiscovery === discovery) {
                        state.copy(bluetoothDevices = devices)
                    } else {
                        state
                    }
                }
            },
            onScanningChanged = { scanning ->
                _transferState.update { state ->
                    if (state.bluetoothDiscovering && bluetoothDiscovery === discovery) {
                        state.copy(bluetoothScanning = scanning)
                    } else {
                        state
                    }
                }
            },
            onError = {
                if (bluetoothDiscovery === discovery) {
                    bluetoothDiscovery = null
                    discovery?.stop()
                    _transferState.update {
                        it.copy(
                            bluetoothDiscovering = false,
                            bluetoothScanning = false,
                            bluetoothDevices = emptyList(),
                            error = context.getString(
                                R.string.transfer_bluetooth_discovery_failed
                            )
                        )
                    }
                }
            }
        )
        bluetoothDiscovery = discovery
        discovery.start()
    }

    fun stopBluetoothDiscovery() {
        val discovery = bluetoothDiscovery
        bluetoothDiscovery = null
        discovery?.stop()
        _transferState.update {
            if (it.bluetoothDiscovering || it.bluetoothScanning) {
                it.copy(
                    bluetoothDiscovering = false,
                    bluetoothScanning = false,
                    bluetoothDevices = emptyList()
                )
            } else {
                it
            }
        }
    }

    // FC-038: conexión al móvil origen por Bluetooth y descarga/importación.
    fun connectBluetoothDevice(device: BackupBluetoothDevice, code: String) {
        val token = code.trim()
        if (token.length != BackupTransferProtocol.CODE_LENGTH || !token.all(Char::isDigit)) {
            _transferState.update {
                it.copy(error = context.getString(R.string.transfer_invalid_code))
            }
            return
        }
        val current = _transferState.value
        if (current.receiving || current.sending || current.bluetoothSending ||
            current.bluetoothReceiving || current.discovering
        ) {
            return
        }
        stopBluetoothDiscovery()
        _transferState.update {
            it.copy(
                bluetoothMode = true,
                bluetoothReceiving = true,
                bluetoothProgress = null,
                message = null,
                error = null
            )
        }
        bluetoothReceiveJob = viewModelScope.launch {
            val client = BackupBluetoothClient(
                context = context,
                onProgress = { received, total -> updateBluetoothProgress(received, total) }
            )
            bluetoothClient = client
            try {
                val bytes = withContext(Dispatchers.IO) {
                    client.fetch(device.address, token)
                }
                if (bluetoothClient !== client) return@launch
                val json = String(bytes, Charsets.UTF_8)
                val message = decodeAndImport(json)
                if (bluetoothClient !== client) return@launch
                bluetoothClient = null
                _transferState.update {
                    it.copy(
                        bluetoothReceiving = false,
                        bluetoothProgress = null,
                        message = message
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: BackupDecodeException) {
                if (bluetoothClient === client) {
                    bluetoothClient = null
                    _transferState.update {
                        it.copy(
                            bluetoothReceiving = false,
                            bluetoothProgress = null,
                            error = e.message
                        )
                    }
                }
            } catch (e: BackupTransferException) {
                if (bluetoothClient === client) {
                    bluetoothClient = null
                    _transferState.update {
                        it.copy(
                            bluetoothReceiving = false,
                            bluetoothProgress = null,
                            error = bluetoothTransferErrorMessage(e)
                        )
                    }
                }
            } catch (e: BackupBluetoothException) {
                if (bluetoothClient === client) {
                    bluetoothClient = null
                    _transferState.update {
                        it.copy(
                            bluetoothReceiving = false,
                            bluetoothProgress = null,
                            error = bluetoothErrorMessage(e)
                        )
                    }
                }
            } catch (e: Exception) {
                if (bluetoothClient === client) {
                    bluetoothClient = null
                    _transferState.update {
                        it.copy(
                            bluetoothReceiving = false,
                            bluetoothProgress = null,
                            error = context.getString(
                                R.string.transfer_receive_failed,
                                e.message ?: context.getString(R.string.common_unknown)
                            )
                        )
                    }
                }
            }
        }
    }

    fun cancelBluetoothReceive() {
        bluetoothReceiveJob?.cancel()
        bluetoothReceiveJob = null
        val client = bluetoothClient
        bluetoothClient = null
        client?.cancel()
        _transferState.update {
            it.copy(bluetoothReceiving = false, bluetoothProgress = null)
        }
    }

    private fun updateBluetoothProgress(transferred: Int, total: Int) {
        if (total <= 0) return
        val percent = ((transferred.toLong() * 100) / total).toInt().coerceIn(0, 100)
        _transferState.update { state ->
            if (!state.bluetoothSending && !state.bluetoothReceiving) {
                state
            } else if (state.bluetoothProgress == percent) {
                state
            } else {
                state.copy(bluetoothProgress = percent)
            }
        }
    }

    private fun bluetoothTransferErrorMessage(e: BackupTransferException): String = when (e.reason) {
        BackupTransferException.Reason.TOO_LARGE -> context.getString(R.string.transfer_too_large)
        BackupTransferException.Reason.BAD_CODE ->
            context.getString(R.string.transfer_bluetooth_bad_code)
        BackupTransferException.Reason.EMPTY -> context.getString(R.string.transfer_empty)
        BackupTransferException.Reason.INVALID_RESPONSE ->
            context.getString(R.string.transfer_invalid_response)
        BackupTransferException.Reason.CONNECTION ->
            context.getString(R.string.transfer_bluetooth_connection_error)
        BackupTransferException.Reason.HTTP_ERROR ->
            context.getString(R.string.transfer_bluetooth_connection_error)
    }

    private fun bluetoothErrorMessage(e: BackupBluetoothException): String {
        AppLogger.warning("FuelCompareBT", "Error Bluetooth: ${e.reason}", e.cause ?: e)
        return when (e.reason) {
            BackupBluetoothException.Reason.UNAVAILABLE ->
                context.getString(R.string.transfer_bluetooth_unavailable)
            BackupBluetoothException.Reason.DISABLED ->
                context.getString(R.string.transfer_bluetooth_enable_required)
            BackupBluetoothException.Reason.PERMISSION_DENIED ->
                context.getString(R.string.transfer_bluetooth_permission_denied)
            BackupBluetoothException.Reason.CONNECTION ->
                context.getString(R.string.transfer_bluetooth_connection_error)
            BackupBluetoothException.Reason.PAIRING_FAILED ->
                context.getString(R.string.transfer_bluetooth_pairing_failed)
            BackupBluetoothException.Reason.CANCELLED ->
                context.getString(R.string.transfer_bluetooth_cancelled)
        }
    }

    fun receiveFromDevice(device: BackupTransferDevice, code: String) {
        val token = code.trim()
        if (token.length != BackupTransferProtocol.CODE_LENGTH || !token.all(Char::isDigit)) {
            _transferState.update {
                it.copy(error = context.getString(R.string.transfer_invalid_code))
            }
            return
        }
        receiveFrom(BackupTransferEndpoint(host = device.host, port = device.port, token = token))
    }

    fun receiveFromManual(address: String) {
        val endpoint = BackupTransferProtocol.parseManualEndpoint(address)
        if (endpoint == null) {
            _transferState.update {
                it.copy(error = context.getString(R.string.transfer_invalid_address))
            }
            return
        }
        receiveFrom(endpoint)
    }

    private fun receiveFrom(endpoint: BackupTransferEndpoint) {
        val current = _transferState.value
        if (current.receiving || current.sending || current.bluetoothSending ||
            current.bluetoothDiscovering || current.bluetoothReceiving
        ) {
            return
        }
        stopReceiveDiscovery()
        _transferState.update {
            it.copy(receiving = true, devices = emptyList(), message = null, error = null)
        }
        viewModelScope.launch {
            try {
                val bytes = withContext(Dispatchers.IO) {
                    BackupTransferClient().fetch(endpoint)
                }
                val json = String(bytes, Charsets.UTF_8)
                val message = decodeAndImport(json)
                _transferState.update {
                    it.copy(receiving = false, message = message)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: BackupDecodeException) {
                _transferState.update {
                    it.copy(receiving = false, error = e.message)
                }
            } catch (e: BackupTransferException) {
                _transferState.update {
                    it.copy(receiving = false, error = transferErrorMessage(e))
                }
            } catch (e: Exception) {
                _transferState.update {
                    it.copy(
                        receiving = false,
                        error = context.getString(
                            R.string.transfer_receive_failed,
                            e.message ?: context.getString(R.string.common_unknown)
                        )
                    )
                }
            }
        }
    }

    private fun transferErrorMessage(e: BackupTransferException): String = when (e.reason) {
        BackupTransferException.Reason.TOO_LARGE -> context.getString(R.string.transfer_too_large)
        BackupTransferException.Reason.HTTP_ERROR -> if (e.httpStatus == 404) {
            context.getString(R.string.transfer_not_found)
        } else {
            context.getString(R.string.transfer_http_error, e.httpStatus ?: 0)
        }
        BackupTransferException.Reason.EMPTY -> context.getString(R.string.transfer_empty)
        BackupTransferException.Reason.INVALID_RESPONSE ->
            context.getString(R.string.transfer_invalid_response)
        BackupTransferException.Reason.CONNECTION ->
            context.getString(R.string.transfer_connection_error)
        BackupTransferException.Reason.BAD_CODE ->
            context.getString(R.string.transfer_bluetooth_bad_code)
    }

    private fun transferServiceName(): String {
        val model = Build.MODEL?.trim().orEmpty()
        return if (model.isEmpty()) "FuelCompare" else "FuelCompare ${model.take(24)}"
    }

    private fun stopSendResources() {
        nsdRegistrar?.unregister()
        nsdRegistrar = null
        transferServer?.stop()
        transferServer = null
    }

    private suspend fun encodeBackup(includeDiscounts: Boolean, includeSettings: Boolean): String =
        withContext(Dispatchers.IO) {
            val data = backupRepository.exportData(includeDiscounts, includeSettings)
            BackupCodec.encode(data)
        }

    private suspend fun decodeAndImport(json: String): String {
        val textProvider = AndroidBackupTextProvider(context)
        return when (val result = BackupCodec.decode(json, textProvider)) {
            is BackupDecodeResult.Error -> throw BackupDecodeException(result.message)
            is BackupDecodeResult.Success -> {
                val summary = withContext(Dispatchers.IO) {
                    backupRepository.importData(result.data)
                }
                context.getString(R.string.import_ok, summary.toMessage(textProvider))
            }
        }
    }

    override fun onCleared() {
        sendJob?.cancel()
        stopSendResources()
        nsdDiscovery?.stop()
        nsdDiscovery = null
        bluetoothSendJob?.cancel()
        bluetoothSendJob = null
        bluetoothServer?.stop()
        bluetoothServer = null
        bluetoothDiscovery?.stop()
        bluetoothDiscovery = null
        bluetoothReceiveJob?.cancel()
        bluetoothReceiveJob = null
        bluetoothClient?.cancel()
        bluetoothClient = null
        super.onCleared()
    }
}
