package com.lcstore.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lcstore.app.BuildConfig
import com.lcstore.app.domain.model.download.DownloadPhase
import com.lcstore.app.domain.model.download.DownloadState
import com.lcstore.app.domain.model.installer.InstallerMode
import com.lcstore.app.domain.repository.ReleaseTokenState
import com.lcstore.app.ui.components.AppIconCard
import com.lcstore.app.ui.components.BentoCard
import com.lcstore.app.ui.components.FormatUtils
import com.lcstore.app.ui.model.SourceCatalog
import com.lcstore.app.ui.theme.ThemeMode
import com.lcstore.app.ui.viewmodel.GithubLoginUiState
import com.lcstore.app.ui.viewmodel.SettingsUiState

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    downloads: Map<String, DownloadState>,
    githubToken: ReleaseTokenState,
    githubLogin: GithubLoginUiState,
    onInstallDownloaded: (String) -> Unit,
    onCancelDownload: (String) -> Unit,
    onClearDownload: (String) -> Unit,
    onStartGithubLogin: () -> Unit,
    onCancelGithubLogin: () -> Unit,
    onLogoutGithub: () -> Unit,
    onOpenAbout: () -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetAmoledBlack: (Boolean) -> Unit,
    onSetAutoTranslate: (Boolean) -> Unit,
    onSetInstallerMode: (InstallerMode) -> Unit,
    onSetSaveToDownloads: (Boolean) -> Unit,
    onSetDeltaUpdate: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val activeDownloads = downloads.values.toList()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column {
                Text("SETTINGS & TOOLS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Text("设置", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.ExtraBold)
            }
        }

        // 1. Download Center (Integrated into Settings!)
        item {
            BentoCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Download, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            Text("下载中心", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = if (activeDownloads.isEmpty()) "空闲" else "${activeDownloads.size} 个任务",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    if (activeDownloads.isEmpty()) {
                        Text(
                            text = "当前暂无进行中的下载任务。下载的 APK、增量补丁与开源模块将在此展示进度。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        activeDownloads.forEachIndexed { idx, task ->
                            if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    AppIconCard(task.icon, task.displayName, size = 40.dp, cornerRadius = 11.dp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(task.displayName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        val statusText = when (task.phase) {
                                            DownloadPhase.QUEUED -> "排队中…"
                                            DownloadPhase.DOWNLOADING -> buildString {
                                                append("下载中 ${task.progress ?: 0}%")
                                                val spd = FormatUtils.formatSpeed(task.bytesPerSecond)
                                                if (spd.isNotBlank()) append(" · $spd")
                                            }
                                            DownloadPhase.FINALIZING -> "校验并准备安装…"
                                            DownloadPhase.INSTALLING -> "正在安装…"
                                            DownloadPhase.AWAITING_USER_ACTION -> "等待系统确认"
                                            DownloadPhase.DOWNLOADED -> "已下载，点击安装"
                                            DownloadPhase.PAUSED -> "已暂停"
                                            DownloadPhase.FAILED -> when {
                                                task.errorMessage.contains("install unknown apps", true) -> "请先授予「安装未知应用」权限"
                                                task.errorMessage.isNotBlank() -> task.errorMessage
                                                else -> "下载或安装失败"
                                            }
                                        }
                                        Text(
                                            text = statusText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (task.phase == DownloadPhase.FAILED) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                        )
                                    }
                                    if (task.isComplete) {
                                        Surface(
                                            onClick = { onInstallDownloaded(task.packageName) },
                                            shape = RoundedCornerShape(999.dp),
                                            color = MaterialTheme.colorScheme.primary,
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Icon(Icons.Rounded.InstallMobile, null, tint = Color.White, modifier = Modifier.size(14.dp))
                                                Text("安装", style = MaterialTheme.typography.labelMedium, color = Color.White)
                                            }
                                        }
                                    } else {
                                        IconButton(
                                            onClick = {
                                                if (task.phase == DownloadPhase.FAILED) onClearDownload(task.packageName)
                                                else onCancelDownload(task.packageName)
                                            },
                                        ) {
                                            Icon(Icons.Rounded.Close, contentDescription = "取消", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                                if (task.phase == DownloadPhase.DOWNLOADING || task.phase == DownloadPhase.FINALIZING) {
                                    val p = task.progress
                                    if (p != null) {
                                        LinearProgressIndicator(
                                            progress = { (p / 100f).coerceIn(0f, 1f) },
                                            modifier = Modifier.fillMaxWidth().height(4.dp),
                                        )
                                    } else {
                                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(4.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. GitHub Account Login (OAuth Device Flow — boosts API limit from 60/hr to 5000/hr!)
        item {
            BentoCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Code, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            Text("GitHub 账号授权", style = MaterialTheme.typography.titleMedium)
                        }
                        githubLogin.quota?.let { (rem, lim) ->
                            Text("额度 $rem/$lim", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }

                    if (githubToken.loggedIn) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text("已登录 @${githubToken.login.ifBlank { "GitHub 用户" }}", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                                Text("GitHub 开源榜单与历史 Release 额度已提升至 5000次/小时", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            OutlinedButton(onClick = onLogoutGithub, shape = RoundedCornerShape(999.dp)) {
                                Text("退出")
                            }
                        }
                    } else if (githubLogin.deviceStart != null) {
                        val start = githubLogin.deviceStart
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "请复制下方 8 位设备码并在浏览器中完成 GitHub 授权（已等待 ${githubLogin.waitingSeconds}s）：",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = start.userCode,
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(14.dp),
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText("GitHub Code", start.userCode))
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(start.verifyUrl)).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        runCatching { context.startActivity(intent) }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Rounded.OpenInNew, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(6.dp))
                                    Text("复制并去授权")
                                }
                                OutlinedButton(onClick = onCancelGithubLogin, shape = RoundedCornerShape(14.dp)) {
                                    Text("取消")
                                }
                            }
                        }
                    } else {
                        Text(
                            text = githubLogin.error ?: "匿名访问 GitHub 每小时仅 60 次限额，容易导致开源页加载失败。通过官方设备码登录即可解锁 5000 次/小时额度。",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (githubLogin.error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = onStartGithubLogin,
                            enabled = !githubLogin.isStarting,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            if (githubLogin.isStarting) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                                Spacer(Modifier.size(8.dp))
                            }
                            Text(if (githubLogin.isStarting) "正在获取设备码…" else "使用 GitHub 设备码登录")
                        }
                    }
                }
            }
        }

        // 3. Installer Mode (With REAL Permission & Runtime Verification!)
        item {
            BentoCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("安装器选择（切换时自动检测权限）", style = MaterialTheme.typography.titleMedium)
                    val installerOptions = listOf(
                        InstallerMode.STANDARD to ("系统标准安装" to "检测「安装未知应用」权限，兼容性最佳"),
                        InstallerMode.SHIZUKU to ("Shizuku 免 Root 静默安装" to "检测 Shizuku 运行状态并拉起授权"),
                        InstallerMode.DHIZUKU to ("Dhizuku 设备所有者静默安装" to "检测 Dhizuku 环境是否就绪"),
                        InstallerMode.ROOT to ("Root 特权静默安装" to "实时验证 su 超级用户权限"),
                        InstallerMode.THIRD_PARTY to ("交由第三方安装器" to "导出 APK 后交由外部安装器处理"),
                    )
                    installerOptions.forEachIndexed { idx, (mode, info) ->
                        if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSetInstallerMode(mode) }
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(info.first, style = MaterialTheme.typography.bodyLarge)
                                Text(info.second, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (state.installerMode == mode) {
                                Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }

        // 4. Translation, Appearance & Download Preferences
        item {
            BentoCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text("翻译、外观与下载", style = MaterialTheme.typography.titleMedium)

                    val modes = listOf(ThemeMode.SYSTEM to "跟随系统", ThemeMode.LIGHT to "浅色", ThemeMode.DARK to "深色")
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        modes.forEachIndexed { i, (mode, label) ->
                            SegmentedButton(
                                selected = state.themeMode == mode,
                                onClick = { onSetThemeMode(mode) },
                                shape = SegmentedButtonDefaults.itemShape(i, modes.size),
                            ) {
                                Text(label, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    SwitchRow("自动翻译英文介绍", "自动检测并翻译英文应用简介与更新日志", state.autoTranslateEnabled, onSetAutoTranslate)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    SwitchRow("AMOLED 纯黑背景", "深色模式下使用纯黑画布", state.amoledBlack, onSetAmoledBlack)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    SwitchRow("本地差分增量合成", "可用时仅下载补丁包并在本机合成完整 APK", state.deltaUpdateEnabled, onSetDeltaUpdate)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    SwitchRow("保留 APK 到系统下载目录", "安装后在 Download 目录保留安装包副本", state.saveToDownloads, onSetSaveToDownloads)
                }
            }
        }

        // 5. About, Author, Disclaimer & GitHub Link
        item {
            BentoCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 24.dp,
                onClick = onOpenAbout,
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("关于 LC Store · 作者与免责声明", style = MaterialTheme.typography.titleMedium)
                        Text("查看详情 →", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }
                    Text(
                        text = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) · 已聚合 ${SourceCatalog.all.size} 个应用源",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "点击查看开发者信息、GitHub 开源仓库链接、完整免责声明与开源致谢。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
