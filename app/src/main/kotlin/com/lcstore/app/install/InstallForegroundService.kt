package com.lcstore.app.install

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.lcstore.app.data.install.platform.InstallTaskProcessor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import java.util.concurrent.atomic.AtomicInteger

class InstallForegroundService : Service() {

    private val processor: InstallTaskProcessor by inject()
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeTasks = AtomicInteger(0)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val taskId = intent?.getStringExtra(EXTRA_TASK_ID)
        val notification = buildNotification("正在处理下载与安装任务…")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        if (taskId.isNullOrBlank()) {
            if (activeTasks.get() <= 0) stopSelf(startId)
            return START_NOT_STICKY
        }

        activeTasks.incrementAndGet()
        serviceScope.launch {
            try {
                processor.process(taskId)
            } catch (t: Throwable) {
                runCatching { processor.onUnhandledFailure(taskId, t) }
            } finally {
                if (activeTasks.decrementAndGet() <= 0) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun ensureChannel() {
        val mgr = getSystemService(NotificationManager::class.java) ?: return
        if (mgr.getNotificationChannel(CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "应用下载与安装",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "LC Store 后台下载与安装包处理进度"
            }
            mgr.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(text: String): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle("LC Store")
            .setContentText(text)
            .setOngoing(true)
            .setSilent(true)
            .build()
    }

    companion object {
        const val ACTION_START_TASK = "com.lcstore.app.action.START_INSTALL_TASK"
        const val EXTRA_TASK_ID = "task_id"
        private const val CHANNEL_ID = "lcstore_install"
        private const val NOTIFICATION_ID = 202601
    }
}
