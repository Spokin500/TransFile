package com.esp32.transfile.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.esp32.transfile.AppViewModel
import com.esp32.transfile.Screen
import com.esp32.transfile.UiState

@Composable
fun TransFileApp(state: UiState, vm: AppViewModel) {
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(state.message, state.error) {
        val msg = state.error ?: state.message
        if (msg != null) {
            snackbar.showSnackbar(message = msg, withDismissAction = true)
            vm.clearMessages()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (state.connected) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    NavigationBarItem(
                        selected = state.screen == Screen.DASHBOARD,
                        onClick = { vm.goto(Screen.DASHBOARD) },
                        icon = { Icon(Icons.Filled.Dashboard, contentDescription = null) },
                        label = { Text("Cihaz") }
                    )
                    NavigationBarItem(
                        selected = state.screen == Screen.FILES,
                        onClick = { vm.goto(Screen.FILES) },
                        icon = { Icon(Icons.Filled.Folder, contentDescription = null) },
                        label = { Text("Dosyalar") }
                    )
                    NavigationBarItem(
                        selected = state.screen == Screen.SETTINGS,
                        onClick = { vm.goto(Screen.SETTINGS) },
                        icon = { Icon(Icons.Filled.Settings, contentDescription = null) },
                        label = { Text("Ayarlar") }
                    )
                }
            }
        }
    ) { padding ->
        Box(Modifier.padding(padding)) {
            when (state.screen) {
                Screen.CONNECT -> ConnectScreen(state, vm)
                Screen.DASHBOARD -> DashboardScreen(state, vm)
                Screen.FILES -> FilesScreen(state, vm)
                Screen.SETTINGS -> SettingsScreen(state, vm)
            }
        }
    }
}
