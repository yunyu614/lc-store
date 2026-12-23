package com.lcstore.app.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import com.lcstore.app.domain.model.download.DownloadPhase
import com.lcstore.app.domain.model.download.DownloadState
import com.lcstore.app.domain.model.market.AppSource
import com.lcstore.app.domain.model.market.GithubRelease
import com.lcstore.app.domain.model.market.HistoricalVersion
import com.lcstore.app.domain.model.market.MarketAppInfo
import com.lcstore.app.ui.components.AppIconCard
import com.lcstore.app.ui.components.BentoCard
import com.lcstore.app.ui.components.FormatUtils
import com.lcstore.app.ui.components.SourcePill
import com.lcstore.app.ui.model.SourceCatalog
import com.lcstore.app.ui.theme.AmberGold
import com.lcstore.app.ui.viewmodel.DetailUiState

@Composable
fun AppDetailScreen(
    state: DetailUiState,
    downloadState: DownloadState?,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDownload: (MarketAppInfo) -> Unit,
    onInstallDownloaded: (String) -> Unit,
    onLaunchApp: (String) -> Unit,
    onLoadHistory: (AppSource?) -> Unit,
    onDownloadHistory: (AppSource, HistoricalVersion) -> Unit,
    onDownloadGithubRelease: (GithubRelease, String?) -> Unit,
    onLoadComments: (AppSource?) -> Unit,
    onTranslateIntro: () -> Unit,
    onToggleShowOriginal: () -> Unit,
) {
    val app = state.app
    val detail = state.detail
    var activeTab by remember { mutableIntStateOf(0) }
    var previewScreenshotUrl by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(activeTab, app?.packageName) {
        if (activeTab == 1 && state.historicalVersions.isEmpty() && !state.isLoadingHistory) {
            onLoadHistory(null)
        } else if (activeTab == 2 && state.comments.isEmpty() && !state.isLoadingComments) {
            onLoadComments(null)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Top Floating Action Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    onClick = onBack,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "返回",
                        modifier = Modifier.padding(10.dp).size(20.dp),
                    )
                }
                if (app != null) {
                    SourcePill(source = app.source, showNewTag = true)
                }
                Surface(
                    onClick = onToggleFavorite,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Icon(
                        imageVector = if (state.isFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = "收藏",
                        tint = if (state.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(10.dp).size(20.dp),
                    )
                }
            }
        }

        if (app == null) {
            item {
                Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                    Text("未选择应用")
                }
            }
            return@LazyColumn
        }

        // Editorial Identity Hero Card
        item {
            BentoCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 28.dp) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        AppIconCard(
                            iconUrl = app.icon,
                            appName = app.displayName,
                            size = 76.dp,
                            cornerRadius = 22.dp,
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = app.displayName,
                                style = MaterialTheme.typography.headlineSmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (app.publisherName.isNotBlank()) {
                                Text(
                                    text = app.publisherName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            if (app.packageName.isNotBlank()) {
                                Text(
                                    text = app.packageName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    // Primary Action Pill Button (Download / Progress / Install / Open)
                    val dl = downloadState
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = {
                                    when {
                                        dl?.isComplete == true -> onInstallDownloaded(app.packageName)
                                        else -> onDownload(app)
                                    }
                                },
                                shape = RoundedCornerShape(18.dp),
                                contentPadding = PaddingValues(vertical = 14.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.Download, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                val ctaLabel = when (dl?.phase) {
                                    DownloadPhase.QUEUED -> "排队中…"
                                    DownloadPhase.DOWNLOADING -> "下载中 ${dl.progress ?: 0}%"
                                    DownloadPhase.FINALIZING -> "准备安装…"
                                    DownloadPhase.INSTALLING -> "正在安装…"
                                    DownloadPhase.DOWNLOADED -> "立即安装"
                                    else -> "下载安装 (${FormatUtils.formatSize(app.apkSize)})"
                                }
                                Text(ctaLabel, style = MaterialTheme.typography.labelLarge)
                            }
                            if (app.packageName.isNotBlank()) {
                                Surface(
                                    onClick = { onLaunchApp(app.packageName) },
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.OpenInNew,
                                        contentDescription = "打开应用",
                                        modifier = Modifier.padding(14.dp).size(20.dp),
                                    )
                                }
                            }
                        }
                        val progress = dl?.progress
                        if (dl?.phase == DownloadPhase.DOWNLOADING && progress != null) {
                            LinearProgressIndicator(
                                progress = { (progress / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(999.dp)),
                            )
                        }
                    }
                }
            }
        }

        // Bento 3-Cell Metadata Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                DetailMetricCell(
                    label = "版本",
                    value = "v${app.versionName.ifBlank { "?" }}",
                    modifier = Modifier.weight(1f),
                )
                DetailMetricCell(
                    label = "体积",
                    value = FormatUtils.formatSize(app.apkSize),
                    modifier = Modifier.weight(1f),
                )
                DetailMetricCell(
                    label = "评分",
                    value = if (app.ratingScore > 0) String.format("%.1f ★", app.ratingScore) else "—",
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Screenshots Carousel (tap to open full-screen Lightbox)
        val screenshots = detail?.screenshots.orEmpty()
        if (screenshots.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(screenshots) { shot ->
                        AsyncImage(
                            model = shot.url,
                            contentDescription = "应用截图",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .height(240.dp)
                                .width(136.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainer)
                                .clickable { previewScreenshotUrl = shot.url },
                        )
                    }
                }
            }
        }

        // Segmented Detail Tabs
        item {
            val tabs = listOf("应用概览", "历史版本", "用户评价")
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                tabs.forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = activeTab == idx,
                        onClick = { activeTab = idx },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
                    ) {
                        Text(label, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Tab Body
        when (activeTab) {
            0 -> {
                if (state.isLoading && detail == null) {
                    item {
                        Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(strokeWidth = 3.dp)
                        }
                    }
                } else {
                    val rawChangelog = detail?.changeLog?.takeIf { it.isNotBlank() } ?: app.changeLog
                    val changelog = if (!state.showOriginalText && !state.translatedChangeLog.isNullOrBlank()) {
                        state.translatedChangeLog
                    } else {
                        rawChangelog
                    }
                    if (changelog.isNotBlank()) {
                        item {
                            BentoCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text("更新日志", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = changelog,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    val rawIntro = detail?.introduction?.ifBlank { detail.brief }.orEmpty()
                    val hasTranslation = !state.translatedIntro.isNullOrBlank()
                    val intro = if (!state.showOriginalText && hasTranslation) {
                        state.translatedIntro!!
                    } else {
                        rawIntro
                    }
                    if (intro.isNotBlank()) {
                        item {
                            BentoCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text("应用介绍", style = MaterialTheme.typography.titleMedium)
                                        Surface(
                                            onClick = {
                                                if (hasTranslation) onToggleShowOriginal() else onTranslateIntro()
                                            },
                                            shape = RoundedCornerShape(999.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Icon(Icons.Rounded.Translate, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                                                Text(
                                                    text = when {
                                                        state.isTranslating -> "自动翻译中…"
                                                        hasTranslation && !state.showOriginalText -> "已自动翻译 · 看原文"
                                                        hasTranslation && state.showOriginalText -> "查看译文"
                                                        else -> "翻译为中文"
                                                    },
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = intro,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                val historySources = buildList {
                    if (app.source == AppSource.GITHUB) add(AppSource.GITHUB)
                    if (app.source == AppSource.LSPOSED) add(AppSource.LSPOSED)
                    addAll(
                        listOf(
                            AppSource.WANDOUJIA,
                            AppSource.HAIS,
                            AppSource.APPCHINA,
                            AppSource.FDROID,
                            AppSource.IZZYONDROID,
                            AppSource.GOOGLE,
                        ),
                    )
                }.distinct()

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(historySources) { src ->
                            val meta = SourceCatalog.metaOf(src)
                            FilterChip(
                                selected = state.historySource == src,
                                onClick = { onLoadHistory(src) },
                                label = { Text(meta.shortTitle, style = MaterialTheme.typography.labelMedium) },
                                shape = RoundedCornerShape(999.dp),
                            )
                        }
                    }
                }
                if (state.isLoadingHistory) {
                    item {
                        Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(strokeWidth = 3.dp)
                        }
                    }
                } else if (state.historySource == AppSource.GITHUB && state.githubReleases.isNotEmpty()) {
                    items(state.githubReleases, key = { it.id }) { rel ->
                        BentoCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = rel.tagName.ifBlank { rel.name },
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val firstApk = rel.apkAssets.firstOrNull()
                                    Text(
                                        text = buildString {
                                            if (rel.prerelease) append("预发布 · ")
                                            if (firstApk != null) append("${firstApk.name} (${FormatUtils.formatSize(firstApk.size)})")
                                            else append("查看 Release 资产")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Surface(
                                    onClick = { onDownloadGithubRelease(rel, rel.apkAssets.firstOrNull()?.name) },
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                ) {
                                    Text(
                                        text = "下载",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    )
                                }
                            }
                        }
                    }
                } else if (state.historicalVersions.isEmpty()) {
                    item {
                        BentoCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Rounded.History, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                                Text("暂未找到历史版本", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = state.historyError ?: "可点击上方芯片切换 GitHub / LSPosed / 豌豆荚 / HAIS 等历史源",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                } else {
                    items(state.historicalVersions, key = { "${it.versionCode}:${it.versionId}" }) { ver ->
                        BentoCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("v${ver.versionName}", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "Code ${ver.versionCode} · ${FormatUtils.formatSize(ver.size)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Surface(
                                    onClick = { onDownloadHistory(state.historySource, ver) },
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                ) {
                                    Text(
                                        text = "下载旧版",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                if (state.isLoadingComments) {
                    item {
                        Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(strokeWidth = 3.dp)
                        }
                    }
                } else if (state.comments.isEmpty()) {
                    item {
                        BentoCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text("暂无用户评价", style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                } else {
                    items(state.comments) { comment ->
                        BentoCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = comment.userName.ifBlank { "匿名用户" },
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Star, null, tint = AmberGold, modifier = Modifier.size(14.dp))
                                        Text(
                                            text = String.format("%.1f", comment.score),
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                    }
                                }
                                Text(
                                    text = comment.content,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    previewScreenshotUrl?.let { url ->
        Dialog(
            onDismissRequest = { previewScreenshotUrl = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.92f))
                    .clickable { previewScreenshotUrl = null },
                contentAlignment = Alignment.Center,
            ) {
                AsyncImage(
                    model = url,
                    contentDescription = "截图预览",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                )
            }
        }
    }
}

@Composable
private fun DetailMetricCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    BentoCard(modifier = modifier, cornerRadius = 18.dp) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    previewScreenshotUrl?.let { url ->
        Dialog(
            onDismissRequest = { previewScreenshotUrl = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.92f))
                    .clickable { previewScreenshotUrl = null },
                contentAlignment = Alignment.Center,
            ) {
                AsyncImage(
                    model = url,
                    contentDescription = "截图预览",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                )
            }
        }
    }
}
