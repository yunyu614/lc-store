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
import com.lcstore.app.domain.model.market.MarketAppInfo
import com.lcstore.app.domain.repository.MarketSourceRepository
import com.lcstore.app.domain.repository.UpdatePreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

object AutoUpdateScheduler {
    private const val JOB_ID = 202612
    private const val INTERVAL_MS = 12L * 60L * 60L * 1000L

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
    private val updatePrefs: UpdatePreferencesRepository by inject()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var activeJob: Job? = null

    override fun onStartJob(params: JobParameters?): Boolean {
        activeJob?.cancel()
        activeJob = scope.launch {
            try {
                val uiPrefs = getSharedPreferences("lcstore_ui_prefs", Context.MODE_PRIVATE)
                val configuredSources = uiPrefs.getString("update_sources", null)
                    ?.split(',')
                    ?.mapNotNull { name -> runCatching { AppSource.valueOf(name) }.getOrNull() }
                    ?.takeIf { it.isNotEmpty() }
                    ?: listOf(AppSource.XIAOMI, AppSource.WANDOUJIA, AppSource.FDROID)
                val merged = linkedMapOf<String, MarketAppInfo>()
                for (source in configuredSources) {
                    runCatching {
                        marketSource.checkUpdatesFlow(source).collect { batch ->
                            for (item in batch) {
                                if (updatePrefs.isIgnored(item)) continue
                                val existing = merged[item.packageName]
                                if (existing == null || item.versionCode > existing.versionCode) {
                                    merged[item.packageName] = item
                                }
                            }
                        }
                    }
                }
                if (merged.isEmpty()) return@launch

                // Android 12+ 不允许后台 JobService 直接启动下载/安装前台服务。
                // 后台只负责发现更新并通知；下载与安装由用户打开应用后确认。
                postUpdateNotification(
                    title = "LC Store 发现 ${merged.size} 个应用可更新",
                    text = "后台仅检查并通知，点击打开 LC Store 更新",
                )
            } finally {
                jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        activeJob?.cancel()
        activeJob = null
        return true
    }

    private fun postUpdateNotification(title: String, text: String) {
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
            .setContentTitle(title)
            .setContentText(text)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        runCatching { mgr.notify(202602, notification) }
    }
}
