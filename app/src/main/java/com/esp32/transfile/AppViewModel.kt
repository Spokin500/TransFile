package com.esp32.transfile

import android.app.Application
import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.esp32.transfile.data.DeviceInfo
import com.esp32.transfile.data.Esp32Client
import com.esp32.transfile.data.FileEntry
import com.esp32.transfile.data.NetBinder
import com.esp32.transfile.data.Prefs
import com.esp32.transfile.data.WifiNet
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.io.InputStream
import java.util.concurrent.atomic.AtomicLong

enum class Screen { CONNECT, DASHBOARD, FILES, SETTINGS }

enum class Direction { UPLOAD, DOWNLOAD }

data class Transfer(
    val id: Long,
    val name: String,
    val total: Long,
    val sent: Long,
    val direction: Direction,
    val done: Boolean = false,
    val error: String? = null
) {
    val percent: Int
        get() = if (total <= 0) 0 else ((sent.toDouble() / total.toDouble()) * 100).toInt().coerceIn(0, 100)
}

data class UiState(
    val screen: Screen = Screen.CONNECT,
    val connected: Boolean = false,
    val connecting: Boolean = false,
    val busy: Boolean = false,
    val host: String = Prefs.DEFAULT_HOST,
    val recents: List<String> = emptyList(),
    val info: DeviceInfo? = null,
    val path: String = "/",
    val items: List<FileEntry> = emptyList(),
    val wifiNets: List<WifiNet> = emptyList(),
    val scanningWifi: Boolean = false,
    val transfers: List<Transfer> = emptyList(),
    val message: String? = null,
    val error: String? = null
)

class AppViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = Prefs(app)
    private val _state = MutableStateFlow(
        UiState(host = prefs.lastHost, recents = prefs.recentHosts())
    )
    val state: StateFlow<UiState> = _state.asStateFlow()

    private var client: Esp32Client? = null
    private val idGen = AtomicLong(1)

    // ------------------------------------------------------------- bağlantı

    fun updateHost(h: String) = _state.update { it.copy(host = h) }

    fun connect(host: String) {
        val h = host.trim().removePrefix("http://").removeSuffix("/")
        if (h.isEmpty()) {
            _state.update { it.copy(error = "Adres boş olamaz") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(connecting = true, error = null) }
            try {
                val c = Esp32Client(h, NetBinder.wifiSocketFactory(getApplication()))
                val info = c.getInfo()
                client = c
                prefs.rememberHost(h)
                _state.update {
                    it.copy(
                        connected = true, connecting = false, host = h, info = info,
                        screen = Screen.DASHBOARD, recents = prefs.recentHosts(),
                        path = "/", items = emptyList()
                    )
                }
                openDir("/")
            } catch (e: Exception) {
                client = null
                _state.update {
                    it.copy(
                        connected = false, connecting = false,
                        error = "Bağlanılamadı: ${e.message ?: "bilinmeyen hata"}\n" +
                            "İpucu: Telefonun Wi-Fi'si 'ESP32-TransFile' ağına bağlı olmalı."
                    )
                }
            }
        }
    }

    fun disconnect() {
        client = null
        _state.update { it.copy(connected = false, screen = Screen.CONNECT, info = null, items = emptyList(), path = "/") }
    }

    // ------------------------------------------------------------- gezinme

    fun goto(screen: Screen) = _state.update { it.copy(screen = screen) }

    fun refreshInfo() {
        if (client == null) return
        viewModelScope.launch {
            runCatching { requireClient().getInfo() }
                .onSuccess { info -> _state.update { it.copy(info = info, connected = true) } }
                .onFailure { e -> handleFailure(e) }
        }
    }

    fun openDir(path: String) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            try {
                val items = requireClient().list(path)
                _state.update { it.copy(path = path, items = items, busy = false) }
            } catch (e: Exception) {
                _state.update { it.copy(busy = false, error = e.message) }
            }
        }
    }

    fun refreshList() = openDir(_state.value.path)

    fun goUp() {
        val p = _state.value.path
        if (p == "/") return
        val parent = p.substringBeforeLast('/', "").ifEmpty { "/" }
        openDir(if (parent.isEmpty()) "/" else parent)
    }

    fun openEntry(entry: FileEntry) {
        if (entry.dir) openDir(childPath(_state.value.path, entry.name))
    }

    // ------------------------------------------------------------- dosya işlemleri

    fun delete(entry: FileEntry) {
        viewModelScope.launch {
            val full = childPath(_state.value.path, entry.name)
            try {
                requireClient().delete(full)
                _state.update { it.copy(message = "Silindi: ${entry.name}") }
                refreshList(); refreshInfo()
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message) }
            }
        }
    }

    fun rename(entry: FileEntry, newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch {
            val full = childPath(_state.value.path, entry.name)
            try {
                requireClient().rename(full, newName.trim())
                _state.update { it.copy(message = "Yeniden adlandırıldı") }
                refreshList()
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message) }
            }
        }
    }

    fun mkdir(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val full = childPath(_state.value.path, name.trim())
            try {
                requireClient().mkdir(full)
                _state.update { it.copy(message = "Klasör: ${name.trim()}") }
                refreshList(); refreshInfo()
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message) }
            }
        }
    }

    fun saveNote(name: String, content: String) {
        viewModelScope.launch {
            try {
                requireClient().saveText(_state.value.path, name.trim().ifEmpty { "not.txt" }, content)
                _state.update { it.copy(message = "Not kaydedildi") }
                refreshList(); refreshInfo()
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message) }
            }
        }
    }

    // ------------------------------------------------------------- yükleme

    fun uploadUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val dir = _state.value.path
            for (uri in uris) uploadOne(uri, dir)
            refreshList(); refreshInfo()
        }
    }

    private suspend fun uploadOne(uri: Uri, dir: String) {
        val app = getApplication<Application>()
        val cr = app.contentResolver
        val name = queryName(cr, uri) ?: "dosya_${System.currentTimeMillis()}"
        var size = querySize(cr, uri)
        val type = cr.getType(uri)
        var tmpFile: File? = null

        // Boyutu bilinmiyorsa geçici dosyaya kopyala (OkHttp için içerik uzunluğu şart).
        if (size <= 0) {
            val tmp = File(app.cacheDir, "up_${System.currentTimeMillis()}.tmp")
            try {
                cr.openInputStream(uri)?.use { input -> tmp.outputStream().use { input.copyTo(it) } }
                    ?: run { _state.update { it.copy(error = "Dosya açılamadı: $name") }; return }
                size = tmp.length()
                tmpFile = tmp
            } catch (e: Exception) {
                tmp.delete()
                _state.update { it.copy(error = "Dosya hazırlanamadı: ${e.message}") }
                return
            }
        }

        // Büyük veri ön-kontrolü (ESP32 depolaması küçüktür)
        val free = _state.value.info?.fsFree ?: Long.MAX_VALUE
        if (size > free) {
            tmpFile?.delete()
            _state.update {
                it.copy(
                    error = "Yetersiz alan!\n'$name' (${com.esp32.transfile.data.fmtSize(size)}) " +
                        "cihaza sığmaz. Boş alan: ${com.esp32.transfile.data.fmtSize(free)}."
                )
            }
            return
        }

        val source: () -> InputStream =
            if (tmpFile != null) ({ tmpFile!!.inputStream() })
            else ({ cr.openInputStream(uri) ?: throw IllegalStateException("Dosya açılamadı") })

        val id = idGen.getAndIncrement()
        _state.update { it.copy(transfers = listOf(Transfer(id, name, size, 0, Direction.UPLOAD)) + it.transfers) }

        try {
            requireClient().upload(
                dirPath = dir, fileName = name, length = size, contentType = type,
                open = source,
                onProgress = { sent, _ -> setTransfers { list -> list.map { if (it.id == id) it.copy(sent = sent, total = size) else it } } }
            )
            setTransfers { list -> list.map { if (it.id == id) it.copy(done = true, sent = size) else it } }
            _state.update { it.copy(message = "Yüklendi: $name") }
        } catch (e: Exception) {
            setTransfers { list -> list.map { if (it.id == id) it.copy(error = e.message ?: "hata") else it } }
            _state.update { it.copy(error = "Yükleme hatası ($name): ${e.message}") }
        } finally {
            tmpFile?.delete()
        }
    }

    // ------------------------------------------------------------- indirme

    fun download(entry: FileEntry, targetUri: Uri) {
        val id = idGen.getAndIncrement()
        val name = entry.name
        viewModelScope.launch {
            _state.update { it.copy(transfers = listOf(Transfer(id, name, entry.size, 0, Direction.DOWNLOAD)) + it.transfers) }
            try {
                val cr = getApplication<Application>().contentResolver
                val os = cr.openOutputStream(targetUri) ?: throw IllegalStateException("Hedef dosya açılamadı")
                os.use { out ->
                    requireClient().download(childPath(_state.value.path, name)) { input ->
                        val buf = ByteArray(32 * 1024)
                        var sent = 0L
                        while (true) {
                            val r = input.read(buf)
                            if (r == -1) break
                            out.write(buf, 0, r)
                            sent += r
                            val s = sent
                            setTransfers { list -> list.map { if (it.id == id) it.copy(sent = s) else it } }
                        }
                    }
                }
                setTransfers { list -> list.map { if (it.id == id) it.copy(done = true, sent = entry.size) else it } }
                _state.update { it.copy(message = "İndirildi: $name") }
            } catch (e: Exception) {
                setTransfers { list -> list.map { if (it.id == id) it.copy(error = e.message) else it } }
                _state.update { it.copy(error = "İndirme hatası: ${e.message}") }
            }
        }
    }

    // ------------------------------------------------------------- sistem

    fun format() {
        viewModelScope.launch {
            try {
                requireClient().format()
                _state.update { it.copy(message = "Depolama biçimlendirildi", items = emptyList(), path = "/") }
                refreshInfo(); refreshList()
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message) }
            }
        }
    }

    fun reboot() {
        viewModelScope.launch {
            runCatching { requireClient().reboot() }
            _state.update { it.copy(message = "ESP32 yeniden başlatılıyor…", connected = false, screen = Screen.CONNECT) }
            client = null
        }
    }

    fun setWifi(ssid: String, pass: String) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            try {
                val (connected, ip, internet) = requireClient().setWifi(ssid.trim(), pass)
                val msg = when {
                    ssid.isBlank() -> "Wi-Fi bağlantısı kapatıldı"
                    connected -> "Bağlandı · IP: $ip" + if (internet) " · internet açık" else ""
                    else -> "Bağlanamadı (SSID/şifre?)"
                }
                _state.update { it.copy(busy = false, message = msg) }
                refreshInfo()
            } catch (e: Exception) {
                _state.update { it.copy(busy = false, error = e.message) }
            }
        }
    }

    /** Çevredeki Wi-Fi ağlarını tarar (kurulum ekranı). */
    fun scanWifi() {
        viewModelScope.launch {
            _state.update { it.copy(scanningWifi = true) }
            try {
                val nets = requireClient().scanWifi().sortedByDescending { it.rssi }
                _state.update { it.copy(scanningWifi = false, wifiNets = nets) }
            } catch (e: Exception) {
                _state.update { it.copy(scanningWifi = false, error = "Tarama hatası: ${e.message}") }
            }
        }
    }

    // ------------------------------------------------------------- mesajlar

    fun clearMessages() = _state.update { it.copy(message = null, error = null) }

    private fun handleFailure(e: Throwable) {
        _state.update { it.copy(error = e.message) }
    }

    private fun requireClient(): Esp32Client = client ?: throw IllegalStateException("Bağlı değil")

    private inline fun setTransfers(crossinline block: (List<Transfer>) -> List<Transfer>) {
        _state.update { st -> st.copy(transfers = block(st.transfers)) }
    }

    // ------------------------------------------------------------- yardımcı

    private fun queryName(cr: ContentResolver, uri: Uri): String? = runCatching {
        cr.query(uri, null, null, null, null)?.use { c ->
            val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && c.moveToFirst()) c.getString(idx) else null
        }
    }.getOrNull()

    private fun querySize(cr: ContentResolver, uri: Uri): Long = runCatching {
        cr.query(uri, null, null, null, null)?.use { c ->
            val idx = c.getColumnIndex(OpenableColumns.SIZE)
            if (idx >= 0 && c.moveToFirst() && !c.isNull(idx)) c.getLong(idx) else 0L
        } ?: 0L
    }.getOrDefault(0L)

    private fun childPath(dir: String, name: String): String =
        if (dir == "/" || dir.isEmpty()) "/$name" else "$dir/$name"
}
