package com.esp32.transfile.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okio.BufferedSink
import org.json.JSONObject
import java.io.IOException
import java.io.InputStream
import java.util.concurrent.TimeUnit
import javax.net.SocketFactory

/**
 * ESP32 TransFile firmware'inin HTTP API'si ile konuşan istemci.
 *
 * API sözleşmesi (ESP32_TransFile.ino ile birebir uyumlu):
 *   GET  /api/info                                  -> cihaz bilgisi
 *   GET  /api/scan                                  -> {"ok":true,"nets":[{"ssid","rssi","enc","ch"}]}
 *   GET  /api/list?path=/                           -> {"ok":true,"items":[...]}
 *   POST /api/delete?path=...                       -> {"ok":true}
 *   POST /api/rename?path=...&name=...              -> {"ok":true}
 *   POST /api/mkdir?path=...                        -> {"ok":true}
 *   POST /api/text?path=...&name=...&content=...    -> {"ok":true}
 *   POST /api/wifi?ssid=...&pass=...                -> {"ok":true,"connected":bool,"ip":...,"internet":bool}
 *   POST /api/format?confirm=YES                    -> {"ok":true}
 *   POST /api/reboot                                -> {"ok":true}
 *   POST /api/upload?path=/  (multipart, alan adı: file) -> {"ok":true,"written":N}
 *   GET  /download?path=...                         -> ikili veri akışı
 *
 * Hata yanıtı: {"ok":false,"error":"..."}
 */
class Esp32Exception(message: String, val code: Int = 0) : IOException(message)

class Esp32Client(
    baseUrl: String,
    socketFactory: SocketFactory? = null
) {
    private val base: HttpUrl = run {
        val normalized = if (baseUrl.startsWith("http://") || baseUrl.startsWith("https://")) baseUrl else "http://$baseUrl"
        normalized.trimEnd('/').toHttpUrlOrNull()
            ?: throw Esp32Exception("Geçersiz adres: $baseUrl")
    }

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(180, TimeUnit.SECONDS)
        .writeTimeout(180, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .apply { if (socketFactory != null) socketFactory(socketFactory) }
        .build()

    private val emptyBody: RequestBody = ByteArray(0).toRequestBody(null)

    // ---------------------------------------------------------------- yardımcı

    private fun urlFor(path: String, params: Map<String, String>): HttpUrl {
        val b = base.newBuilder().addPathSegments(path.trimStart('/'))
        params.forEach { (k, v) -> b.addQueryParameter(k, v) }
        return b.build()
    }

    private fun readOrThrow(resp: Response): String {
        val text = resp.body?.string() ?: ""
        if (!resp.isSuccessful) {
            val msg = runCatching { JSONObject(text).optString("error") }.getOrNull()
                ?.takeIf { it.isNotEmpty() } ?: "HTTP ${resp.code}"
            throw Esp32Exception(msg, resp.code)
        }
        return text
    }

    private fun exec(req: Request): String = client.newCall(req).execute().use { readOrThrow(it) }

    private fun postReq(path: String, params: Map<String, String>): String =
        exec(Request.Builder().url(urlFor(path, params)).post(emptyBody).build())

    // ---------------------------------------------------------------- API

    suspend fun getInfo(): DeviceInfo = withContext(Dispatchers.IO) {
        val s = exec(Request.Builder().url(urlFor("api/info", emptyMap())).get().build())
        parseInfo(JSONObject(s))
    }

    suspend fun list(path: String): List<FileEntry> = withContext(Dispatchers.IO) {
        val s = exec(Request.Builder().url(urlFor("api/list", mapOf("path" to path))).get().build())
        val arr = JSONObject(s).optJSONArray("items") ?: return@withContext emptyList()
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            FileEntry(
                name = o.optString("name"),
                size = o.optLong("size"),
                dir = o.optBoolean("dir"),
                mtime = o.optLong("mtime")
            )
        }
    }

    suspend fun delete(path: String): OpResult = withContext(Dispatchers.IO) {
        postReq("api/delete", mapOf("path" to path))
        OpResult(true, "Silindi")
    }

    suspend fun rename(path: String, newName: String): OpResult = withContext(Dispatchers.IO) {
        postReq("api/rename", mapOf("path" to path, "name" to newName))
        OpResult(true, "Yeniden adlandırıldı")
    }

    suspend fun mkdir(path: String): OpResult = withContext(Dispatchers.IO) {
        postReq("api/mkdir", mapOf("path" to path))
        OpResult(true, "Klasör oluşturuldu")
    }

    suspend fun saveText(path: String, name: String, content: String): OpResult = withContext(Dispatchers.IO) {
        postReq("api/text", mapOf("path" to path, "name" to name, "content" to content))
        OpResult(true, "Not kaydedildi")
    }

    suspend fun setWifi(ssid: String, pass: String): Triple<Boolean, String, Boolean> = withContext(Dispatchers.IO) {
        val s = postReq("api/wifi", mapOf("ssid" to ssid, "pass" to pass))
        val o = JSONObject(s)
        Triple(o.optBoolean("connected"), o.optString("ip"), o.optBoolean("internet"))
    }

    /** Çevredeki Wi-Fi ağlarını tarar (kurulum ekranı). ~2-4 sn sürebilir. */
    suspend fun scanWifi(): List<WifiNet> = withContext(Dispatchers.IO) {
        val s = exec(Request.Builder().url(urlFor("api/scan", emptyMap())).get().build())
        val arr = JSONObject(s).optJSONArray("nets") ?: return@withContext emptyList()
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            WifiNet(
                ssid = o.optString("ssid"),
                rssi = o.optInt("rssi"),
                enc = o.optBoolean("enc"),
                ch = o.optInt("ch")
            )
        }
    }

    suspend fun format(): OpResult = withContext(Dispatchers.IO) {
        postReq("api/format", mapOf("confirm" to "YES"))
        OpResult(true, "Depolama biçimlendirildi")
    }

    suspend fun reboot(): OpResult = withContext(Dispatchers.IO) {
        postReq("api/reboot", emptyMap())
        OpResult(true, "Yeniden başlatılıyor")
    }

    /**
     * Akış (streaming) yükleme. Büyük dosyalar sabit bellekte tutulmaz;
     * [open] her çağrıldığında taze bir InputStream vermeli, [length] bilinen
     * toplam boyut olmalı.
     */
    suspend fun upload(
        dirPath: String,
        fileName: String,
        length: Long,
        contentType: String?,
        open: () -> InputStream,
        onProgress: (sent: Long, total: Long) -> Unit
    ): Long = withContext(Dispatchers.IO) {
        val fileBody = object : RequestBody() {
            override fun contentType(): MediaType? = contentType?.toMediaTypeOrNull() ?: "application/octet-stream".toMediaTypeOrNull()
            override fun contentLength(): Long = length
            override fun writeTo(sink: BufferedSink) {
                var sent = 0L
                open().use { input ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val r = input.read(buf)
                        if (r == -1) break
                        sink.write(buf, 0, r)
                        sent += r
                        onProgress(sent, length)
                    }
                }
            }
        }
        val multipart = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("file", fileName, fileBody)
            .build()
        val req = Request.Builder().url(urlFor("api/upload", mapOf("path" to dirPath))).post(multipart).build()
        val s = exec(req)
        JSONObject(s).optLong("written", length)
    }

    /** İndirme — yanıt gövdesi [sink]'e akış olarak verilir. */
    suspend fun download(path: String, sink: (InputStream) -> Unit) = withContext(Dispatchers.IO) {
        val req = Request.Builder().url(urlFor("download", mapOf("path" to path))).get().build()
        client.newCall(req).execute().use { resp ->
            val body = resp.body
            if (!resp.isSuccessful || body == null) {
                val text = body?.string() ?: ""
                val msg = runCatching { JSONObject(text).optString("error") }.getOrNull()
                    ?.takeIf { it.isNotEmpty() } ?: "HTTP ${resp.code}"
                throw Esp32Exception(msg, resp.code)
            }
            body.byteStream().use { sink(it) }
        }
    }

    /**
     * Depoda [length] bayt boş yer var mı? Yükleme öncesi hızlı ön-kontrol.
     * (Büyük veri uyarısı için: firmware zaten 507 ile reddeder.)
     */
    suspend fun hasSpaceFor(length: Long): Boolean = runCatching {
        val info = getInfo()
        info.fsFree >= length
    }.getOrDefault(true)

    // ---------------------------------------------------------------- ayrıştırma

    private fun parseInfo(o: JSONObject) = DeviceInfo(
        name = o.optString("name"),
        fw = o.optString("fw"),
        chip = o.optString("chip"),
        cores = o.optInt("cores"),
        cpuMhz = o.optInt("cpuMhz"),
        flashSize = o.optLong("flashSize"),
        sketchSize = o.optLong("sketchSize"),
        freeHeap = o.optLong("freeHeap"),
        minFreeHeap = o.optLong("minFreeHeap"),
        heapSize = o.optLong("heapSize"),
        fsTotal = o.optLong("fsTotal"),
        fsUsed = o.optLong("fsUsed"),
        fsFree = o.optLong("fsFree"),
        uptime = o.optString("uptime"),
        uptimeSec = o.optLong("uptimeSec"),
        apSsid = o.optString("apSsid"),
        apIp = o.optString("apIp"),
        staConnected = o.optBoolean("staConnected"),
        staIp = o.optString("staIp"),
        internet = o.optBoolean("internet"),
        clients = o.optInt("clients"),
        mac = o.optString("mac"),
        rssi = o.optInt("rssi"),
        mdns = o.optString("mdns")
    )
}
