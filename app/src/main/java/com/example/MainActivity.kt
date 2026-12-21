package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.navigation.KotobaApp
import com.example.core.navigation.KotobaViewModel
import com.example.ui.theme.KotobaTheme

class MainActivity : ComponentActivity() {
    private val viewModel: KotobaViewModel by viewModels()
    private var pendingDeepLink by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingDeepLink = extractDeepLink(intent)
        enableEdgeToEdge()
        setContent {
            val prefs by viewModel.prefs.collectAsStateWithLifecycle()
            KotobaTheme(themeMode = prefs.themeMode) {
                KotobaApp(
                    viewModel = viewModel,
                    deepLinkPath = pendingDeepLink,
                    onDeepLinkConsumed = { pendingDeepLink = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        pendingDeepLink = extractDeepLink(intent)
    }

    private fun extractDeepLink(intent: Intent?): String? {
        val data = intent?.data ?: return null
        if (data.scheme != "kotoba" || data.host != "app") return null
        return data.path?.trimStart('/')
    }
}
