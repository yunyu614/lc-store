package com.lcstore.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lcstore.app.domain.model.download.DownloadPhase
import com.lcstore.app.domain.model.download.DownloadState
import com.lcstore.app.domain.model.market.AppSource
import com.lcstore.app.domain.model.market.MarketAppInfo
import com.lcstore.app.domain.repository.FavoriteApp
import com.lcstore.app.ui.components.AppIconCard
import com.lcstore.app.ui.components.BentoCard
import com.lcstore.app.ui.components.EditorialSectionHeader
import com.lcstore.app.ui.components.FormatUtils
import com.lcstore.app.ui.components.SourcePill
import com.lcstore.app.ui.model.SourceCatalog
import com.lcstore.app.ui.theme.CobaltIndigo
import com.lcstore.app.ui.theme.EditorialCoral
import com.lcstore.app.ui.theme.EmeraldMint
import com.lcstore.app.ui.viewmodel.HubUiState

@Composable
fun HubScreen(
    state: HubUiState,
    downloads: Map<String, DownloadState>,
    favorites: List<FavoriteApp>,
    onCheckUpdates: () -> Unit,
    onUpdateAll: () -> Unit,
    onToggleUpdateSource: (AppSource) -> Unit,
    onDownloadUpdate: (MarketAppInfo) -> Unit,
    onInstallDownloaded: (String) -> Unit,
    onCancelDownload: (String) -> Unit,
    onClearDownload: (String) -> Unit,
    onOpenAppDetail: (MarketAppInfo) -> Unit,
    onOpenFavorite: (FavoriteApp) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val activeDownloads = downloads.values.toList()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Header: 「我的」 merging Management + Settings (00:07 style)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "LC STORE · PERSONAL",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "我的",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        onClick = onOpenAbout,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = "关于与免责声明",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(10.dp).size(20.dp),
                        )
                    }
                    Surface(
                        onClick = onOpenSettings,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "设置",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(10.dp).size(20.dp),
                        )
                    }
                }
            }
        }

        // Bento 3-Cell Status Summary
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MetricTile(
                    value = state.updates.size.toString(),
                    label = "可更新",
                    accent = EditorialCoral,
                    modifier = Modifier.weight(1f),
                    onClick = { selectedTab = 0 },
                )
                MetricTile(
                    value = activeDownloads.size.toString(),
                    label = "下载任务",
                    accent = CobaltIndigo,
                    modifier = Modifier.weight(1f),
                    onClick = { selectedTab = 1 },
                )
                MetricTile(
                    value = favorites.size.toString(),
                    label = "收藏书签",
                    accent = EmeraldMint,
                    modifier = Modifier.weight(1f),
                    onClick = { selectedTab = 2 },
                )
            }
        }

        // Segmented Switcher
        item {
            val labels = listOf("聚合更新", "下载队列", "收藏与已装")
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                labels.forEachIndexed { index, label ->
                    SegmentedButton(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = labels.size),
                    ) {
                        Text(label, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        when (selectedTab) {
            0 -> {
                // Update Sources + Actions
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        val updateCandidates = listOf(
                            AppSource.XIAOMI,
                            AppSource.VIVO,
                            AppSource.OPPO,
                            AppSource.HUAWEI,
                            AppSource.HONOR,
                            AppSource.WANDOUJIA,
                            AppSource.COOLAPK,
                            AppSource.TENCENT,
                            AppSource.FDROID,
                            AppSource.GOOGLE,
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

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = onCheckUpdates,
                                enabled = !state.isCheckingUpdates,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                if (state.isCheckingUpdates) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                    )
                                } else {
                                    Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp))
                                }
                                Spacer(Modifier.size(6.dp))
                                Text(if (state.isCheckingUpdates) "检查中…" else "检查聚合更新")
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
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                if (state.updates.isEmpty() && !state.isCheckingUpdates) {
                    item {
                        BentoCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.SystemUpdateAlt,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(32.dp),
                                )
                                Text("暂无待更新应用", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = state.updateError ?: "点击上方按钮扫描多源最新版本",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                } else {
                    items(state.updates, key = { "${it.packageName}:${it.source.token}" }) { app ->
                        BentoCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 22.dp,
                            onClick = { onOpenAppDetail(app) },
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                AppIconCard(
                                    iconUrl = app.icon,
                                    appName = app.displayName,
                                    size = 50.dp,
                                    cornerRadius = 14.dp,
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Text(
                                        text = app.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${app.installedVersionName.ifBlank { "旧版" }} → v${app.versionName}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        SourcePill(source = app.source)
                                        if (app.apkSize > 0) {
                                            Text(
                                                text = FormatUtils.formatSize(app.apkSize),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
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
                                    )
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                // Download Queue
                if (activeDownloads.isEmpty()) {
                    item {
                        BentoCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.Download,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(32.dp),
                                )
                                Text("下载队列为空", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "支持多线程分片下载、增量合成与静默安装",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                } else {
                    items(activeDownloads, key = { "${it.packageName}:${it.versionCode}" }) { task ->
                        BentoCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    AppIconCard(
                                        iconUrl = task.icon,
                                        appName = task.displayName,
                                        size = 46.dp,
                                        cornerRadius = 13.dp,
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = task.displayName,
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        val statusText = when (task.phase) {
                                            DownloadPhase.QUEUED -> "排队等待中…"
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
                                                task.errorMessage.contains("install unknown apps", ignoreCase = true) ->
                                                    "未开启「安装未知应用」权限，请先前往系统设置授权"
                                                task.errorMessage.isNotBlank() -> task.errorMessage
                                                else -> "下载或安装失败"
                                            }
                                        }
                                        Text(
                                            text = statusText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (task.phase == DownloadPhase.FAILED) {
                                                MaterialTheme.colorScheme.error
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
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
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Icon(Icons.Rounded.InstallMobile, null, tint = Color.White, modifier = Modifier.size(15.dp))
                                                Text("安装", style = MaterialTheme.typography.labelLarge, color = Color.White)
                                            }
                                        }
                                    } else {
                                        IconButton(
                                            onClick = {
                                                if (task.phase == DownloadPhase.FAILED) {
                                                    onClearDownload(task.packageName)
                                                } else {
                                                    onCancelDownload(task.packageName)
                                                }
                                            },
                                        ) {
                                            Icon(Icons.Rounded.Close, contentDescription = "取消")
                                        }
                                    }
                                }

                                if (task.phase == DownloadPhase.DOWNLOADING || task.phase == DownloadPhase.FINALIZING) {
                                    val p = task.progress
                                    if (p != null) {
                                        LinearProgressIndicator(
                                            progress = { (p / 100f).coerceIn(0f, 1f) },
                                            modifier = Modifier.fillMaxWidth().height(5.dp),
                                        )
                                    } else {
                                        LinearProgressIndicator(
                                            modifier = Modifier.fillMaxWidth().height(5.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                // Favorites & Installed Apps
                if (favorites.isNotEmpty()) {
                    item {
                        Text("我的收藏 (${favorites.size})", style = MaterialTheme.typography.titleMedium)
                    }
                    items(favorites, key = { "${it.source.token}:${it.appId}:${it.packageName}" }) { fav ->
                        BentoCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 20.dp,
                            onClick = { onOpenFavorite(fav) },
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                AppIconCard(
                                    iconUrl = fav.icon,
                                    appName = fav.displayName,
                                    size = 44.dp,
                                    cornerRadius = 12.dp,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(fav.displayName, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                                    SourcePill(source = fav.source)
                                }
                                Icon(Icons.Rounded.Bookmark, null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "本机已安装第三方应用 (${state.installedApps.size})",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                items(state.installedApps.take(40), key = { it.packageName }) { pkg ->
                    BentoCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = pkg.packageName,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "v${pkg.versionName} (${pkg.versionCode})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    BentoCard(
        modifier = modifier,
        cornerRadius = 20.dp,
        onClick = onClick,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = accent,
                fontWeight = FontWeight.ExtraBold,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
