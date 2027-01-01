package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.PesoJarApp
import com.example.ui.PesoJarViewModel
import com.example.ui.theme.PesoJarTheme

class MainActivity : ComponentActivity() {
    private val viewModel: PesoJarViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
            PesoJarTheme(themeMode = themeMode) {
                PesoJarApp(viewModel = viewModel)
            }
        }
    }
}
