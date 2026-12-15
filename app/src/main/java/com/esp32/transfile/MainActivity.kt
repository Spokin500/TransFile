package com.esp32.transfile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.esp32.transfile.ui.TransFileApp
import com.esp32.transfile.ui.theme.TransFileTheme

class MainActivity : ComponentActivity() {

    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            TransFileTheme {
                val state by vm.state.collectAsState()
                TransFileApp(state = state, vm = vm)
            }
        }
    }
}
