package com.esp32.transfile.data

import android.content.Context

/** Basit kalıcı ayarlar (son bağlanılan adres + son kullanılanlar listesi). */
class Prefs(context: Context) {

    private val sp = context.getSharedPreferences("transfile_prefs", Context.MODE_PRIVATE)

    var lastHost: String
        get() = sp.getString(KEY_LAST_HOST, DEFAULT_HOST) ?: DEFAULT_HOST
        set(value) = sp.edit().putString(KEY_LAST_HOST, value.trim()).apply()

    /** Son kullanılan adresler (en yeni başta, en fazla 6 adet). */
    fun recentHosts(): List<String> {
        val raw = sp.getString(KEY_RECENTS, "") ?: ""
        if (raw.isBlank()) return emptyList()
        return raw.split('|').filter { it.isNotBlank() }
    }

    fun rememberHost(host: String) {
        val h = host.trim()
        if (h.isEmpty()) return
        val list = recentHosts().toMutableList()
        list.remove(h)
        list.add(0, h)
        while (list.size > 6) list.removeAt(list.size - 1)
        sp.edit().putString(KEY_RECENTS, list.joinToString("|")).apply()
        lastHost = h
    }

    companion object {
        const val DEFAULT_HOST = "192.168.4.1"
        private const val KEY_LAST_HOST = "last_host"
        private const val KEY_RECENTS = "recent_hosts"
    }
}
