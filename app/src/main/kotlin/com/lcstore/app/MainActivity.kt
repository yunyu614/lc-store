package com.lcstore.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.lcstore.app.ui.LCStoreApp

class MainActivity : ComponentActivity() {
    private var deepLinkPackage by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        deepLinkPackage = extractMarketPackage(intent)
        setContent {
            LCStoreApp(
                deepLinkPackage = deepLinkPackage,
                onConsumeDeepLink = { deepLinkPackage = null },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        extractMarketPackage(intent)?.let { deepLinkPackage = it }
    }

    private fun extractMarketPackage(intent: Intent?): String? {
        val uri = intent?.data ?: return null
        return uri.getQueryParameter("id")?.takeIf { it.isNotBlank() }
    }
}
