package com.lcstore.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lcstore.app.domain.model.download.DownloadPhase
import com.lcstore.app.domain.model.download.DownloadState
import com.lcstore.app.domain.model.market.AppSource
import com.lcstore.app.domain.model.market.MarketAppInfo
import com.lcstore.app.domain.repository.FavoriteApp
import com.lcstore.app.ui.components.AppIconCard
import com.lcstore.app.ui.components.BentoCard
import com.lcstore.app.ui.components.FormatUtils
import com.lcstore.app.ui.components.SourcePill
import com.lcstore.app.ui.model.SourceCatalog
import com.lcstore.app.ui.viewmodel.MineUiState

@Composable
private fun SubPageHeader(title: String, subtitle: String, onBack: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            onClick = onBack,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回", modifier = Modifier.padding(10.dp).size(20.dp))
        }
        Column {
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            Text(title, style = MaterialTheme.typography.headlineMedium)
        }
    }
}

@Composable
fun UpdatesSubScreen(
    state: MineUiState,
    onBack: () -> Unit,
    onCheckUpdates: () -> Unit,
    onUpdateAll: () -> Unit,
    onToggleUpdateSource: (AppSource) -> Unit,
    onDownloadUpdate: (MarketAppInfo) -> Unit,
    onOpenAppDetail: (MarketAppInfo) -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { SubPageHeader("聚合应用更新", "UPDATES", onBack) }

        item {
            val updateCandidates = listOf(
                AppSource.XIAOMI, AppSource.WANDOUJIA, AppSource.VIVO, AppSource.OPPO,
                AppSource.HUAWEI, AppSource.HONOR, AppSource.COOLAPK,
                AppSource.TENCENT, AppSource.FDROID, AppSource.LSPOSED, AppSource.GOOGLE,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(updateCandidates) { source ->
                    val meta = SourceCatalog.metaOf(source)
                    FilterChip(
                        selected = source in state.updateSources,
                        onClick = { onToggleUpdateSource(source) },
                        label = { Text(meta.shortTitle, style = MaterialTheme.typography.labelMedium) },
                        shape = RoundedCornerShape(999.dp),
                    )
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onCheckUpdates,
                    enabled = !state.isCheckingUpdates,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    if (state.isCheckingUpdates) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    } else {
                        Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.size(6.dp))
                    Text(if (state.isCheckingUpdates) state.checkingLabel.ifBlank { "并行检查中…" } else "立即检查更新", maxLines = 1)
                }
                if (state.updates.isNotEmpty()) {
                    Surface(
                        onClick = onUpdateAll,
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            text = "全部更新 (${state.updates.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        if (state.updates.isEmpty() && !state.isCheckingUpdates) {
            item {
                BentoCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.SystemUpdateAlt, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                        Text("暂无待更新应用", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = state.updateError ?: "已支持多源并行比对，点击上方按钮即可扫描",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            items(state.updates, key = { "${it.packageName}:${it.source.token}" }) { app ->
                BentoCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, onClick = { onOpenAppDetail(app) }) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        AppIconCard(app.icon, app.displayName, size = 50.dp, cornerRadius = 14.dp)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(app.displayName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = "${app.installedVersionName.ifBlank { "旧版" }} → v${app.versionName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SourcePill(source = app.source)
                                if (app.apkSize > 0) {
                                    Text(FormatUtils.formatSize(app.apkSize), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        Surface(
                            onClick = { onDownloadUpdate(app) },
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primary,
                        ) {
                            Text(
                                text = "更新",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DownloadsSubScreen(
    downloads: Map<String, DownloadState>,
    onBack: () -> Unit,
    onInstallDownloaded: (String) -> Unit,
    onCancelDownload: (String) -> Unit,
    onClearDownload: (String) -> Unit,
) {
    val tasks = downloads.values.toList()
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { SubPageHeader("下载管理中心", "DOWNLOADS", onBack) }

        if (tasks.isEmpty()) {
            item {
                BentoCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.Download, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                        Text("下载队列为空", style = MaterialTheme.typography.titleMedium)
                        Text("正在下载与已完成的安装包将显示在此处", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        } else {
            items(tasks, key = { "${it.packageName}:${it.versionCode}" }) { task ->
                BentoCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            AppIconCard(task.icon, task.displayName, size = 46.dp, cornerRadius = 13.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(task.displayName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                val statusText = when (task.phase) {
                                    DownloadPhase.QUEUED -> "排队中…"
                                    DownloadPhase.DOWNLOADING -> buildString {
                                        append("下载中 ${task.progress ?: 0}%")
                                        val spd = FormatUtils.formatSpeed(task.bytesPerSecond)
                                        if (spd.isNotBlank()) append(" · $spd")
                                    }
                                    DownloadPhase.FINALIZING -> "校验并准备安装…"
                                    DownloadPhase.INSTALLING -> "正在安装…"
                                    DownloadPhase.AWAITING_USER_ACTION -> "等待系统安装确认"
                                    DownloadPhase.DOWNLOADED -> "已下载完成，点击安装"
                                    DownloadPhase.PAUSED -> "已暂停"
                                    DownloadPhase.FAILED -> when {
                                        task.errorMessage.contains("install unknown apps", true) -> "请先开启「安装未知应用」权限"
                                        task.errorMessage.isNotBlank() -> task.errorMessage
                                        else -> "下载或安装失败"
                                    }
                                }
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (task.phase == DownloadPhase.FAILED) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (task.isComplete) {
                                Surface(
                                    onClick = { onInstallDownloaded(task.packageName) },
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(Icons.Rounded.InstallMobile, null, tint = Color.White, modifier = Modifier.size(14.dp))
                                        Text("安装", style = MaterialTheme.typography.labelLarge, color = Color.White, maxLines = 1)
                                    }
                                }
                            } else {
                                IconButton(
                                    onClick = {
                                        if (task.phase == DownloadPhase.FAILED) onClearDownload(task.packageName)
                                        else onCancelDownload(task.packageName)
                                    },
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "取消")
                                }
                            }
                        }
                        if (task.phase == DownloadPhase.DOWNLOADING || task.phase == DownloadPhase.FINALIZING) {
                            val p = task.progress
                            if (p != null) {
                                LinearProgressIndicator(progress = { (p / 100f).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().height(5.dp))
                            } else {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(5.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VaultSubScreen(
    state: MineUiState,
    favorites: List<FavoriteApp>,
    onBack: () -> Unit,
    onOpenFavorite: (FavoriteApp) -> Unit,
    onOpenAppDetail: (MarketAppInfo) -> Unit,
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { SubPageHeader("收藏与已安装", "VAULT", onBack) }
        item {
            val labels = listOf("我的收藏 (${favorites.size})", "已安装 (${state.installedApps.size})")
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                labels.forEachIndexed { i, label ->
                    SegmentedButton(
                        selected = tab == i,
                        onClick = { tab = i },
                        shape = SegmentedButtonDefaults.itemShape(i, labels.size),
                    ) {
                        Text(label, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
        if (tab == 0) {
            if (favorites.isEmpty()) {
                item {
                    BentoCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.Bookmark, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
                            Spacer(Modifier.height(6.dp))
                            Text("暂无收藏应用", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            } else {
                items(favorites, key = { "${it.source.token}:${it.appId}:${it.packageName}" }) { fav ->
                    BentoCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp, onClick = { onOpenFavorite(fav) }) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            AppIconCard(fav.icon, fav.displayName, size = 44.dp, cornerRadius = 12.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(fav.displayName, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                                SourcePill(source = fav.source)
                            }
                        }
                    }
                }
            }
        } else {
            items(state.installedApps, key = { it.packageName }) { pkg ->
                BentoCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 18.dp,
                    onClick = {
                        onOpenAppDetail(
                            MarketAppInfo(
                                appId = 0L,
                                packageName = pkg.packageName,
                                displayName = pkg.packageName.substringAfterLast('.'),
                                publisherName = "",
                                versionName = pkg.versionName,
                                versionCode = pkg.versionCode,
                                icon = "",
                                apkSize = 0L,
                                ratingScore = 0.0,
                                source = AppSource.WANDOUJIA,
                            ),
                        )
                    },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(pkg.packageName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("v${pkg.versionName} (${pkg.versionCode})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("历史版本 →", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}
