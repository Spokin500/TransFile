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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.esp32.transfile.AppViewModel
import com.esp32.transfile.UiState
import com.esp32.transfile.ui.theme.PrimaryColor

@Composable
fun ConnectScreen(state: UiState, vm: AppViewModel) {
    var host by remember { mutableStateOf(state.host) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(28.dp))

        Box(
            Modifier
                .size(84.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(PrimaryColor.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Filled.SwapVert,
                contentDescription = null,
                tint = PrimaryColor,
                modifier = Modifier.size(46.dp)
            )
        }

        Spacer(Modifier.height(16.dp))
        Text("ESP32 TransFile", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(
            "Kablosuz veri aktarım merkezi",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium
        )

        Spacer(Modifier.height(28.dp))

        CardBox {
            SectionTitle("Cihaz adresi")
            OutlinedTextField(
                value = host,
                onValueChange = { host = it; vm.updateHost(it) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("192.168.4.1") },
                leadingIcon = { Icon(Icons.Filled.Link, contentDescription = null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { vm.connect(host) })
            )
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = { vm.connect(host) },
                enabled = !state.connecting,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                if (state.connecting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(10.dp))
                    Text("Bağlanıyor…")
                } else {
                    Text("Bağlan", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        if (state.recents.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            CardBox {
                SectionTitle("Son kullanılan adresler")
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.recents.chunked(2).forEach { rowItems ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            rowItems.forEach { h ->
                                AssistChip(
                                    onClick = { host = h; vm.updateHost(h); vm.connect(h) },
                                    label = { Text(h) }
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        CardBox {
            SectionTitle("Nasıl bağlanılır?")
            HintStep("1", "Telefon → Ayarlar → Wi-Fi")
            HintStep("2", "Ağ seç:  ESP32-TransFile")
            HintStep("3", "Şifre:  transfile")
            HintStep("4", "Bu ekranda 'Bağlan'a bas")
            Spacer(Modifier.height(6.dp))
            Text(
                "Not: ESP32'nin interneti yoktur. Telefon \"internet yok\" uyarısı verse bile bağlantıyı koruyun.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.height(24.dp))
        Text(
            "ESP32 WROOM-32 · LittleFS · HTTP 80",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun HintStep(n: String, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 3.dp)) {
        Box(
            Modifier
                .size(22.dp)
                .clip(RoundedCornerShape(50))
                .background(PrimaryColor.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Text(n, color = PrimaryColor, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}
