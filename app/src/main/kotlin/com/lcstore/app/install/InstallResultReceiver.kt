package com.lcstore.app.install

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import com.lcstore.app.data.install.platform.InstallResultHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class InstallResultReceiver : BroadcastReceiver(), KoinComponent {

    private val resultHandler: InstallResultHandler by inject()

    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getStringExtra(EXTRA_TASK_ID) ?: return
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        val message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)

        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            val confirmIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(Intent.EXTRA_INTENT)
            }
            confirmIntent?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (confirmIntent != null) {
                runCatching { context.startActivity(confirmIntent) }
            }
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    resultHandler.onPendingUserAction(taskId)
                } finally {
                    pendingResult.finish()
                }
            }
            return
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                resultHandler.onResult(taskId, status, message)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_INSTALL_RESULT = "com.lcstore.app.action.INSTALL_RESULT"
        const val EXTRA_TASK_ID = "task_id"
        const val EXTRA_PACKAGE_NAME = "package_name"
        const val EXTRA_DISPLAY_NAME = "display_name"
    }
}
