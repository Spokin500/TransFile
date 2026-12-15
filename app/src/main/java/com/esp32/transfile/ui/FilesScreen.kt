package com.esp32.transfile.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.esp32.transfile.AppViewModel
import com.esp32.transfile.Direction
import com.esp32.transfile.Transfer
import com.esp32.transfile.UiState
import com.esp32.transfile.data.FileEntry
import com.esp32.transfile.data.fmtSize
import com.esp32.transfile.ui.theme.AccentColor
import com.esp32.transfile.ui.theme.DangerColor
import com.esp32.transfile.ui.theme.PrimaryColor

@Composable
fun FilesScreen(state: UiState, vm: AppViewModel) {
    var showNewFolder by remember { mutableStateOf(false) }
    var showNewNote by remember { mutableStateOf(false) }
    var actionEntry by remember { mutableStateOf<FileEntry?>(null) }
    var renameTarget by remember { mutableStateOf<FileEntry?>(null) }
    var deleteTarget by remember { mutableStateOf<FileEntry?>(null) }
    var pendingDownload by remember { mutableStateOf<FileEntry?>(null) }

    val uploadLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> -> vm.uploadUris(uris) }

    val downloadLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri: Uri? ->
        val e = pendingDownload
        if (uri != null && e != null) vm.download(e, uri)
        pendingDownload = null
    }

    Column(Modifier.fillMaxSize()) {
        // ---------------- Araç çubuğu ----------------
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { vm.goUp() }, enabled = state.path != "/") {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Yukarı", tint = PrimaryColor)
            }
            Text(
                text = state.path,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
                maxLines = 1
            )
            IconButton(onClick = { uploadLauncher.launch(arrayOf("*/*")) }) {
                Icon(Icons.Filled.Upload, contentDescription = "Yükle", tint = AccentColor)
            }
            IconButton(onClick = { showNewFolder = true }) {
                Icon(Icons.Filled.CreateNewFolder, contentDescription = "Yeni klasör")
            }
            IconButton(onClick = { showNewNote = true }) {
                Icon(Icons.Filled.NoteAdd, contentDescription = "Yeni not")
            }
            IconButton(onClick = { vm.refreshList() }) {
                Icon(Icons.Filled.Refresh, contentDescription = "Yenile")
            }
        }

        // ---------------- Aktif transferler ----------------
        if (state.transfers.isNotEmpty()) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.transfers.take(4).forEach { t -> TransferRow(t) }
            }
        }

        // ---------------- Dosya listesi ----------------
        if (state.busy && state.items.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (state.items.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Filled.Folder,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text("Bu klasör boş", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Yüklemek için sağ üstteki ↑ simgesine dokunun",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                items(state.items, key = { it.name + it.dir }) { entry ->
                    FileRow(
                        entry = entry,
                        onClick = {
                            if (entry.dir) vm.openEntry(entry) else actionEntry = entry
                        },
                        onLongClick = { actionEntry = entry }
                    )
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }

    // ---------------- Diyaloglar ----------------
    if (showNewFolder) {
        TextInputDialog(
            title = "Yeni klasör",
            label = "Klasör adı",
            onDismiss = { showNewFolder = false },
            onConfirm = { name -> vm.mkdir(name); showNewFolder = false }
        )
    }

    if (showNewNote) {
        TextNoteDialog(
            onDismiss = { showNewNote = false },
            onConfirm = { name, content -> vm.saveNote(name, content); showNewNote = false }
        )
    }

    actionEntry?.let { entry ->
        AlertDialog(
            onDismissRequest = { actionEntry = null },
            title = { Text(entry.name, maxLines = 2) },
            text = {
                Column {
                    if (!entry.dir) {
                        DialogAction("İndir", Icons.Filled.Download) {
                            pendingDownload = entry
                            downloadLauncher.launch(entry.name)
                            actionEntry = null
                        }
                    }
                    DialogAction("Yeniden adlandır", Icons.Filled.Edit) {
                        renameTarget = entry
                        actionEntry = null
                    }
                    DialogAction("Sil", Icons.Filled.Delete, danger = true) {
                        deleteTarget = entry
                        actionEntry = null
                    }
                }
            },
            confirmButton = { TextButton(onClick = { actionEntry = null }) { Text("Kapat") } }
        )
    }

    renameTarget?.let { entry ->
        var text by remember(entry) { mutableStateOf(entry.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Yeniden adlandır") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    label = { Text("Yeni ad") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.rename(entry, text); renameTarget = null
                }) { Text("Kaydet") }
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("Vazgeç") } }
        )
    }

    deleteTarget?.let { entry ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Sil") },
            text = { Text("'${entry.name}' kalıcı olarak silinsin mi?") },
            confirmButton = {
                TextButton(onClick = { vm.delete(entry); deleteTarget = null }) {
                    Text("Sil", color = DangerColor)
                }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Vazgeç") } }
        )
    }
}

@Composable
private fun FileRow(entry: FileEntry, onClick: () -> Unit, onLongClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = iconFor(entry),
            contentDescription = null,
            tint = if (entry.dir) PrimaryColor else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(26.dp)
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(entry.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1)
            if (!entry.dir) {
                Text(
                    fmtSize(entry.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        IconButton(onClick = onLongClick) {
            Icon(Icons.Filled.Edit, contentDescription = "İşlemler", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun TransferRow(t: Transfer) {
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (t.direction == Direction.UPLOAD) Icons.Filled.Upload else Icons.Filled.Download,
                contentDescription = null,
                tint = if (t.error != null) DangerColor else PrimaryColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(t.name, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f), maxLines = 1)
            Text(
                when {
                    t.error != null -> "hata"
                    t.done -> "tamam"
                    else -> "${t.percent}%"
                },
                style = MaterialTheme.typography.labelSmall,
                color = when {
                    t.error != null -> DangerColor
                    t.done -> AccentColor
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
        Spacer(Modifier.height(4.dp))
        val frac = if (t.total > 0) (t.sent.toFloat() / t.total.toFloat()).coerceIn(0f, 1f) else 0f
        LinearProgressIndicator(
            progress = { if (t.done) 1f else frac },
            modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
            color = if (t.error != null) DangerColor else if (t.done) AccentColor else PrimaryColor
        )
    }
}

@Composable
private fun DialogAction(label: String, icon: ImageVector, danger: Boolean = false, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = if (danger) DangerColor else MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.width(12.dp))
        Text(label, color = if (danger) DangerColor else MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun TextInputDialog(
    title: String,
    label: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                label = { Text(label) }
            )
        },
        confirmButton = {
            TextButton(onClick = { if (text.isNotBlank()) onConfirm(text.trim()) }) { Text("Oluştur") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Vazgeç") } }
    )
}

@Composable
private fun TextNoteDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    var name by remember { mutableStateOf("not") }
    var content by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Metin notu oluştur") },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    label = { Text("Dosya adı (.txt)") }
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("İçerik") },
                    modifier = Modifier.height(120.dp)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(if (name.isBlank()) "not.txt" else name, content) }) { Text("Kaydet") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Vazgeç") } }
    )
}

private fun iconFor(entry: FileEntry): ImageVector {
    if (entry.dir) return Icons.Filled.Folder
    val n = entry.name.lowercase()
    return when {
        n.endsWith(".png") || n.endsWith(".jpg") || n.endsWith(".jpeg") ||
            n.endsWith(".gif") || n.endsWith(".webp") || n.endsWith(".bmp") -> Icons.Filled.Image
        n.endsWith(".mp3") || n.endsWith(".wav") || n.endsWith(".aac") ||
            n.endsWith(".m4a") || n.endsWith(".ogg") -> Icons.Filled.AudioFile
        n.endsWith(".mp4") || n.endsWith(".mov") || n.endsWith(".mkv") ||
            n.endsWith(".avi") || n.endsWith(".webm") -> Icons.Filled.VideoFile
        n.endsWith(".zip") || n.endsWith(".rar") || n.endsWith(".7z") ||
            n.endsWith(".gz") || n.endsWith(".tar") -> Icons.Filled.Archive
        n.endsWith(".pdf") -> Icons.Filled.PictureAsPdf
        n.endsWith(".txt") || n.endsWith(".md") || n.endsWith(".json") ||
            n.endsWith(".csv") || n.endsWith(".log") -> Icons.Filled.Description
        else -> Icons.Filled.InsertDriveFile
    }
}
