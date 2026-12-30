package com.zorenkonte.tibeepost.bridge

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build

class ServiceAdvertiser(context: Context) {
    private val nsd = context.getSystemService(NsdManager::class.java)
    private var listener: NsdManager.RegistrationListener? = null

    fun start(port: Int) {
        if (listener != null) return
        val info = NsdServiceInfo().apply {
            serviceName = "TibeePost ${Build.MODEL}".take(MAX_NAME)
            serviceType = "_tibeepost._tcp"
            setPort(port)
        }
        val created = Listener()
        listener = created
        try {
            nsd?.registerService(info, NsdManager.PROTOCOL_DNS_SD, created)
        } catch (_: RuntimeException) {
            listener = null
        }
    }

    fun stop() {
        val old = listener ?: return
        listener = null
        try {
            nsd?.unregisterService(old)
        } catch (_: RuntimeException) {
        }
    }

    private class Listener : NsdManager.RegistrationListener {
        override fun onServiceRegistered(info: NsdServiceInfo) = Unit
        override fun onRegistrationFailed(info: NsdServiceInfo, errorCode: Int) = Unit
        override fun onServiceUnregistered(info: NsdServiceInfo) = Unit
        override fun onUnregistrationFailed(info: NsdServiceInfo, errorCode: Int) = Unit
    }

    private companion object {
        const val MAX_NAME = 60
    }
}
