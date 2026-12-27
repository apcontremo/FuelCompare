package com.fuelcompare.data.transfer

import java.io.BufferedInputStream
import java.net.InetAddress
import java.net.Socket
import java.util.Random
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupTransferTest {

    private val loopback = InetAddress.getByName("127.0.0.1")

    @Test
    fun `genera codigo de seis digitos`() {
        val first = BackupTransferProtocol.generateCode(Random(1234))
        val second = BackupTransferProtocol.generateCode(Random(1234))

        assertEquals(6, first.length)
        assertTrue(first.all(Char::isDigit))
        assertEquals(first, second)
    }

    @Test
    fun `construye url para ipv4 e ipv6`() {
        assertEquals(
            "http://192.168.1.42:45678/backup/123456",
            BackupTransferProtocol.url(BackupTransferEndpoint("192.168.1.42", 45678, "123456"))
        )
        assertEquals(
            "http://[fe80::1]:45678/backup/123456",
            BackupTransferProtocol.url(BackupTransferEndpoint("fe80::1", 45678, "123456"))
        )
    }

    @Test
    fun `parsea direccion manual en sus formatos habituales`() {
        val expected = BackupTransferEndpoint("192.168.1.42", 45678, "123456")
        listOf(
            "192.168.1.42:45678/backup/123456",
            "192.168.1.42:45678/123456",
            "http://192.168.1.42:45678/backup/123456",
            "192.168.1.42:45678#123456",
            "http://192.168.1.42:45678#123456"
        ).forEach { raw ->
            assertEquals(raw, expected, BackupTransferProtocol.parseManualEndpoint(raw))
        }

        assertNull(BackupTransferProtocol.parseManualEndpoint(""))
        assertNull(BackupTransferProtocol.parseManualEndpoint("192.168.1.42:45678"))
        assertNull(BackupTransferProtocol.parseManualEndpoint("192.168.1.42:45678/backup/12ab56"))
    }

    @Test
    fun `sirve la copia una sola vez y el cliente la descarga`() {
        val payload = """{"format":"fuelcompare-backup","version":1}""".toByteArray()
        val served = CountDownLatch(1)
        val server = BackupTransferServer(
            payload = payload,
            token = "123456",
            bindAddress = loopback,
            onServed = { served.countDown() }
        )
        val port = server.start()
        try {
            val endpoint = BackupTransferEndpoint("127.0.0.1", port, "123456")
            val received = BackupTransferClient(2_000, 2_000).fetch(endpoint)

            assertArrayEquals(payload, received)
            assertTrue(served.await(2, TimeUnit.SECONDS))
            assertTrue(server.isServed)
            assertTrue(server.isStopped)
        } finally {
            server.stop()
        }
    }

    @Test
    fun `rechaza codigo incorrecto y sigue disponible para el correcto`() {
        val payload = "copia".toByteArray()
        val server = BackupTransferServer(
            payload = payload,
            token = "123456",
            bindAddress = loopback
        )
        val port = server.start()
        try {
            val client = BackupTransferClient(2_000, 2_000)
            val wrong = try {
                client.fetch(BackupTransferEndpoint("127.0.0.1", port, "000000"))
                null
            } catch (e: BackupTransferException) {
                e
            }

            assertNotNull(wrong)
            assertEquals(BackupTransferException.Reason.HTTP_ERROR, wrong!!.reason)
            assertEquals(404, wrong.httpStatus)
            assertFalse(server.isStopped)

            val received = client.fetch(BackupTransferEndpoint("127.0.0.1", port, "123456"))
            assertArrayEquals(payload, received)
        } finally {
            server.stop()
        }
    }

    @Test
    fun `servidor rechaza metodos distintos de GET sin consumir la copia`() {
        val payload = "copia".toByteArray()
        val server = BackupTransferServer(
            payload = payload,
            token = "123456",
            bindAddress = loopback
        )
        val port = server.start()
        try {
            val rawResponse = Socket(loopback, port).use { socket ->
                socket.soTimeout = 2_000
                val request = "POST /backup/123456 HTTP/1.1\r\nHost: 127.0.0.1\r\nContent-Length: 0\r\n\r\n"
                socket.getOutputStream().write(request.toByteArray(Charsets.US_ASCII))
                socket.getOutputStream().flush()
                val input = BufferedInputStream(socket.getInputStream())
                readHttpLine(input)
            }

            assertTrue(rawResponse.orEmpty().startsWith("HTTP/1.1 405"))
            assertFalse(server.isStopped)
            val received = BackupTransferClient(2_000, 2_000)
                .fetch(BackupTransferEndpoint("127.0.0.1", port, "123456"))
            assertArrayEquals(payload, received)
        } finally {
            server.stop()
        }
    }

    @Test
    fun `cliente rechaza copia que supera el tamano maximo`() {
        val server = BackupTransferServer(
            payload = ByteArray(2048) { 1 },
            token = "123456",
            bindAddress = loopback
        )
        val port = server.start()
        try {
            val error = try {
                BackupTransferClient(2_000, 2_000).fetch(
                    BackupTransferEndpoint("127.0.0.1", port, "123456"),
                    maxBytes = 1024
                )
                null
            } catch (e: BackupTransferException) {
                e
            }

            assertNotNull(error)
            assertEquals(BackupTransferException.Reason.TOO_LARGE, error!!.reason)
        } finally {
            server.stop()
        }
    }
}
