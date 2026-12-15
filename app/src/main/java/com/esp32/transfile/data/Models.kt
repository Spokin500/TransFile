package com.esp32.transfile.data

/** /api/info yanıtı */
data class DeviceInfo(
    val name: String = "",
    val fw: String = "",
    val chip: String = "",
    val cores: Int = 0,
    val cpuMhz: Int = 0,
    val flashSize: Long = 0,
    val sketchSize: Long = 0,
    val freeHeap: Long = 0,
    val minFreeHeap: Long = 0,
    val heapSize: Long = 0,
    val fsTotal: Long = 0,
    val fsUsed: Long = 0,
    val fsFree: Long = 0,
    val uptime: String = "",
    val uptimeSec: Long = 0,
    val apSsid: String = "",
    val apIp: String = "",
    val staConnected: Boolean = false,
    val staIp: String = "",
    val internet: Boolean = false,
    val clients: Int = 0,
    val mac: String = "",
    val rssi: Int = 0,
    val mdns: String = ""
) {
    val fsPercent: Int
        get() = if (fsTotal <= 0) 0 else ((fsUsed.toDouble() / fsTotal.toDouble()) * 100).toInt().coerceIn(0, 100)
}

/** /api/list bir öğe */
data class FileEntry(
    val name: String,
    val size: Long,
    val dir: Boolean,
    val mtime: Long
)

/** /api/scan bir kablosuz ağ */
data class WifiNet(
    val ssid: String,
    val rssi: Int,
    val enc: Boolean,
    val ch: Int
) {
    /** 1-4 arası sinyal seviyesi */
    val level: Int
        get() = when {
            rssi > -55 -> 4
            rssi > -67 -> 3
            rssi > -78 -> 2
            else -> 1
        }
}

/** Kullanıcıya gösterilecek basit sonuç */
data class OpResult(val ok: Boolean, val message: String)
