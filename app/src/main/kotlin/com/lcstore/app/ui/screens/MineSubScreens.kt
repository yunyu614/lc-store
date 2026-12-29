package com.lcstore.app.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lcstore.app.domain.model.download.DownloadPhase
import com.lcstore.app.domain.model.download.DownloadState
import com.lcstore.app.domain.model.installer.SavedPackage
import com.lcstore.app.domain.model.market.AppSource
import com.lcstore.app.domain.model.market.MarketAppInfo
import com.lcstore.app.domain.model.update.IgnoredUpdate
import com.lcstore.app.domain.model.update.UpdateHistoryEntry
import com.lcstore.app.domain.repository.FavoriteApp
import com.lcstore.app.ui.components.AppIconCard
import com.lcstore.app.ui.components.BentoCard
import com.lcstore.app.ui.components.FormatUtils
import com.lcstore.app.ui.components.SourcePill
import com.lcstore.app.ui.model.SourceCatalog
import com.lcstore.app.ui.viewmodel.ExportedAppEntry
import com.lcstore.app.ui.viewmodel.InstalledAppUiItem
import com.lcstore.app.ui.viewmodel.MineUiState

@Composable
private fun SubPageHeader(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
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
        trailing?.invoke()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdatesSubScreen(
    state: MineUiState,
    downloads: Map<String, DownloadState>,
    onceIgnores: List<IgnoredUpdate>,
    permanentIgnores: List<IgnoredUpdate>,
    onBack: () -> Unit,
    onCheckUpdates: () -> Unit,
    onUpdateAll: () -> Unit,
    onToggleUpdateSource: (AppSource) -> Unit,
    onDownloadUpdate: (MarketAppInfo) -> Unit,
    onInstallDownloaded: (String) -> Unit,
    onIgnoreOnce: (MarketAppInfo) -> Unit,
    onIgnorePermanently: (MarketAppInfo) -> Unit,
    onRestoreOnce: (String) -> Unit,
    onRestorePermanent: (String) -> Unit,
    onOpenAppDetail: (MarketAppInfo) -> Unit,
) {
    val context = LocalContext.current
    var showIgnoredSheet by remember { mutableStateOf(false) }
    val totalIgnored = onceIgnores.size + permanentIgnores.size

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            SubPageHeader(
                title = "聚合应用更新",
                subtitle = "UPDATES",
                onBack = onBack,
                trailing = {
                    Surface(
                        onClick = { showIgnoredSheet = true },
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(Icons.Rounded.VisibilityOff, null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = if (totalIgnored > 0) "已忽略 ($totalIgnored)" else "忽略管理",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                            )
                        }
                    }
                },
            )
        }

        if (state.installedApps.isEmpty() && !state.isLoadingInstalled) {
            item {
                BentoCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("未获取到本机已安装应用列表", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "澎湃 OS / MIUI 等系统默认限制读取应用列表，请先在应用权限中允许「读取应用列表」，返回后即可正常扫描更新。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Surface(
                            onClick = {
                                val intent = Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.parse("package:${context.packageName}"),
                                ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                                runCatching { context.startActivity(intent) }
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primary,
                        ) {
                            Text(
                                text = "前往应用权限开启",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
            }
        }

        item {
            val updateCandidates = listOf(
                AppSource.XIAOMI, AppSource.WANDOUJIA, AppSource.VIVO, AppSource.OPPO,
                AppSource.COOLAPK, AppSource.TENCENT, AppSource.FDROID, AppSource.LSPOSED, AppSource.GOOGLE,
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
                        modifier = Modifier.fillMaxWidth().padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.SystemUpdateAlt, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                        Text("暂无待更新应用", style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                        Text(
                            text = state.updateError ?: "已支持多源并行比对，点击上方按钮即可扫描",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        } else {
            items(state.updates, key = { "${it.packageName}:${it.source.token}" }) { app ->
                var menuExpanded by remember { mutableStateOf(false) }
                val dl = downloads[app.packageName]
                val actionLabel = when (dl?.phase) {
                    DownloadPhase.QUEUED -> "排队中"
                    DownloadPhase.DOWNLOADING -> "${dl.progress ?: 0}%"
                    DownloadPhase.FINALIZING -> "校验中"
                    DownloadPhase.INSTALLING -> "安装中"
                    DownloadPhase.AWAITING_USER_ACTION -> "待确认"
                    DownloadPhase.DOWNLOADED -> "安装"
                    DownloadPhase.PAUSED -> "继续"
                    DownloadPhase.FAILED -> "重试"
                    null -> "更新"
                }
                val isBusy = dl?.phase in setOf(
                    DownloadPhase.QUEUED,
                    DownloadPhase.DOWNLOADING,
                    DownloadPhase.FINALIZING,
                    DownloadPhase.INSTALLING,
                    DownloadPhase.AWAITING_USER_ACTION,
                )
                BentoCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp, onClick = { onOpenAppDetail(app) }) {
                    Column {
                        Row(
                            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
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
                                onClick = {
                                    when {
                                        dl?.isComplete == true -> onInstallDownloaded(app.packageName)
                                        !isBusy -> onDownloadUpdate(app)
                                    }
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = if (dl?.phase == DownloadPhase.FAILED) {
                                    MaterialTheme.colorScheme.errorContainer
                                } else if (isBusy) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                            ) {
                                Text(
                                    text = actionLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (dl?.phase == DownloadPhase.FAILED) {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    } else if (isBusy) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onPrimary
                                    },
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                                    maxLines = 1,
                                )
                            }
                            Box {
                                IconButton(onClick = { menuExpanded = true }) {
                                    Icon(Icons.Rounded.MoreVert, contentDescription = "忽略选项", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                                    DropdownMenuItem(
                                        text = { Text("忽略本次更新 (v${app.versionName})") },
                                        onClick = {
                                            menuExpanded = false
                                            onIgnoreOnce(app)
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("永久忽略此应用更新", color = MaterialTheme.colorScheme.error) },
                                        onClick = {
                                            menuExpanded = false
                                            onIgnorePermanently(app)
                                        },
                                    )
                                }
                            }
                        }
                        if (dl?.phase == DownloadPhase.DOWNLOADING || dl?.phase == DownloadPhase.FINALIZING) {
                            val p = dl.progress
                            if (p != null) {
                                LinearProgressIndicator(
                                    progress = { (p / 100f).coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp).padding(bottom = 10.dp).height(4.dp).clip(RoundedCornerShape(999.dp)),
                                )
                            } else {
                                LinearProgressIndicator(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp).padding(bottom = 10.dp).height(4.dp).clip(RoundedCornerShape(999.dp)),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showIgnoredSheet) {
        ModalBottomSheet(
            onDismissRequest = { showIgnoredSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(start = 22.dp, end = 22.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item { Text("已忽略的更新 ($totalIgnored)", style = MaterialTheme.typography.titleLarge) }
                if (totalIgnored == 0) {
                    item {
                        Text(
                            text = "暂无已忽略的应用更新。在更新列表中点击右侧「⋮」可选择忽略本次更新或永久忽略。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (onceIgnores.isNotEmpty()) {
                    item { Text("忽略本次更新 (${onceIgnores.size})", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary) }
                    items(onceIgnores, key = { "once:${it.packageName}" }) { item ->
                        IgnoredRow(item, "忽略 v${item.versionName}") { onRestoreOnce(item.packageName) }
                    }
                }
                if (permanentIgnores.isNotEmpty()) {
                    item { Text("永久忽略 (${permanentIgnores.size})", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error) }
                    items(permanentIgnores, key = { "perm:${it.packageName}" }) { item ->
                        IgnoredRow(item, "已永久忽略") { onRestorePermanent(item.packageName) }
                    }
                }
            }
        }
    }
}

@Composable
private fun IgnoredRow(item: IgnoredUpdate, subtitle: String, onRestore: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AppIconCard(item.icon, item.displayName, size = 40.dp, cornerRadius = 11.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(item.displayName.ifBlank { item.packageName }, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Surface(
            onClick = onRestore,
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
        ) {
            Text("恢复", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
        }
    }
}

@Composable
fun DownloadsSubScreen(
    downloads: Map<String, DownloadState>,
    savedPackages: List<SavedPackage>,
    downloadHistory: List<UpdateHistoryEntry>,
    deleteAfterInstall: Boolean = true,
    onSetDeleteAfterInstall: (Boolean) -> Unit = {},
    onBack: () -> Unit,
    onRefreshSaved: () -> Unit,
    onInstallDownloaded: (String) -> Unit,
    onRetryDownload: (DownloadState) -> Unit,
    onCancelDownload: (String) -> Unit,
    onClearDownload: (String) -> Unit,
    onInstallSaved: (String) -> Unit,
    onDeleteSaved: (String) -> Unit,
    onDeleteAllSaved: () -> Unit = {},
    onOpenHistoryEntry: (UpdateHistoryEntry) -> Unit,
    onClearHistory: () -> Unit,
) {
    LaunchedEffect(Unit) { onRefreshSaved() }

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

        // Auto-delete APK after installation toggle card
        item {
            BentoCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("安装完自动删除安装包", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "新装与更新成功后自动清理本地 APK，释放存储空间",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    androidx.compose.material3.Switch(
                        checked = deleteAfterInstall,
                        onCheckedChange = onSetDeleteAfterInstall,
                    )
                }
            }
        }

        if (tasks.isEmpty() && savedPackages.isEmpty() && downloadHistory.isEmpty()) {
            item {
                BentoCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.Download, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                        Text("下载队列为空", style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                        Text(
                            text = "正在下载、已保存的安装包及历史记录将显示在此处",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }

        if (tasks.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("进行中 (${tasks.size})", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    Surface(
                        onClick = { tasks.forEach { onClearDownload(it.packageName) } },
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        Text("全部删除", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                    }
                }
            }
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
                                IconButton(onClick = { onClearDownload(task.packageName) }) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "删除任务与安装包",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            } else {
                                if (task.phase == DownloadPhase.FAILED || task.phase == DownloadPhase.PAUSED) {
                                    Surface(
                                        onClick = { onRetryDownload(task) },
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                    ) {
                                        Text(
                                            text = if (task.phase == DownloadPhase.PAUSED) "继续" else "重试",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                            maxLines = 1,
                                        )
                                    }
                                }
                                if (task.phase == DownloadPhase.DOWNLOADING) {
                                    Surface(
                                        onClick = { onCancelDownload(task.packageName) },
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                    ) {
                                        Text(
                                            text = "暂停",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            maxLines = 1,
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onClearDownload(task.packageName) },
                                ) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "删除下载任务",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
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

        if (savedPackages.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("已保存的安装包 (${savedPackages.size})", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    Surface(
                        onClick = onDeleteAllSaved,
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        Text("全部删除", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                    }
                }
            }
            items(savedPackages, key = { it.id }) { pkg ->
                BentoCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        AppIconCard(pkg.icon, pkg.displayName, size = 44.dp, cornerRadius = 12.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(pkg.displayName.ifBlank { pkg.fileName }, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("v${pkg.versionName} · ${FormatUtils.formatSize(pkg.size)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Surface(
                            onClick = { onInstallSaved(pkg.id) },
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Text("安装", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                        }
                        IconButton(onClick = { onDeleteSaved(pkg.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "删除", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        if (downloadHistory.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("下载与安装记录 (${downloadHistory.size})", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    Surface(
                        onClick = onClearHistory,
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        Text("清空", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                    }
                }
            }
            items(downloadHistory.take(30), key = { "${it.packageName}:${it.versionCode}:${it.installedAt}" }) { entry ->
                BentoCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 18.dp,
                    onClick = { onOpenHistoryEntry(entry) },
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        AppIconCard(entry.icon, entry.displayName, size = 40.dp, cornerRadius = 11.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.displayName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = if (entry.previousVersionName.isNotBlank()) "${entry.previousVersionName} → v${entry.versionName}" else "v${entry.versionName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        entry.source?.let { SourcePill(source = it) }
                    }
                }
            }
        }
    }
}

@Composable
fun FavoritesSubScreen(
    favorites: List<FavoriteApp>,
    onBack: () -> Unit,
    onOpenFavorite: (FavoriteApp) -> Unit,
    onRemoveFavorite: (FavoriteApp) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(favorites, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) favorites else favorites.filter {
            it.displayName.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { SubPageHeader("我的收藏", "FAVORITES · ${favorites.size}", onBack) }

        if (favorites.size > 3) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("筛选已收藏应用…") },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        if (filtered.isEmpty()) {
            item {
                BentoCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.Bookmark, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                        Text(if (favorites.isEmpty()) "暂无收藏应用" else "未找到匹配收藏", style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                        Text(
                            text = "在任意应用详情页点击右上角书签即可加入收藏",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { "${it.source.token}:${it.appId}:${it.packageName}" }) { fav ->
                BentoCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp, onClick = { onOpenFavorite(fav) }) {
                    Row(
                        modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        AppIconCard(fav.icon, fav.displayName, size = 46.dp, cornerRadius = 13.dp)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(fav.displayName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            SourcePill(source = fav.source)
                        }
                        IconButton(onClick = { onRemoveFavorite(fav) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "移出收藏", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InstalledAppsSubScreen(
    state: MineUiState,
    onBack: () -> Unit,
    onOpenAppDetail: (MarketAppInfo) -> Unit,
    onExportJson: (List<InstalledAppUiItem>) -> String,
    onParseImportJson: (String) -> List<ExportedAppEntry>,
    onBatchDownloadImported: (List<ExportedAppEntry>) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedPackages by remember { mutableStateOf(setOf<String>()) }
    var importedList by remember { mutableStateOf<List<ExportedAppEntry>?>(null) }
    var importSelectedPackages by remember { mutableStateOf(setOf<String>()) }

    val installedPkgSet = remember(state.installedApps) { state.installedApps.mapTo(hashSetOf()) { it.packageName } }

    val filtered = remember(state.installedApps, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) state.installedApps else state.installedApps.filter {
            it.appName.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val chosen = state.installedApps.filter { it.packageName in selectedPackages }
        val jsonText = onExportJson(chosen)
        runCatching {
            context.contentResolver.openOutputStream(uri)?.use { it.write(jsonText.toByteArray(Charsets.UTF_8)) }
            onShowMessage("已导出 ${chosen.size} 款应用清单")
            selectionMode = false
            selectedPackages = emptySet()
        }.onFailure {
            onShowMessage("导出失败：${it.message ?: "无法写入文件"}")
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
            val parsed = onParseImportJson(raw)
            if (parsed.isEmpty()) {
                onShowMessage("导入文件中未解析到有效应用名单")
            } else {
                importedList = parsed
                // Pre-check apps not yet installed on this phone
                importSelectedPackages = parsed.filterNot { it.packageName in installedPkgSet }
                    .mapTo(linkedSetOf()) { it.packageName }
            }
        }.onFailure {
            onShowMessage("读取文件失败：${it.message ?: "格式不支持"}")
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SubPageHeader(
                title = "已安装应用",
                subtitle = "INSTALLED · ${state.installedApps.size}",
                onBack = {
                    if (selectionMode) {
                        selectionMode = false
                        selectedPackages = emptySet()
                    } else {
                        onBack()
                    }
                },
                trailing = {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Rounded.FileDownload, null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.primary)
                                Text("导入", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            }
                        }
                        Surface(
                            onClick = {
                                if (!selectionMode) {
                                    selectionMode = true
                                    selectedPackages = state.installedApps.mapTo(linkedSetOf()) { it.packageName }
                                } else {
                                    selectionMode = false
                                    selectedPackages = emptySet()
                                }
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = if (selectionMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.FileUpload,
                                    null,
                                    modifier = Modifier.size(15.dp),
                                    tint = if (selectionMode) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = if (selectionMode) "取消选择" else "导出",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selectionMode) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                },
            )
        }

        if (selectionMode) {
            item {
                BentoCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 18.dp,
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "已勾选 ${selectedPackages.size} / ${state.installedApps.size} 款",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                onClick = {
                                    selectedPackages = if (selectedPackages.size == state.installedApps.size) {
                                        emptySet()
                                    } else {
                                        state.installedApps.mapTo(linkedSetOf()) { it.packageName }
                                    }
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.surface,
                            ) {
                                Text(
                                    text = if (selectedPackages.size == state.installedApps.size) "全不选" else "全选",
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                            Surface(
                                onClick = {
                                    if (selectedPackages.isEmpty()) {
                                        onShowMessage("请先勾选至少一款应用")
                                    } else {
                                        exportLauncher.launch("lcstore-app-list.json")
                                    }
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.primary,
                            ) {
                                Text(
                                    text = "导出清单",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("搜索本机应用名或包名…") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "清除")
                        }
                    }
                },
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (filtered.isEmpty()) {
            item {
                BentoCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.Apps, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                        Text(
                            text = if (state.installedApps.isEmpty()) "未读取到已安装应用" else "未找到匹配的应用",
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center,
                        )
                        if (state.installedApps.isEmpty()) {
                            Text(
                                text = "请在系统应用权限中开启「读取应用列表」权限",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        } else {
            items(filtered, key = { it.packageName }) { item ->
                val isSelected = item.packageName in selectedPackages
                BentoCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 20.dp,
                    onClick = {
                        if (selectionMode) {
                            selectedPackages = if (isSelected) selectedPackages - item.packageName else selectedPackages + item.packageName
                        } else {
                            onOpenAppDetail(
                                MarketAppInfo(
                                    appId = 0L,
                                    packageName = item.packageName,
                                    displayName = item.appName,
                                    publisherName = "",
                                    versionName = item.versionName,
                                    versionCode = item.versionCode,
                                    icon = "",
                                    apkSize = 0L,
                                    ratingScore = 0.0,
                                    source = AppSource.WANDOUJIA,
                                ),
                            )
                        }
                    },
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (selectionMode) {
                            Checkbox(
                                checked = isSelected,
                                onCheckedChange = { checked ->
                                    selectedPackages = if (checked) selectedPackages + item.packageName else selectedPackages - item.packageName
                                },
                            )
                        }
                        LocalInstalledAppIcon(packageName = item.packageName, appName = item.appName)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(item.appName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = "v${item.versionName} · ${item.packageName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (!selectionMode) {
                            Text("详情 →", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }

    // Imported App List Selection BottomSheet (choose which apps to download!)
    importedList?.let { entries ->
        ModalBottomSheet(
            onDismissRequest = { importedList = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("导入应用清单 (${entries.size})", style = MaterialTheme.typography.titleLarge)
                        Text("勾选需要下载的应用，已安装项默认不勾选", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Surface(
                        onClick = {
                            importSelectedPackages = if (importSelectedPackages.size == entries.size) {
                                emptySet()
                            } else {
                                entries.mapTo(linkedSetOf()) { it.packageName }
                            }
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        Text(
                            text = if (importSelectedPackages.size == entries.size) "全不选" else "全选",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(320.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(entries, key = { it.packageName }) { entry ->
                        val checked = entry.packageName in importSelectedPackages
                        val alreadyInstalled = entry.packageName in installedPkgSet
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    importSelectedPackages = if (checked) importSelectedPackages - entry.packageName else importSelectedPackages + entry.packageName
                                }
                                .padding(vertical = 6.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { c ->
                                    importSelectedPackages = if (c) importSelectedPackages + entry.packageName else importSelectedPackages - entry.packageName
                                },
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.appName.ifBlank { entry.packageName }, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(entry.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            if (alreadyInstalled) {
                                Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                                    Text("已安装", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        val toDownload = entries.filter { it.packageName in importSelectedPackages }
                        importedList = null
                        if (toDownload.isNotEmpty()) {
                            onBatchDownloadImported(toDownload)
                        }
                    },
                    enabled = importSelectedPackages.isNotEmpty(),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("批量下载所选 (${importSelectedPackages.size} 款)")
                }
            }
        }
    }
}

@Composable
private fun LocalInstalledAppIcon(packageName: String, appName: String) {
    val context = LocalContext.current
    val bitmap = remember(packageName) {
        runCatching {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            drawableToBitmap(drawable, 112)
        }.getOrNull()
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = appName,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(46.dp).clip(RoundedCornerShape(13.dp)),
        )
    } else {
        AppIconCard(iconUrl = "", appName = appName, size = 46.dp, cornerRadius = 13.dp)
    }
}

private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
    if (drawable is BitmapDrawable && drawable.bitmap != null) return drawable.bitmap
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return bmp
}
