package com.fuelcompare.ui.screens

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fuelcompare.data.backup.BackupCodec
import com.fuelcompare.data.backup.BackupDecodeResult
import com.fuelcompare.data.repository.BackupRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class InfoUiState(
    val busy: Boolean = false,
    val message: String? = null,
    val error: String? = null
)

// FC-026: exporta e importa la copia de seguridad en JSON portable vía SAF.
@HiltViewModel
class InfoViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val backupRepository: BackupRepository
) : ViewModel() {

    private val _state = MutableStateFlow(InfoUiState())
    val state: StateFlow<InfoUiState> = _state.asStateFlow()

    fun exportTo(uri: Uri, includeDiscounts: Boolean, includeSettings: Boolean) {
        viewModelScope.launch {
            _state.value = InfoUiState(busy = true)
            try {
                val json = withContext(Dispatchers.IO) {
                    val data = backupRepository.exportData(includeDiscounts, includeSettings)
                    BackupCodec.encode(data)
                }
                withContext(Dispatchers.IO) {
                    val output = context.contentResolver.openOutputStream(uri, "wt")
                        ?: error("No se pudo abrir el archivo de destino.")
                    output.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                }
                _state.value = InfoUiState(message = "Copia exportada correctamente.")
            } catch (e: Exception) {
                _state.value = InfoUiState(
                    error = "No se pudo exportar: ${e.message ?: "error desconocido"}"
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
                            if (total > MAX_BACKUP_BYTES) {
                                error("El archivo supera el tamaño máximo permitido (10 MB).")
                            }
                            output.write(buffer, 0, read)
                        }
                        output.toByteArray()
                    } ?: error("No se pudo abrir el archivo seleccionado.")
                    String(bytes, Charsets.UTF_8)
                }
                when (val result = BackupCodec.decode(json)) {
                    is BackupDecodeResult.Error -> {
                        _state.value = InfoUiState(error = result.message)
                    }

                    is BackupDecodeResult.Success -> {
                        val summary = withContext(Dispatchers.IO) {
                            backupRepository.importData(result.data)
                        }
                        _state.value = InfoUiState(
                            message = "Importación completada:\n${summary.toMessage()}"
                        )
                    }
                }
            } catch (e: Exception) {
                _state.value = InfoUiState(
                    error = "No se pudo importar: ${e.message ?: "error desconocido"}"
                )
            }
        }
    }

    private companion object {
        const val MAX_BACKUP_BYTES = 10 * 1024 * 1024
    }
}
