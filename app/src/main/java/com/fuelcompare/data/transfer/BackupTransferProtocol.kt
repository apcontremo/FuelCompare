package com.fuelcompare.data.transfer

import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.URI
import java.security.SecureRandom
import java.util.Collections
import java.util.Random

// FC-032: protocolo común de transferencia directa de la copia entre móviles
// por la red local (HTTP temporal + anuncio NSD), sin backend ni PC.
object BackupTransferProtocol {
    const val SERVICE_TYPE = "_fuelcompare._tcp."
    const val CODE_LENGTH = 6
    const val MAX_BACKUP_BYTES = 10 * 1024 * 1024
    private const val PATH_PREFIX = "/backup/"

    fun generateCode(random: Random = SecureRandom()): String =
        buildString(CODE_LENGTH) {
            repeat(CODE_LENGTH) { append(random.nextInt(10)) }
        }

    fun requestPath(token: String): String = "$PATH_PREFIX$token"

    fun url(endpoint: BackupTransferEndpoint): String =
        "http://${formatHost(endpoint.host)}:${endpoint.port}${requestPath(endpoint.token)}"

    fun formatHost(host: String): String {
        val clean = host.removeSurrounding("[", "]")
        return if (clean.contains(':')) "[$clean]" else clean
    }

    fun parseManualEndpoint(raw: String): BackupTransferEndpoint? {
        val input = raw.trim()
        if (input.isEmpty()) return null
        val hash = input.indexOf('#')
        val base = if (hash >= 0) input.substring(0, hash) else input
        val fragmentToken = if (hash >= 0) {
            input.substring(hash + 1).substringBefore('/').substringBefore('?').trim()
        } else {
            null
        }
        val candidate = when {
            base.startsWith("http://", ignoreCase = true) -> {
                if (fragmentToken != null) {
                    "${base.trimEnd('/')}$PATH_PREFIX$fragmentToken"
                } else {
                    base
                }
            }
            fragmentToken != null -> "http://${base.trimEnd('/')}$PATH_PREFIX$fragmentToken"
            else -> "http://$base"
        }
        val uri = try {
            URI(candidate)
        } catch (e: Exception) {
            return null
        }
        val host = uri.host
            ?.removeSurrounding("[", "]")
            ?.takeIf { it.isNotBlank() }
            ?: return null
        val port = uri.port.takeIf { it in 1..65535 } ?: return null
        val path = uri.path.orEmpty()
        val token = when {
            path.startsWith(PATH_PREFIX) -> path.removePrefix(PATH_PREFIX).substringBefore('/')
            path.startsWith("/") -> path.removePrefix("/").substringBefore('/')
            else -> ""
        }.takeIf { it.length == CODE_LENGTH && it.all(Char::isDigit) }
            ?: fragmentToken?.takeIf { it.length == CODE_LENGTH && it.all(Char::isDigit) }
            ?: return null
        return BackupTransferEndpoint(host = host, port = port, token = token)
    }
}

data class BackupTransferEndpoint(
    val host: String,
    val port: Int,
    val token: String
)

object LocalNetworkAddresses {
    /** Direcciones IPv4 privadas/ligadas a la red local, para mostrar la alternativa manual. */
    fun ipv4Addresses(): List<String> = try {
        Collections.list(NetworkInterface.getNetworkInterfaces())
            .filter { it.isUp && !it.isLoopback }
            .flatMap { Collections.list(it.inetAddresses) }
            .filterIsInstance<Inet4Address>()
            .filter { !it.isLoopbackAddress && it.isSiteLocalAddress }
            .mapNotNull { it.hostAddress }
            .distinct()
    } catch (e: Exception) {
        emptyList()
    }
}
