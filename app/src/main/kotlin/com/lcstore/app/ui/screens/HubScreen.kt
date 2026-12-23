package com.lcstore.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import com.lcstore.app.domain.model.market.AppSource
import com.lcstore.app.domain.model.market.MarketAppInfo
import com.lcstore.app.domain.repository.FavoriteApp
import com.lcstore.app.ui.components.AppIconCard
import com.lcstore.app.ui.components.BentoCard
import com.lcstore.app.ui.components.FormatUtils
import com.lcstore.app.ui.components.SourcePill
import com.lcstore.app.ui.model.SourceCatalog
import com.lcstore.app.ui.theme.CobaltIndigo
import com.lcstore.app.ui.theme.EditorialCoral
import com.lcstore.app.ui.theme.EmeraldMint
import com.lcstore.app.ui.viewmodel.MineUiState

@Composable
fun HubScreen(
    state: MineUiState,
    favorites: List<FavoriteApp>,
    onCheckUpdates: () -> Unit,
    onUpdateAll: () -> Unit,
    onToggleUpdateSource: (AppSource) -> Unit,
    onDownloadUpdate: (MarketAppInfo) -> Unit,
    onOpenAppDetail: (MarketAppInfo) -> Unit,
    onOpenFavorite: (FavoriteApp) -> Unit,
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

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
                Text("PERSONAL VAULT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Text("我的", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.ExtraBold)
            }
        }

        // Clean 3-Metric Summary
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile(state.updates.size.toString(), "可更新", EditorialCoral, Modifier.weight(1f)) { selectedTab = 0 }
                MetricTile(favorites.size.toString(), "我的收藏", CobaltIndigo, Modifier.weight(1f)) { selectedTab = 1 }
                MetricTile(state.installedApps.size.toString(), "本机应用", EmeraldMint, Modifier.weight(1f)) { selectedTab = 2 }
            }
        }

        // Segmented Switcher
        item {
            val labels = listOf("聚合更新", "我的收藏", "已安装应用")
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                labels.forEachIndexed { index, label ->
                    SegmentedButton(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        shape = SegmentedButtonDefaults.itemShape(index, labels.size),
                    ) {
                        Text(label, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        when (selectedTab) {
            0 -> {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        val updateCandidates = listOf(
                            AppSource.XIAOMI, AppSource.VIVO, AppSource.OPPO, AppSource.HUAWEI,
                            AppSource.HONOR, AppSource.WANDOUJIA, AppSource.COOLAPK,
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
                                Icon(Icons.Rounded.SystemUpdateAlt, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
                                Text("暂无待更新应用", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = state.updateError ?: "点击上方按钮扫描多源与 LSPosed 模块最新版本",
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
                                    )
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                if (favorites.isEmpty()) {
                    item {
                        BentoCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Rounded.Bookmark, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
                                Text("暂无收藏应用", style = MaterialTheme.typography.titleMedium)
                                Text("在应用详情页点击右上角书签即可收藏", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                } else {
                    items(favorites, key = { "${it.source.token}:${it.appId}:${it.packageName}" }) { fav ->
                        BentoCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp, onClick = { onOpenFavorite(fav) }) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                AppIconCard(fav.icon, fav.displayName, size = 44.dp, cornerRadius = 12.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(fav.displayName, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                                    SourcePill(source = fav.source)
                                }
                                Icon(Icons.Rounded.Bookmark, null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }

            2 -> {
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
                            Text("查历史版 →", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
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
    BentoCard(modifier = modifier, cornerRadius = 20.dp, onClick = onClick) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(value, style = MaterialTheme.typography.headlineMedium, color = accent, fontWeight = FontWeight.ExtraBold)
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
