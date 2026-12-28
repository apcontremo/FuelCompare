package com.fuelcompare.data.transfer

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothServerSocket
import android.bluetooth.BluetoothSocket
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import java.io.IOException
import java.util.concurrent.atomic.AtomicBoolean

// FC-038: transporte Bluetooth clásico (RFCOMM) para transferir la copia sin
// Wi-Fi ni punto de acceso compartido. Usa un socket seguro vinculado al UUID
// de la app y reutiliza el protocolo de BackupBluetoothProtocol.

data class BackupBluetoothDevice(
    val name: String,
    val address: String,
    val bonded: Boolean
)

class BackupBluetoothException(
    val reason: Reason,
    cause: Throwable? = null
) : Exception(reason.name, cause) {
    enum class Reason {
        UNAVAILABLE,
        DISABLED,
        PERMISSION_DENIED,
        CONNECTION,
        PAIRING_FAILED,
        CANCELLED
    }
}

object BackupBluetoothPermissions {
    fun requiredPermissions(): Array<String> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_ADVERTISE
            )
        } else {
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }

    fun missingPermissions(context: Context): List<String> =
        requiredPermissions().filter {
            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
        }
}

private fun Context.bluetoothAdapterOrNull(): BluetoothAdapter? =
    (applicationContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter

class BackupBluetoothServer(
    context: Context,
    private val payload: ByteArray,
    private val token: String,
    private val onProgress: (sent: Int, total: Int) -> Unit = { _, _ -> }
) {
    private val appContext = context.applicationContext
    private val stopped = AtomicBoolean(false)
    private val served = AtomicBoolean(false)

    @Volatile
    private var serverSocket: BluetoothServerSocket? = null

    @Volatile
    private var activeSocket: BluetoothSocket? = null

    val isStopped: Boolean get() = stopped.get()

    @SuppressLint("MissingPermission")
    fun serve(): Boolean {
        val adapter = appContext.bluetoothAdapterOrNull()
            ?: throw BackupBluetoothException(BackupBluetoothException.Reason.UNAVAILABLE)
        val enabled = try {
            adapter.isEnabled
        } catch (e: SecurityException) {
            throw BackupBluetoothException(
                BackupBluetoothException.Reason.PERMISSION_DENIED,
                e
            )
        }
        if (!enabled) {
            throw BackupBluetoothException(BackupBluetoothException.Reason.DISABLED)
        }
        val listening = try {
            adapter.listenUsingRfcommWithServiceRecord(
                BackupBluetoothProtocol.SERVICE_NAME,
                BackupBluetoothProtocol.SERVICE_UUID
            )
        } catch (e: SecurityException) {
            throw BackupBluetoothException(
                BackupBluetoothException.Reason.PERMISSION_DENIED,
                e
            )
        } catch (e: IOException) {
            throw BackupBluetoothException(BackupBluetoothException.Reason.CONNECTION, e)
        }
        if (stopped.get()) {
            runCatching { listening.close() }
            return false
        }
        serverSocket = listening
        try {
            while (!stopped.get()) {
                val client = try {
                    listening.accept(ACCEPT_TIMEOUT_MS)
                } catch (e: IOException) {
                    if (stopped.get()) break
                    continue
                } ?: continue
                activeSocket = client
                try {
                    val ok = client.use { socket ->
                        BackupBluetoothProtocol.serve(
                            input = socket.inputStream,
                            output = socket.outputStream,
                            payload = payload,
                            token = token,
                            onProgress = onProgress
                        )
                    }
                    if (ok) {
                        served.set(true)
                        return true
                    }
                } catch (e: IOException) {
                    // Si el cliente se desconecta o cancela, seguimos esperando
                    // mientras el envío no se haya detenido.
                } finally {
                    activeSocket = null
                }
            }
        } finally {
            serverSocket = null
            runCatching { listening.close() }
        }
        return served.get()
    }

    fun stop() {
        stopped.set(true)
        runCatching { activeSocket?.close() }
        runCatching { serverSocket?.close() }
    }

    private companion object {
        const val ACCEPT_TIMEOUT_MS = 1_000
    }
}

class BackupBluetoothClient(
    context: Context,
    private val maxBytes: Int = BackupTransferProtocol.MAX_BACKUP_BYTES,
    private val onProgress: (received: Int, total: Int) -> Unit = { _, _ -> }
) {
    private val appContext = context.applicationContext
    private val cancelled = AtomicBoolean(false)

    @Volatile
    private var socket: BluetoothSocket? = null

    @SuppressLint("MissingPermission")
    fun fetch(deviceAddress: String, token: String): ByteArray {
        if (cancelled.get()) throw BackupBluetoothException(BackupBluetoothException.Reason.CANCELLED)
        val adapter = appContext.bluetoothAdapterOrNull()
            ?: throw BackupBluetoothException(BackupBluetoothException.Reason.UNAVAILABLE)
        val enabled = try {
            adapter.isEnabled
        } catch (e: SecurityException) {
            throw BackupBluetoothException(
                BackupBluetoothException.Reason.PERMISSION_DENIED,
                e
            )
        }
        if (!enabled) {
            throw BackupBluetoothException(BackupBluetoothException.Reason.DISABLED)
        }
        val remote = try {
            adapter.getRemoteDevice(deviceAddress)
        } catch (e: IllegalArgumentException) {
            throw BackupBluetoothException(BackupBluetoothException.Reason.CONNECTION, e)
        }
        val wasBonded = try {
            remote.bondState == BluetoothDevice.BOND_BONDED
        } catch (e: SecurityException) {
            throw BackupBluetoothException(
                BackupBluetoothException.Reason.PERMISSION_DENIED,
                e
            )
        }
        runCatching { adapter.cancelDiscovery() }
        val connection = try {
            remote.createRfcommSocketToServiceRecord(BackupBluetoothProtocol.SERVICE_UUID)
        } catch (e: SecurityException) {
            throw BackupBluetoothException(
                BackupBluetoothException.Reason.PERMISSION_DENIED,
                e
            )
        } catch (e: IOException) {
            throw BackupBluetoothException(BackupBluetoothException.Reason.CONNECTION, e)
        }
        if (cancelled.get()) {
            runCatching { connection.close() }
            throw BackupBluetoothException(BackupBluetoothException.Reason.CANCELLED)
        }
        socket = connection
        try {
            try {
                connection.connect()
            } catch (e: SecurityException) {
                throw BackupBluetoothException(
                    BackupBluetoothException.Reason.PERMISSION_DENIED,
                    e
                )
            } catch (e: IOException) {
                if (cancelled.get()) {
                    throw BackupBluetoothException(BackupBluetoothException.Reason.CANCELLED, e)
                }
                val notBonded = try {
                    !wasBonded && remote.bondState != BluetoothDevice.BOND_BONDED
                } catch (bondError: SecurityException) {
                    false
                }
                throw BackupBluetoothException(
                    if (notBonded) BackupBluetoothException.Reason.PAIRING_FAILED
                    else BackupBluetoothException.Reason.CONNECTION,
                    e
                )
            }
            if (cancelled.get()) {
                throw BackupBluetoothException(BackupBluetoothException.Reason.CANCELLED)
            }
            return try {
                BackupBluetoothProtocol.fetch(
                    input = connection.inputStream,
                    output = connection.outputStream,
                    token = token,
                    maxBytes = maxBytes,
                    onProgress = onProgress
                )
            } catch (e: IOException) {
                if (cancelled.get()) {
                    throw BackupBluetoothException(BackupBluetoothException.Reason.CANCELLED, e)
                }
                throw BackupBluetoothException(BackupBluetoothException.Reason.CONNECTION, e)
            }
        } finally {
            socket = null
            runCatching { connection.close() }
        }
    }

    fun cancel() {
        cancelled.set(true)
        runCatching { socket?.close() }
    }
}

class BackupBluetoothDiscovery(
    context: Context,
    private val onDevicesChanged: (List<BackupBluetoothDevice>) -> Unit,
    private val onScanningChanged: (Boolean) -> Unit = {},
    private val onError: () -> Unit = {}
) {
    private val appContext = context.applicationContext
    private val stopped = AtomicBoolean(false)
    private val lock = Any()
    private val devices = linkedMapOf<String, BackupBluetoothDevice>()
    private var receiver: BroadcastReceiver? = null

    @SuppressLint("MissingPermission")
    fun start() {
        val adapter = appContext.bluetoothAdapterOrNull()
        Log.w("FuelCompareBT", "discovery.start adapter=${adapter != null}")
        if (adapter == null) {
            onError()
            return
        }
        val enabled = try {
            adapter.isEnabled
        } catch (e: SecurityException) {
            Log.w("FuelCompareBT", "discovery.start SecurityException leyendo isEnabled", e)
            false
        }
        Log.w("FuelCompareBT", "discovery.start enabled=$enabled")
        if (!enabled) {
            onError()
            return
        }
        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_FOUND)
            addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_STARTED)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
        }
        val broadcastReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (stopped.get()) return
                when (intent?.action) {
                    BluetoothDevice.ACTION_FOUND -> {
                        @Suppress("DEPRECATION")
                        val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= 33) {
                            intent.getParcelableExtra(
                                BluetoothDevice.EXTRA_DEVICE,
                                BluetoothDevice::class.java
                            )
                        } else {
                            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                        }
                        if (device != null) addDevice(device)
                    }
                    BluetoothDevice.ACTION_BOND_STATE_CHANGED -> {
                        @Suppress("DEPRECATION")
                        val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= 33) {
                            intent.getParcelableExtra(
                                BluetoothDevice.EXTRA_DEVICE,
                                BluetoothDevice::class.java
                            )
                        } else {
                            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                        }
                        if (device != null) addDevice(device)
                    }
                    BluetoothAdapter.ACTION_DISCOVERY_STARTED -> onScanningChanged(true)
                    BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> onScanningChanged(false)
                }
            }
        }
        receiver = broadcastReceiver
        try {
            ContextCompat.registerReceiver(
                appContext,
                broadcastReceiver,
                filter,
                ContextCompat.RECEIVER_EXPORTED
            )
        } catch (e: Exception) {
            Log.w("FuelCompareBT", "discovery.start fallo registerReceiver", e)
            receiver = null
            onError()
            return
        }
        try {
            adapter.bondedDevices?.forEach { addDevice(it) }
        } catch (e: SecurityException) {
            Log.w("FuelCompareBT", "discovery.start sin permiso para bondedDevices", e)
            // Sin emparejados visibles seguimos con el descubrimiento.
        }
        onScanningChanged(true)
        val started = try {
            adapter.startDiscovery()
        } catch (e: SecurityException) {
            Log.w("FuelCompareBT", "discovery.start SecurityException en startDiscovery", e)
            false
        } catch (e: Exception) {
            Log.w("FuelCompareBT", "discovery.start fallo en startDiscovery", e)
            false
        }
        Log.w("FuelCompareBT", "discovery.start startDiscovery=$started")
        if (!started) {
            stop()
            onError()
        }
    }

    @SuppressLint("MissingPermission")
    private fun addDevice(device: BluetoothDevice) {
        val address = try {
            device.address
        } catch (e: SecurityException) {
            return
        }
        val rawName = try {
            device.name
        } catch (e: SecurityException) {
            null
        }?.trim()?.takeIf { it.isNotEmpty() }
        val bonded = try {
            device.bondState == BluetoothDevice.BOND_BONDED
        } catch (e: SecurityException) {
            false
        }
        val snapshot = synchronized(lock) {
            if (stopped.get()) return
            val existing = devices[address]
            val name = when {
                rawName != null -> rawName
                existing != null -> existing.name
                else -> address
            }
            devices[address] = BackupBluetoothDevice(name = name, address = address, bonded = bonded)
            devices.values.sortedWith(
                compareByDescending<BackupBluetoothDevice> { it.bonded }
                    .thenBy { it.name.lowercase() }
            )
        }
        onDevicesChanged(snapshot)
    }

    @SuppressLint("MissingPermission")
    fun stop() {
        if (!stopped.compareAndSet(false, true)) return
        val current = receiver
        receiver = null
        if (current != null) {
            runCatching { appContext.unregisterReceiver(current) }
        }
        val adapter = appContext.bluetoothAdapterOrNull()
        try {
            adapter?.cancelDiscovery()
        } catch (e: SecurityException) {
            // Sin permiso ya no hay descubrimiento activo que cancelar.
        }
        onScanningChanged(false)
    }
}
