package com.esp32.transfile.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import javax.net.SocketFactory

/**
 * Telefon ESP32'nin kendi Wi-Fi ağına bağlı ama "internet yok" uyarısı verebilir.
 * Bu durumda Android trafiği hücresel veriye yönlendirebilir. Soketleri Wi-Fi
 * ağına sabitleyerek isteklerin her zaman ESP32'ye gitmesini garantileriz.
 */
object NetBinder {

    fun wifiSocketFactory(context: Context): SocketFactory? {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return null
        val wifi = cm.allNetworks.firstOrNull { n ->
            val caps = cm.getNetworkCapabilities(n) ?: return@firstOrNull false
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
        } ?: return null
        return runCatching { wifi.socketFactory }.getOrNull()
    }
}
