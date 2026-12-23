package com.lcstore.app.install

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.lcstore.app.data.install.platform.InstallResultHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * Listens for Android package install/replace/remove broadcasts so download/install
 * states reconcile immediately when Standard or Third-Party installers finish.
 */
class PackageChangeReceiver : BroadcastReceiver(), KoinComponent {
    private val resultHandler: InstallResultHandler by inject()

    override fun onReceive(context: Context, intent: Intent) {
        val pkg = intent.data?.schemeSpecificPart?.takeIf { it.isNotBlank() } ?: return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                resultHandler.onPackageChanged(pkg)
            } finally {
                pending.finish()
            }
        }
    }
}
