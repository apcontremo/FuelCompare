package com.fuelcompare.ui.screens

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fuelcompare.R
import com.fuelcompare.data.backup.AndroidBackupTextProvider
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
// FC-033: mensajes y validaciones localizados con recursos y AndroidBackupTextProvider.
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
                            if (total > MAX_BACKUP_BYTES) {
                                error(context.getString(R.string.backup_too_large))
                            }
                            output.write(buffer, 0, read)
                        }
                        output.toByteArray()
                    } ?: error(context.getString(R.string.open_selected_failed))
                    String(bytes, Charsets.UTF_8)
                }
                val textProvider = AndroidBackupTextProvider(context)
                when (val result = BackupCodec.decode(json, textProvider)) {
                    is BackupDecodeResult.Error -> {
                        _state.value = InfoUiState(error = result.message)
                    }

                    is BackupDecodeResult.Success -> {
                        val summary = withContext(Dispatchers.IO) {
                            backupRepository.importData(result.data)
                        }
                        _state.value = InfoUiState(
                            message = context.getString(
                                R.string.import_ok,
                                summary.toMessage(textProvider)
                            )
                        )
                    }
                }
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

    private companion object {
        const val MAX_BACKUP_BYTES = 10 * 1024 * 1024
    }
}
