package com.fuelcompare.data.transfer

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager

// FC-032: anuncio y descubrimiento de móviles cercanos con NSD (DNS-SD/mDNS),
// integrado en Android sin dependencias de Google Play Services.

data class BackupTransferDevice(
    val serviceName: String,
    val host: String,
    val port: Int
)

class BackupNsdRegistrar(context: Context) {
    private val nsdManager = context.applicationContext
        .getSystemService(Context.NSD_SERVICE) as NsdManager
    private var listener: NsdManager.RegistrationListener? = null

    fun register(
        serviceName: String,
        port: Int,
        onRegistered: (String) -> Unit = {},
        onError: () -> Unit = {}
    ) {
        unregister()
        val info = NsdServiceInfo().apply {
            this.serviceName = serviceName
            serviceType = BackupTransferProtocol.SERVICE_TYPE
            this.port = port
        }
        val registrationListener = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(serviceInfo: NsdServiceInfo) {
                if (listener === this) {
                    onRegistered(serviceInfo.serviceName)
                }
            }

            override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                if (listener === this) {
                    listener = null
                    onError()
                }
            }

            override fun onServiceUnregistered(serviceInfo: NsdServiceInfo) = Unit

            override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = Unit
        }
        listener = registrationListener
        try {
            nsdManager.registerService(info, NsdManager.PROTOCOL_DNS_SD, registrationListener)
        } catch (e: Exception) {
            listener = null
            onError()
        }
    }

    fun unregister() {
        val current = listener
        listener = null
        if (current != null) {
            runCatching { nsdManager.unregisterService(current) }
        }
    }
}

class BackupNsdDiscovery(
    context: Context,
    private val onDevicesChanged: (List<BackupTransferDevice>) -> Unit,
    private val onDiscoveryError: () -> Unit = {}
) {
    private val nsdManager = context.applicationContext
        .getSystemService(Context.NSD_SERVICE) as NsdManager
    private val appContext = context.applicationContext
    private val lock = Any()
    private val devices = linkedMapOf<String, BackupTransferDevice>()
    private val pending = ArrayDeque<NsdServiceInfo>()
    private var resolving = false
    private var active = false
    private var discoveryListener: NsdManager.DiscoveryListener? = null
    private var multicastLock: WifiManager.MulticastLock? = null

    fun start() {
        synchronized(lock) {
            if (active) return
            active = true
            devices.clear()
            pending.clear()
            resolving = false
        }
        acquireMulticastLock()
        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String) = Unit

            override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                val shouldResolve = synchronized(lock) {
                    if (!active) {
                        false
                    } else {
                        val known = devices.containsKey(serviceInfo.serviceName)
                        val queued = pending.any { it.serviceName == serviceInfo.serviceName }
                        if (!known && !queued) pending.addLast(serviceInfo)
                        true
                    }
                }
                if (shouldResolve) resolveNext()
            }

            override fun onServiceLost(serviceInfo: NsdServiceInfo) {
                val changed = synchronized(lock) {
                    if (!active) {
                        false
                    } else {
                        pending.removeAll { it.serviceName == serviceInfo.serviceName }
                        devices.remove(serviceInfo.serviceName) != null
                    }
                }
                if (changed) notifyDevices()
            }

            override fun onDiscoveryStopped(serviceType: String) = Unit

            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                failDiscovery()
            }

            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
        }
        discoveryListener = listener
        try {
            nsdManager.discoverServices(
                BackupTransferProtocol.SERVICE_TYPE,
                NsdManager.PROTOCOL_DNS_SD,
                listener
            )
        } catch (e: Exception) {
            discoveryListener = null
            failDiscovery()
        }
    }

    private fun failDiscovery() {
        synchronized(lock) {
            active = false
            pending.clear()
            resolving = false
            devices.clear()
        }
        releaseMulticastLock()
        onDiscoveryError()
    }

    @Suppress("DEPRECATION")
    private fun resolveNext() {
        val next = synchronized(lock) {
            if (!active || resolving) return
            val item = pending.removeFirstOrNull() ?: return
            resolving = true
            item
        }
        try {
            nsdManager.resolveService(next, object : NsdManager.ResolveListener {
                override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                    finishResolve()
                    resolveNext()
                }

                @Suppress("DEPRECATION")
                override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                    val host = serviceInfo.host?.hostAddress?.takeIf { it.isNotBlank() }
                    val port = serviceInfo.port
                    if (host != null && port > 0) {
                        synchronized(lock) {
                            if (active) {
                                devices[serviceInfo.serviceName] = BackupTransferDevice(
                                    serviceName = serviceInfo.serviceName,
                                    host = host,
                                    port = port
                                )
                            }
                        }
                        notifyDevices()
                    }
                    finishResolve()
                    resolveNext()
                }
            })
        } catch (e: Exception) {
            finishResolve()
            resolveNext()
        }
    }

    private fun finishResolve() {
        synchronized(lock) { resolving = false }
    }

    private fun notifyDevices() {
        val snapshot = synchronized(lock) {
            if (!active) emptyList() else devices.values.toList()
        }
        onDevicesChanged(snapshot)
    }

    fun stop() {
        val listener = discoveryListener
        discoveryListener = null
        synchronized(lock) {
            active = false
            pending.clear()
            resolving = false
            devices.clear()
        }
        if (listener != null) {
            runCatching { nsdManager.stopServiceDiscovery(listener) }
        }
        releaseMulticastLock()
    }

    private fun acquireMulticastLock() {
        if (multicastLock?.isHeld == true) return
        try {
            val wifi = appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager ?: return
            val lock = wifi.createMulticastLock("FuelCompareBackupTransfer").apply {
                setReferenceCounted(false)
            }
            lock.acquire()
            multicastLock = lock
        } catch (e: Exception) {
            multicastLock = null
        }
    }

    private fun releaseMulticastLock() {
        try {
            multicastLock?.let { if (it.isHeld) it.release() }
        } catch (e: Exception) {
            // Ignorar fallos al liberar el lock de multicast
        }
        multicastLock = null
    }
}
