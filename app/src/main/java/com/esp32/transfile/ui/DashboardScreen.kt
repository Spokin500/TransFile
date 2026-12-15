package com.esp32.transfile.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.esp32.transfile.AppViewModel
import com.esp32.transfile.Screen
import com.esp32.transfile.UiState
import com.esp32.transfile.data.fmtSize
import com.esp32.transfile.data.fmtUptime
import com.esp32.transfile.ui.theme.AccentColor
import com.esp32.transfile.ui.theme.PrimaryColor
import com.esp32.transfile.ui.theme.WarnColor
import kotlinx.coroutines.delay

@Composable
fun DashboardScreen(state: UiState, vm: AppViewModel) {
    // Dashboard açıkken her 5 sn'de bilgi tazele (canlı izleme)
    LaunchedEffect(Unit) {
        while (true) {
            vm.refreshInfo()
            delay(5000)
        }
    }

    val info = state.info

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(18.dp)
    ) {
        // ---- Başlık ----
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    info?.name?.ifEmpty { "ESP32 TransFile" } ?: "ESP32 TransFile",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(state.host, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Pill("BAĞLI", AccentColor)
        }

        Spacer(Modifier.height(16.dp))

        // ---- Depolama ----
        CardBox {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Storage, contentDescription = null, tint = PrimaryColor)
                Spacer(Modifier.width(8.dp))
                Text("Depolama (LittleFS)", fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(12.dp))
            StorageBar(used = info?.fsUsed ?: 0, total = info?.fsTotal ?: 1)
        }

        Spacer(Modifier.height(14.dp))

        // ---- Hızlı eylemler ----
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = { vm.refreshInfo() },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Yenile")
            }
            OutlinedButton(
                onClick = { vm.goto(Screen.FILES) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Filled.Folder, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Dosyalar")
            }
        }

        Spacer(Modifier.height(14.dp))

        // ---- Donanım ----
        CardBox {
            SectionTitle("Donanım")
            StatRow("Yonga", info?.chip ?: "-")
            StatRow("Çekirdek / CPU", "${info?.cores ?: 0} çekirdek · ${info?.cpuMhz ?: 0} MHz")
            StatRow("Flash", fmtSize(info?.flashSize ?: 0))
            StatRow("Firmware boyutu", fmtSize(info?.sketchSize ?: 0))
            StatRow("Firmware", info?.fw ?: "-")
            StatRow("MAC", info?.mac ?: "-")
        }

        Spacer(Modifier.height(14.dp))

        // ---- Bellek ----
        CardBox {
            SectionTitle("Bellek (RAM)")
            StatRow("Boş heap", fmtSize(info?.freeHeap ?: 0))
            StatRow("En düşük boş", fmtSize(info?.minFreeHeap ?: 0))
            StatRow("Toplam heap", fmtSize(info?.heapSize ?: 0))
        }

        Spacer(Modifier.height(14.dp))

        // ---- Ağ ----
        CardBox {
            SectionTitle("Ağ")
            StatRow("AP SSID", info?.apSsid ?: "-")
            StatRow("AP IP", info?.apIp ?: "-")
            StatRow("Bağlı istemci", "${info?.clients ?: 0} cihaz")
            StatRow("STA bağlı mı", if (info?.staConnected == true) "Evet (${info.staIp})" else "Hayır")
            StatRow("Sinyal (RSSI)", if ((info?.rssi ?: 0) != 0) "${info?.rssi} dBm" else "-")
            StatRow("mDNS", info?.mdns ?: "-")
        }

        Spacer(Modifier.height(14.dp))

        // ---- Çalışma süresi ----
        CardBox {
            SectionTitle("Çalışma süresi")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Timer, contentDescription = null, tint = WarnColor)
                Spacer(Modifier.width(8.dp))
                Text(
                    info?.uptime?.ifEmpty { fmtUptime(info?.uptimeSec ?: 0) } ?: "-",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(Modifier.height(24.dp))
    }
}
