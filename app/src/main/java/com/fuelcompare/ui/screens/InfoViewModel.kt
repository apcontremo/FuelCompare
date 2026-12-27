package com.fuelcompare.ui.screens

import android.content.Context
import android.net.Uri
import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fuelcompare.R
import com.fuelcompare.data.backup.AndroidBackupTextProvider
import com.fuelcompare.data.backup.BackupCodec
import com.fuelcompare.data.backup.BackupDecodeResult
import com.fuelcompare.data.repository.BackupRepository
import com.fuelcompare.data.transfer.BackupNsdDiscovery
import com.fuelcompare.data.transfer.BackupNsdRegistrar
import com.fuelcompare.data.transfer.BackupTransferClient
import com.fuelcompare.data.transfer.BackupTransferDevice
import com.fuelcompare.data.transfer.BackupTransferEndpoint
import com.fuelcompare.data.transfer.BackupTransferException
import com.fuelcompare.data.transfer.BackupTransferProtocol
import com.fuelcompare.data.transfer.BackupTransferServer
import com.fuelcompare.data.transfer.LocalNetworkAddresses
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
    val error: String? = null
)

data class TransferUiState(
    val sending: Boolean = false,
    val sendCode: String? = null,
    val sendUrls: List<String> = emptyList(),
    val discovering: Boolean = false,
    val devices: List<BackupTransferDevice> = emptyList(),
    val receiving: Boolean = false,
    val message: String? = null,
    val error: String? = null
)

private class BackupDecodeException(message: String) : Exception(message)

// FC-026: exporta e importa la copia de seguridad en JSON portable vía SAF.
// FC-032: transferencia directa móvil-a-móvil por red local (servidor HTTP temporal + NSD).
// FC-033: mensajes y validaciones localizados con recursos y AndroidBackupTextProvider.
@HiltViewModel
class InfoViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val backupRepository: BackupRepository
) : ViewModel() {

    private val _state = MutableStateFlow(InfoUiState())
    val state: StateFlow<InfoUiState> = _state.asStateFlow()

    private val _transferState = MutableStateFlow(TransferUiState())
    val transferState: StateFlow<TransferUiState> = _transferState.asStateFlow()

    private var transferServer: BackupTransferServer? = null
    private var nsdRegistrar: BackupNsdRegistrar? = null
    private var nsdDiscovery: BackupNsdDiscovery? = null
    private var sendJob: Job? = null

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
        if (_transferState.value.receiving) return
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
        if (_transferState.value.sending) stopSendTransfer()
        if (_transferState.value.discovering) stopReceiveDiscovery()
    }

    fun startReceiveDiscovery() {
        val current = _transferState.value
        if (current.sending || current.receiving) return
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
        if (current.receiving || current.sending) return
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
        super.onCleared()
    }
}
