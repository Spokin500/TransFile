package com.esp32.transfile.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.esp32.transfile.AppViewModel
import com.esp32.transfile.UiState
import com.esp32.transfile.data.WifiNet
import com.esp32.transfile.data.fmtSize
import com.esp32.transfile.ui.theme.AccentColor
import com.esp32.transfile.ui.theme.DangerColor
import com.esp32.transfile.ui.theme.PrimaryColor
import com.esp32.transfile.ui.theme.WarnColor

@Composable
fun SettingsScreen(state: UiState, vm: AppViewModel) {
    var confirmFormat by remember { mutableStateOf(false) }
    var confirmReboot by remember { mutableStateOf(false) }

    val info = state.info

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(18.dp)
    ) {
        Text("Ayarlar", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))

        // ---------------- İnternet kurulumu (Wi-Fi tarama + NAT) ----------------
        WifiSetupCard(state, vm)

        Spacer(Modifier.height(14.dp))

        // ---------------- Büyük veri uyarısı ----------------
        CardBox {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Info, contentDescription = null, tint = WarnColor)
                Spacer(Modifier.width(8.dp))
                Text("Büyük veri uyarısı", fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(8.dp))
            WarnLine("ESP32'nin toplam depolaması yalnızca ~${fmtSize(info?.fsTotal ?: 1900544)} kadardır (LittleFS).")
            WarnLine("Bu alan uygulama kodunun kapladığı alandan ayrıdır; OTA/çift uygulama yoksa maksimumdur.")
            WarnLine("Bu boyuttan büyük dosyalar yüklenemez; firmware 507 kodu ile reddeder.")
            WarnLine("Çok parçalı (streaming) yükleme sayesinde RAM dolmaz, ama disk dolabilir.")
            WarnLine("Büyük dosyalar için: dosyayı parçalara bölün veya SD kart modülü ekleyin.")
        }

        Spacer(Modifier.height(14.dp))

        // ---------------- Cihaz özeti ----------------
        CardBox {
            SectionTitle("Cihaz özeti")
            StatRow("Ad", info?.name ?: "-")
            StatRow("Host", state.host)
            StatRow("AP IP", info?.apIp ?: "-")
            StatRow("Firmware", info?.fw ?: "-")
            StatRow("Depolama boş", fmtSize(info?.fsFree ?: 0))
        }

        Spacer(Modifier.height(14.dp))

        // ---------------- Tehlikeli işlemler ----------------
        CardBox {
            SectionTitle("Bakım")
            OutlinedButton(
                onClick = { confirmReboot = true },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("ESP32'yi yeniden başlat")
            }
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = { confirmFormat = true },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = DangerColor)
            ) {
                Icon(Icons.Filled.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Depolamayı biçimlendir")
            }
        }

        Spacer(Modifier.height(14.dp))

        OutlinedButton(
            onClick = { vm.disconnect() },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Bağlantıyı kes")
        }

        Spacer(Modifier.height(24.dp))
    }

    if (confirmFormat) {
        AlertDialog(
            onDismissRequest = { confirmFormat = false },
            title = { Text("Depolamayı biçimlendir") },
            text = { Text("Tüm dosyalar kalıcı olarak silinecek. Emin misiniz?") },
            confirmButton = {
                TextButton(onClick = { vm.format(); confirmFormat = false }) {
                    Text("Biçimlendir", color = DangerColor)
                }
            },
            dismissButton = { TextButton(onClick = { confirmFormat = false }) { Text("Vazgeç") } }
        )
    }

    if (confirmReboot) {
        AlertDialog(
            onDismissRequest = { confirmReboot = false },
            title = { Text("Yeniden başlat") },
            text = { Text("ESP32 yeniden başlatılacak ve bağlantı kesilecek. Devam?") },
            confirmButton = {
                TextButton(onClick = { vm.reboot(); confirmReboot = false }) { Text("Başlat") }
            },
            dismissButton = { TextButton(onClick = { confirmReboot = false }) { Text("Vazgeç") } }
        )
    }
}

@Composable
private fun WifiSetupCard(state: UiState, vm: AppViewModel) {
    var dialogSsid by remember { mutableStateOf<String?>(null) }
    var dialogPass by remember { mutableStateOf("") }
    val info = state.info

    CardBox {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Wifi, contentDescription = null, tint = PrimaryColor)
            Spacer(Modifier.width(8.dp))
            Text("İnternet Kurulumu (Wi-Fi)", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            if (info?.staConnected == true) {
                Text(
                    if (info.internet) "İnternet açık" else "Wi-Fi bağlı",
                    color = AccentColor,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
            } else {
                Text(
                    "bağlı değil",
                    color = WarnColor,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "Çevredeki Wi-Fi ağlarını tarayın, ağa dokunup şifresini girin. ESP32 o ağa bağlanır ve " +
                "interneti kendi ağına da paylaşır (NAT).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = { vm.scanWifi() },
                enabled = !state.scanningWifi,
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                if (state.scanningWifi) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(if (state.scanningWifi) "Taranıyor…" else "Ağları Tara")
            }
            OutlinedButton(
                onClick = { vm.setWifi("", "") },
                enabled = !state.busy,
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(14.dp)
            ) { Text("Ayrıl") }
        }

        if (info?.staConnected == true) {
            Spacer(Modifier.height(8.dp))
            Text(
                "Şu an bağlı: ${info.staIp}" + if (info.rssi != 0) " · RSSI ${info.rssi} dBm" else "",
                style = MaterialTheme.typography.bodySmall,
                color = AccentColor
            )
        }

        if (state.wifiNets.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            state.wifiNets.forEach { net ->
                WifiRow(net) {
                    if (net.enc) {
                        dialogSsid = net.ssid
                        dialogPass = ""
                    } else {
                        vm.setWifi(net.ssid, "")
                    }
                }
            }
        } else if (!state.scanningWifi) {
            Spacer(Modifier.height(10.dp))
            Text(
                "Başlamak için \"Ağları Tara\" butonuna basın.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (dialogSsid != null) {
        AlertDialog(
            onDismissRequest = { dialogSsid = null },
            title = { Text("Wi-Fi Şifresi") },
            text = {
                Column {
                    Text(
                        dialogSsid ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = dialogPass,
                        onValueChange = { dialogPass = it },
                        singleLine = true,
                        label = { Text("Şifre") },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { vm.setWifi(dialogSsid!!, dialogPass); dialogSsid = null }) {
                    Text("Bağlan")
                }
            },
            dismissButton = { TextButton(onClick = { dialogSsid = null }) { Text("İptal") } }
        )
    }
}

@Composable
private fun WifiRow(net: WifiNet, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            if (net.enc) Icons.Filled.Lock else Icons.Filled.Wifi,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(net.ssid, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                "${net.rssi} dBm · kanal ${net.ch}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            "●".repeat(net.level) + "○".repeat(4 - net.level),
            color = AccentColor,
            style = MaterialTheme.typography.labelSmall
        )
    }
}

@Composable
private fun WarnLine(text: String) {
    Row(Modifier.padding(vertical = 3.dp)) {
        Text("•  ", color = WarnColor)
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
