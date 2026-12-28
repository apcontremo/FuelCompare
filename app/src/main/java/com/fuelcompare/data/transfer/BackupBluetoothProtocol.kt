package com.fuelcompare.data.transfer

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID

// FC-038: protocolo de transferencia directa por Bluetooth (RFCOMM) entre
// móviles, reutilizando el JSON v1, el código de 6 dígitos y el límite de 10 MB.
object BackupBluetoothProtocol {
    const val SERVICE_NAME = "FuelCompare"
    val SERVICE_UUID: UUID = UUID.fromString("5f6e7c1a-2b3d-4c5e-8f90-1a2b3c4d5e6f")

    private const val REQUEST = "FCBT1"
    private const val OK = "FCOK1"
    private const val ERROR = "FCER1"
    private const val MAX_LINE_LENGTH = 128
    private const val BUFFER_SIZE = 8 * 1024

    /**
     * Atiende una conexión entrante: valida la petición y el código, responde
     * con la longitud de la copia y envía el contenido. Devuelve true solo si
     * la copia se envió completa.
     */
    fun serve(
        input: InputStream,
        output: OutputStream,
        payload: ByteArray,
        token: String,
        maxBytes: Int = BackupTransferProtocol.MAX_BACKUP_BYTES,
        onProgress: (sent: Int, total: Int) -> Unit = { _, _ -> }
    ): Boolean {
        val request = try {
            readProtocolLine(input)
        } catch (e: IOException) {
            return false
        } ?: return false
        val parts = request.split(' ', limit = 2)
        val code = if (parts.size == 2 && parts[0] == REQUEST) parts[1].trim() else null
        if (code == null || code.length != BackupTransferProtocol.CODE_LENGTH ||
            !code.all(Char::isDigit)
        ) {
            writeErrorQuietly(output, "BAD_REQUEST")
            return false
        }
        if (code != token) {
            writeErrorQuietly(output, "BAD_CODE")
            return false
        }
        if (payload.isEmpty()) {
            writeErrorQuietly(output, "EMPTY")
            return false
        }
        if (payload.size > maxBytes) {
            writeErrorQuietly(output, "TOO_LARGE")
            return false
        }
        return try {
            writeLine(output, "$OK ${payload.size}")
            var offset = 0
            while (offset < payload.size) {
                val chunk = minOf(BUFFER_SIZE, payload.size - offset)
                output.write(payload, offset, chunk)
                offset += chunk
                onProgress(offset, payload.size)
            }
            output.flush()
            true
        } catch (e: IOException) {
            false
        }
    }

    /**
     * Conecta lógicamente con el móvil origen enviando el código y descarga la
     * copia con el tamaño anunciado. Lanza [BackupTransferException] con el
     * motivo concreto para poder mostrar un error claro.
     */
    fun fetch(
        input: InputStream,
        output: OutputStream,
        token: String,
        maxBytes: Int = BackupTransferProtocol.MAX_BACKUP_BYTES,
        onProgress: (received: Int, total: Int) -> Unit = { _, _ -> }
    ): ByteArray {
        try {
            writeLine(output, "$REQUEST $token")
        } catch (e: IOException) {
            throw BackupTransferException(BackupTransferException.Reason.CONNECTION, cause = e)
        }
        val response = try {
            readProtocolLine(input)
        } catch (e: IOException) {
            throw BackupTransferException(BackupTransferException.Reason.INVALID_RESPONSE, cause = e)
        } ?: throw BackupTransferException(BackupTransferException.Reason.CONNECTION)
        val parts = response.trim().split(' ', limit = 2)
        when (parts.getOrNull(0)) {
            OK -> {
                val length = parts.getOrNull(1)?.trim()?.toIntOrNull()
                    ?: throw BackupTransferException(BackupTransferException.Reason.INVALID_RESPONSE)
                if (length > maxBytes) {
                    throw BackupTransferException(BackupTransferException.Reason.TOO_LARGE)
                }
                if (length == 0) {
                    throw BackupTransferException(BackupTransferException.Reason.EMPTY)
                }
                if (length < 0) {
                    throw BackupTransferException(BackupTransferException.Reason.INVALID_RESPONSE)
                }
                val result = ByteArray(length)
                var total = 0
                try {
                    while (total < length) {
                        val read = input.read(result, total, minOf(BUFFER_SIZE, length - total))
                        if (read < 0) {
                            throw BackupTransferException(
                                BackupTransferException.Reason.CONNECTION
                            )
                        }
                        total += read
                        onProgress(total, length)
                    }
                } catch (e: IOException) {
                    throw BackupTransferException(
                        BackupTransferException.Reason.CONNECTION,
                        cause = e
                    )
                }
                return result
            }
            ERROR -> {
                when (parts.getOrNull(1)?.trim()) {
                    "BAD_CODE" -> throw BackupTransferException(
                        BackupTransferException.Reason.BAD_CODE
                    )
                    "TOO_LARGE" -> throw BackupTransferException(
                        BackupTransferException.Reason.TOO_LARGE
                    )
                    "EMPTY" -> throw BackupTransferException(
                        BackupTransferException.Reason.EMPTY
                    )
                    else -> throw BackupTransferException(
                        BackupTransferException.Reason.INVALID_RESPONSE
                    )
                }
            }
            else -> throw BackupTransferException(BackupTransferException.Reason.INVALID_RESPONSE)
        }
    }

    private fun writeErrorQuietly(output: OutputStream, reason: String) {
        try {
            writeLine(output, "$ERROR $reason")
        } catch (e: IOException) {
            // El cliente ya no escucha; no hay nada más que hacer.
        }
    }

    private fun writeLine(output: OutputStream, line: String) {
        output.write((line + "\n").toByteArray(Charsets.US_ASCII))
        output.flush()
    }

    private fun readProtocolLine(input: InputStream): String? {
        val bytes = ByteArrayOutputStream()
        while (true) {
            val value = input.read()
            if (value < 0) {
                if (bytes.size() == 0) return null
                return String(bytes.toByteArray(), Charsets.US_ASCII)
            }
            if (value == '\n'.code) {
                return String(bytes.toByteArray(), Charsets.US_ASCII).trimEnd('\r')
            }
            if (bytes.size() >= MAX_LINE_LENGTH) throw IOException("Bluetooth line too long")
            bytes.write(value)
        }
    }
}
