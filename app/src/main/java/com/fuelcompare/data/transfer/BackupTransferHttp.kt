package com.fuelcompare.data.transfer

import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.atomic.AtomicBoolean

// FC-032: servidor HTTP temporal de una sola descarga y cliente raw para la
// transferencia local. Se usa Socket directo para no depender de servicios de
// Google ni abrir cleartext global en el manifiesto.

class BackupTransferException(
    val reason: Reason,
    val httpStatus: Int? = null,
    cause: Throwable? = null
) : Exception(reason.name, cause) {
    enum class Reason {
        CONNECTION,
        INVALID_RESPONSE,
        HTTP_ERROR,
        TOO_LARGE,
        EMPTY,
        BAD_CODE
    }
}

class BackupTransferServer(
    private val payload: ByteArray,
    private val token: String,
    private val port: Int = 0,
    private val bindAddress: InetAddress? = null,
    private val onServed: (() -> Unit)? = null,
    private val onError: ((Throwable) -> Unit)? = null
) {
    private val stopped = AtomicBoolean(false)
    private val served = AtomicBoolean(false)

    @Volatile
    private var serverSocket: ServerSocket? = null
    private var acceptThread: Thread? = null

    var boundPort: Int = -1
        private set

    val isStopped: Boolean get() = stopped.get()
    val isServed: Boolean get() = served.get()

    fun start(): Int {
        check(serverSocket == null) { "Server already started" }
        check(!stopped.get()) { "Server already stopped" }
        val socket = ServerSocket()
        try {
            socket.reuseAddress = true
            socket.bind(InetSocketAddress(bindAddress, port))
        } catch (e: Exception) {
            runCatching { socket.close() }
            throw e
        }
        serverSocket = socket
        boundPort = socket.localPort
        acceptThread = Thread({ acceptLoop(socket) }, "FuelCompareBackupServer").apply {
            isDaemon = true
            start()
        }
        return boundPort
    }

    private fun acceptLoop(socket: ServerSocket) {
        while (!stopped.get()) {
            val client = try {
                socket.accept()
            } catch (e: Exception) {
                if (!stopped.get()) onError?.invoke(e)
                break
            }
            try {
                handleClient(client)
            } catch (e: Exception) {
                if (!stopped.get()) onError?.invoke(e)
            } finally {
                runCatching { client.close() }
            }
            if (served.get()) break
        }
        runCatching { socket.close() }
    }

    private fun handleClient(client: Socket) {
        client.soTimeout = READ_TIMEOUT_MS
        val input = BufferedInputStream(client.getInputStream())
        val requestLine = readHttpLine(input) ?: return
        var headerCount = 0
        while (headerCount < MAX_HEADERS) {
            val line = readHttpLine(input) ?: break
            if (line.isEmpty()) break
            headerCount++
        }
        val parts = requestLine.split(' ', limit = 3)
        val method = parts.getOrNull(0)
        val target = parts.getOrNull(1)
        val output = client.getOutputStream()
        val expectedPath = BackupTransferProtocol.requestPath(token)
        when {
            method != "GET" -> writeResponse(
                output,
                status = 405,
                reason = "Method Not Allowed",
                contentType = "text/plain; charset=utf-8",
                body = "Method Not Allowed".toByteArray(Charsets.UTF_8)
            )
            target != expectedPath -> writeResponse(
                output,
                status = 404,
                reason = "Not Found",
                contentType = "text/plain; charset=utf-8",
                body = "Not Found".toByteArray(Charsets.UTF_8)
            )
            else -> {
                writeResponse(
                    output,
                    status = 200,
                    reason = "OK",
                    contentType = "application/json; charset=utf-8",
                    body = payload
                )
                if (served.compareAndSet(false, true)) {
                    stop()
                    onServed?.invoke()
                }
            }
        }
    }

    private fun writeResponse(
        output: java.io.OutputStream,
        status: Int,
        reason: String,
        contentType: String,
        body: ByteArray
    ) {
        val headers = buildString {
            append("HTTP/1.1 ").append(status).append(' ').append(reason).append("\r\n")
            append("Content-Type: ").append(contentType).append("\r\n")
            append("Content-Length: ").append(body.size).append("\r\n")
            append("Cache-Control: no-store\r\n")
            append("Connection: close\r\n")
            append("\r\n")
        }
        output.write(headers.toByteArray(Charsets.ISO_8859_1))
        output.write(body)
        output.flush()
    }

    fun stop() {
        if (!stopped.compareAndSet(false, true)) return
        runCatching { serverSocket?.close() }
        serverSocket = null
    }

    private companion object {
        const val READ_TIMEOUT_MS = 10_000
        const val MAX_HEADERS = 100
    }
}

class BackupTransferClient(
    private val connectTimeoutMs: Int = 5_000,
    private val readTimeoutMs: Int = 20_000
) {
    fun fetch(
        endpoint: BackupTransferEndpoint,
        maxBytes: Int = BackupTransferProtocol.MAX_BACKUP_BYTES
    ): ByteArray {
        try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(endpoint.host, endpoint.port), connectTimeoutMs)
                socket.soTimeout = readTimeoutMs
                val output = socket.getOutputStream()
                val hostHeader = BackupTransferProtocol.formatHost(endpoint.host)
                val request = buildString {
                    append("GET ").append(BackupTransferProtocol.requestPath(endpoint.token))
                        .append(" HTTP/1.1\r\n")
                    append("Host: ").append(hostHeader).append(':').append(endpoint.port).append("\r\n")
                    append("Accept: application/json\r\n")
                    append("Connection: close\r\n")
                    append("\r\n")
                }
                output.write(request.toByteArray(Charsets.US_ASCII))
                output.flush()

                val input = BufferedInputStream(socket.getInputStream())
                val statusLine = try {
                    readHttpLine(input)
                } catch (e: IOException) {
                    throw BackupTransferException(
                        BackupTransferException.Reason.INVALID_RESPONSE,
                        cause = e
                    )
                } ?: throw BackupTransferException(BackupTransferException.Reason.INVALID_RESPONSE)
                val status = statusLine.split(' ', limit = 3)
                    .getOrNull(1)
                    ?.toIntOrNull()
                    ?: throw BackupTransferException(BackupTransferException.Reason.INVALID_RESPONSE)
                if (status != 200) {
                    throw BackupTransferException(
                        BackupTransferException.Reason.HTTP_ERROR,
                        httpStatus = status
                    )
                }

                var contentLength: Int? = null
                while (true) {
                    val line = try {
                        readHttpLine(input)
                    } catch (e: IOException) {
                        throw BackupTransferException(
                            BackupTransferException.Reason.INVALID_RESPONSE,
                            cause = e
                        )
                    } ?: throw BackupTransferException(BackupTransferException.Reason.INVALID_RESPONSE)
                    if (line.isEmpty()) break
                    val separator = line.indexOf(':')
                    if (separator > 0 &&
                        line.substring(0, separator).trim().equals("Content-Length", ignoreCase = true)
                    ) {
                        contentLength = line.substring(separator + 1).trim().toIntOrNull()
                            ?: throw BackupTransferException(BackupTransferException.Reason.INVALID_RESPONSE)
                    }
                }
                if (contentLength != null && contentLength > maxBytes) {
                    throw BackupTransferException(BackupTransferException.Reason.TOO_LARGE)
                }
                if (contentLength != null && contentLength < 0) {
                    throw BackupTransferException(BackupTransferException.Reason.INVALID_RESPONSE)
                }

                val result = ByteArrayOutputStream()
                val buffer = ByteArray(8 * 1024)
                var total = 0
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    total += read
                    if (total > maxBytes) {
                        throw BackupTransferException(BackupTransferException.Reason.TOO_LARGE)
                    }
                    result.write(buffer, 0, read)
                }
                if (contentLength != null && total != contentLength) {
                    throw BackupTransferException(BackupTransferException.Reason.INVALID_RESPONSE)
                }
                if (total == 0) {
                    throw BackupTransferException(BackupTransferException.Reason.EMPTY)
                }
                return result.toByteArray()
            }
        } catch (e: BackupTransferException) {
            throw e
        } catch (e: Exception) {
            throw BackupTransferException(BackupTransferException.Reason.CONNECTION, cause = e)
        }
    }
}

internal fun readHttpLine(input: InputStream, maxLength: Int = 8192): String? {
    val bytes = ByteArrayOutputStream()
    while (true) {
        val value = input.read()
        if (value < 0) {
            if (bytes.size() == 0) return null
            return bytes.toByteArray().toString(Charsets.ISO_8859_1)
        }
        if (value == '\n'.code) {
            val line = bytes.toByteArray()
            val length = if (line.isNotEmpty() && line.last() == '\r'.code.toByte()) {
                line.size - 1
            } else {
                line.size
            }
            return String(line, 0, length, Charsets.ISO_8859_1)
        }
        if (bytes.size() >= maxLength) throw IOException("HTTP line too long")
        bytes.write(value)
    }
}
