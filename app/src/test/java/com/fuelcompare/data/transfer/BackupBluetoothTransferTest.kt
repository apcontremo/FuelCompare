package com.fuelcompare.data.transfer

import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.atomic.AtomicReference
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupBluetoothTransferTest {

    private val loopback = InetAddress.getByName("127.0.0.1")

    @Test
    fun `expone uuid y nombre de servicio estables`() {
        assertEquals("FuelCompare", BackupBluetoothProtocol.SERVICE_NAME)
        assertEquals(
            "5f6e7c1a-2b3d-4c5e-8f90-1a2b3c4d5e6f",
            BackupBluetoothProtocol.SERVICE_UUID.toString()
        )
    }

    @Test
    fun `sirve y descarga la copia completa con progreso`() {
        val payload = ByteArray(20 * 1024) { index -> (index % 251).toByte() }
        val uploadProgress = mutableListOf<Int>()
        val downloadProgress = mutableListOf<Int>()
        val served = runExchange(
            serverAction = { input, output ->
                BackupBluetoothProtocol.serve(
                    input = input,
                    output = output,
                    payload = payload,
                    token = "123456",
                    onProgress = { sent, _ -> uploadProgress.add(sent) }
                )
            },
            clientAction = { input, output ->
                val received = BackupBluetoothProtocol.fetch(
                    input = input,
                    output = output,
                    token = "123456",
                    onProgress = { receivedBytes, _ -> downloadProgress.add(receivedBytes) }
                )
                assertArrayEquals(payload, received)
            }
        )

        assertEquals(true, served)
        assertEquals(payload.size, uploadProgress.last())
        assertEquals(payload.size, downloadProgress.last())
        assertTrue(downloadProgress.zipWithNext().all { (a, b) -> b > a })
    }

    @Test
    fun `rechaza codigo incorrecto y sigue disponible para el correcto`() {
        val payload = "copia".toByteArray()
        val server = ServerSocket(0, 5, loopback)
        val thread = Thread {
            server.use { listener ->
                listener.accept().use { socket ->
                    val ok = BackupBluetoothProtocol.serve(
                        socket.getInputStream(),
                        socket.getOutputStream(),
                        payload,
                        "123456"
                    )
                    assertFalse(ok)
                }
                listener.accept().use { socket ->
                    val ok = BackupBluetoothProtocol.serve(
                        socket.getInputStream(),
                        socket.getOutputStream(),
                        payload,
                        "123456"
                    )
                    assertTrue(ok)
                }
            }
        }.apply {
            isDaemon = true
            start()
        }
        try {
            val wrong = try {
                Socket(loopback, server.localPort).use { socket ->
                    BackupBluetoothProtocol.fetch(
                        socket.getInputStream(),
                        socket.getOutputStream(),
                        "000000"
                    )
                }
                null
            } catch (e: BackupTransferException) {
                e
            }

            assertNotNull(wrong)
            assertEquals(BackupTransferException.Reason.BAD_CODE, wrong!!.reason)

            val received = Socket(loopback, server.localPort).use { socket ->
                BackupBluetoothProtocol.fetch(
                    socket.getInputStream(),
                    socket.getOutputStream(),
                    "123456"
                )
            }
            assertArrayEquals(payload, received)
        } finally {
            runCatching { server.close() }
            thread.join(3_000)
        }
    }

    @Test
    fun `rechaza peticion malformada sin consumir la copia`() {
        val served = runExchange(
            serverAction = { input, output ->
                BackupBluetoothProtocol.serve(
                    input = input,
                    output = output,
                    payload = "copia".toByteArray(),
                    token = "123456"
                )
            },
            clientAction = { input, output ->
                output.write("HOLA\n".toByteArray(Charsets.US_ASCII))
                output.flush()
                val text = BufferedReader(InputStreamReader(input)).readLine()
                assertEquals("FCER1 BAD_REQUEST", text)
            }
        )
        assertEquals(false, served)
    }

    @Test
    fun `cliente rechaza copia que supera el tamano maximo`() {
        val error = try {
            runExchange(
                serverAction = { input, output ->
                    BackupBluetoothProtocol.serve(
                        input = input,
                        output = output,
                        payload = ByteArray(2048) { 1 },
                        token = "123456"
                    )
                },
                clientAction = { input, output ->
                    BackupBluetoothProtocol.fetch(
                        input = input,
                        output = output,
                        token = "123456",
                        maxBytes = 1024
                    )
                }
            )
            null
        } catch (e: BackupTransferException) {
            e
        }

        assertNotNull(error)
        assertEquals(BackupTransferException.Reason.TOO_LARGE, error!!.reason)
    }

    @Test
    fun `cliente rechaza copia vacia`() {
        val error = try {
            runExchange(
                serverAction = { input, output ->
                    BackupBluetoothProtocol.serve(
                        input = input,
                        output = output,
                        payload = ByteArray(0),
                        token = "123456"
                    )
                },
                clientAction = { input, output ->
                    BackupBluetoothProtocol.fetch(input, output, token = "123456")
                }
            )
            null
        } catch (e: BackupTransferException) {
            e
        }

        assertNotNull(error)
        assertEquals(BackupTransferException.Reason.EMPTY, error!!.reason)
    }

    @Test
    fun `cliente detecta respuesta truncada`() {
        val error = try {
            runExchange(
                serverAction = { _, output ->
                    output.write("FCOK1 10\n".toByteArray(Charsets.US_ASCII))
                    output.write(byteArrayOf(1, 2, 3))
                    output.flush()
                },
                clientAction = { input, output ->
                    BackupBluetoothProtocol.fetch(input, output, token = "123456")
                }
            )
            null
        } catch (e: BackupTransferException) {
            e
        }

        assertNotNull(error)
        assertEquals(BackupTransferException.Reason.CONNECTION, error!!.reason)
    }

    @Test
    fun `cliente detecta longitud negativa`() {
        val error = try {
            runExchange(
                serverAction = { _, output ->
                    output.write("FCOK1 -1\n".toByteArray(Charsets.US_ASCII))
                    output.flush()
                },
                clientAction = { input, output ->
                    BackupBluetoothProtocol.fetch(input, output, token = "123456")
                }
            )
            null
        } catch (e: BackupTransferException) {
            e
        }

        assertNotNull(error)
        assertEquals(BackupTransferException.Reason.INVALID_RESPONSE, error!!.reason)
    }

    private fun runExchange(
        serverAction: (InputStream, OutputStream) -> Any?,
        clientAction: (InputStream, OutputStream) -> Unit
    ): Any? {
        val server = ServerSocket(0, 1, loopback)
        val serverResult = AtomicReference<Any?>()
        val serverError = AtomicReference<Throwable?>()
        val thread = Thread {
            try {
                server.accept().use { socket ->
                    serverResult.set(serverAction(socket.getInputStream(), socket.getOutputStream()))
                }
            } catch (e: Throwable) {
                serverError.set(e)
            }
        }.apply {
            isDaemon = true
            start()
        }
        var clientError: Throwable? = null
        try {
            Socket(loopback, server.localPort).use { socket ->
                clientAction(socket.getInputStream(), socket.getOutputStream())
            }
        } catch (e: Throwable) {
            clientError = e
        } finally {
            runCatching { server.close() }
        }
        thread.join(3_000)
        serverError.get()?.let { throw it }
        clientError?.let { throw it }
        return serverResult.get()
    }
}
