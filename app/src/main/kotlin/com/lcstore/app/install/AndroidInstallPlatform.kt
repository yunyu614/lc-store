package com.lcstore.app.install

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.net.Uri
import android.os.Build
import androidx.core.content.ContextCompat
import com.lcstore.app.data.install.platform.ExternalInstallerLauncher
import com.lcstore.app.data.install.platform.InstallStatusIntentFactory
import com.lcstore.app.data.install.platform.InstallTaskLauncher
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

internal class InstallTaskLauncherImpl(
    private val context: Context,
) : InstallTaskLauncher {
    override fun start(taskId: String) {
        val intent = Intent(context, InstallForegroundService::class.java).apply {
            action = InstallForegroundService.ACTION_START_TASK
            putExtra(InstallForegroundService.EXTRA_TASK_ID, taskId)
        }
        runCatching {
            ContextCompat.startForegroundService(context, intent)
        }.onFailure {
            context.startService(intent)
        }
    }
}

internal class InstallStatusIntentFactoryImpl(
    private val context: Context,
) : InstallStatusIntentFactory {
    override fun create(
        taskId: String,
        sessionId: Int,
        packageName: String,
        displayName: String,
    ): IntentSender {
        val intent = Intent(context, InstallResultReceiver::class.java).apply {
            action = InstallResultReceiver.ACTION_INSTALL_RESULT
            putExtra(InstallResultReceiver.EXTRA_TASK_ID, taskId)
            putExtra(InstallResultReceiver.EXTRA_PACKAGE_NAME, packageName)
            putExtra(InstallResultReceiver.EXTRA_DISPLAY_NAME, displayName)
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
        return PendingIntent.getBroadcast(context, sessionId, intent, flags).intentSender
    }
}

internal class ExternalInstallerLauncherImpl(
    private val context: Context,
) : ExternalInstallerLauncher {
    override fun launch(packageName: String, artifactUris: List<String>) {
        val firstUri = artifactUris.firstOrNull()?.let { Uri.parse(it) } ?: return
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(firstUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (packageName.isNotBlank()) {
                setPackage(packageName)
            }
        }
        runCatching { context.startActivity(intent) }
            .onFailure {
                val fallback = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(firstUri, "application/vnd.android.package-archive")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(fallback)
            }
    }
}

val androidInstallPlatformModule = module {
    singleOf(::InstallTaskLauncherImpl) { bind<InstallTaskLauncher>() }
    singleOf(::InstallStatusIntentFactoryImpl) { bind<InstallStatusIntentFactory>() }
    singleOf(::ExternalInstallerLauncherImpl) { bind<ExternalInstallerLauncher>() }
}
