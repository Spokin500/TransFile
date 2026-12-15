package com.esp32.transfile.ui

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
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.esp32.transfile.AppViewModel
import com.esp32.transfile.UiState
import com.esp32.transfile.data.fmtSize
import com.esp32.transfile.ui.theme.AccentColor
import com.esp32.transfile.ui.theme.DangerColor
import com.esp32.transfile.ui.theme.PrimaryColor
import com.esp32.transfile.ui.theme.WarnColor

@Composable
fun SettingsScreen(state: UiState, vm: AppViewModel) {
    var ssid by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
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

        // ---------------- Ev Wi-Fi (STA) ----------------
        CardBox {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Wifi, contentDescription = null, tint = PrimaryColor)
                Spacer(Modifier.width(8.dp))
                Text("Ev Wi-Fi ağına bağla (STA)", fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "ESP32'yi ev modeminize bağlar; böylece aynı ağdaki tüm cihazlardan erişilebilir. " +
                    "Boş bırakıp kaydederseniz bağlantı kapatılır.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = ssid,
                onValueChange = { ssid = it },
                singleLine = true,
                label = { Text("Wi-Fi adı (SSID)") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = pass,
                onValueChange = { pass = it },
                singleLine = true,
                label = { Text("Şifre") },
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = { vm.setWifi(ssid, pass) },
                enabled = !state.busy,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(if (state.busy) "Bağlanıyor…" else "Kaydet ve bağlan")
            }
            if (info?.staConnected == true) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "Şu an bağlı: ${info.staIp}",
                    style = MaterialTheme.typography.bodySmall,
                    color = AccentColor
                )
            }
        }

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
private fun WarnLine(text: String) {
    Row(Modifier.padding(vertical = 3.dp)) {
        Text("•  ", color = WarnColor)
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
