package com.lcstore.app.update

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.lcstore.app.MainActivity
import com.lcstore.app.domain.model.market.AppSource
import com.lcstore.app.domain.repository.MarketSourceRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

object AutoUpdateScheduler {
    private const val JOB_ID = 202612
    private const val INTERVAL_MS = 24L * 60L * 60L * 1000L

    fun sync(context: Context, enabled: Boolean, wifiOnly: Boolean) {
        val scheduler = context.getSystemService(JobScheduler::class.java) ?: return
        if (!enabled) {
            scheduler.cancel(JOB_ID)
            return
        }
        val info = JobInfo.Builder(JOB_ID, ComponentName(context, BackgroundUpdateJobService::class.java))
            .setPeriodic(INTERVAL_MS)
            .setRequiredNetworkType(if (wifiOnly) JobInfo.NETWORK_TYPE_UNMETERED else JobInfo.NETWORK_TYPE_ANY)
            .setPersisted(true)
            .build()
        runCatching { scheduler.schedule(info) }
    }
}

class BackgroundUpdateJobService : JobService(), KoinComponent {
    private val marketSource: MarketSourceRepository by inject()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartJob(params: JobParameters?): Boolean {
        scope.launch {
            try {
                val updates = linkedSetOf<String>()
                for (source in listOf(AppSource.XIAOMI, AppSource.WANDOUJIA)) {
                    val batch = runCatching { marketSource.checkUpdatesFlow(source).firstOrNull().orEmpty() }
                        .getOrDefault(emptyList())
                    batch.forEach { updates.add(it.packageName) }
                }
                if (updates.isNotEmpty()) {
                    postUpdateNotification(updates.size)
                }
            } finally {
                jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        scope.cancel()
        return true
    }

    private fun postUpdateNotification(count: Int) {
        val mgr = getSystemService(NotificationManager::class.java) ?: return
        val channelId = "lcstore_auto_update"
        if (mgr.getNotificationChannel(channelId) == null) {
            mgr.createNotificationChannel(
                NotificationChannel(channelId, "应用自动更新提醒", NotificationManager.IMPORTANCE_DEFAULT),
            )
        }
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            this,
            1001,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle("LC Store 发现 $count 个应用可更新")
            .setContentText("点击打开 LC Store 查看并一键更新")
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        runCatching { mgr.notify(202602, notification) }
    }
}
