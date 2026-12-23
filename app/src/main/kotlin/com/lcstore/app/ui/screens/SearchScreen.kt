package com.lcstore.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lcstore.app.domain.model.market.AppSource
import com.lcstore.app.domain.model.market.MarketAppInfo
import com.lcstore.app.ui.components.AppIconCard
import com.lcstore.app.ui.components.BentoCard
import com.lcstore.app.ui.components.EditorialSectionHeader
import com.lcstore.app.ui.components.FormatUtils
import com.lcstore.app.ui.components.SourcePill
import com.lcstore.app.ui.model.SourceCatalog
import com.lcstore.app.ui.model.SourceGroup
import com.lcstore.app.ui.viewmodel.AggregatedSearchResult
import com.lcstore.app.ui.viewmodel.SearchUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    state: SearchUiState,
    onBack: (() -> Unit)? = null,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit,
    onToggleSource: (AppSource) -> Unit,
    onToggleFilterAds: () -> Unit,
    onClearHistory: () -> Unit,
    onOpenAppDetail: (MarketAppInfo) -> Unit,
    onDownloadApp: (MarketAppInfo) -> Unit,
) {
    val keyboard = LocalSoftwareKeyboardController.current
    var showAllSourcesSheet by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
    ) {
        // Editorial Search Header
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Column {
                    Text(
                        text = "OMNISEARCH · ${state.selectedSources.size} SOURCES ACTIVE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "多源聚合搜索",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
                Surface(
                    onClick = { showAllSourcesSheet = true },
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "选择全部应用源",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "全部 32 源",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            // Elevated Search Capsule + Cancel (iOS 26 style)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = state.query,
                    onValueChange = onQueryChange,
                    placeholder = { Text("搜索应用名、包名或开源项目…") },
                    singleLine = true,
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        if (state.query.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "清除")
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            keyboard?.hide()
                            onSearch(state.query)
                        },
                    ),
                    shape = RoundedCornerShape(22.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier.weight(1f),
                )
                if (onBack != null) {
                    Text(
                        text = "取消",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clickable {
                                keyboard?.hide()
                                onBack()
                            }
                            .padding(horizontal = 4.dp, vertical = 8.dp),
                    )
                }
            }

            // Quick Multi-Source Toggle Chips
            val quickSources = remember {
                listOf(
                    AppSource.XIAOMI,
                    AppSource.WANDOUJIA,
                    AppSource.COOLAPK,
                    AppSource.TENCENT,
                    AppSource.TAPTAP,
                    AppSource.FDROID,
                    AppSource.GITHUB,
                    AppSource.CODEBERG,
                    AppSource.GITEE,
                    AppSource.UPTODOWN,
                    AppSource.GOOGLE,
                )
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = state.filterAds,
                        onClick = onToggleFilterAds,
                        label = { Text("净化广告", style = MaterialTheme.typography.labelMedium) },
                        leadingIcon = {
                            Icon(Icons.Rounded.FilterAlt, null, modifier = Modifier.size(15.dp))
                        },
                        shape = RoundedCornerShape(999.dp),
                    )
                }
                items(quickSources) { source ->
                    val meta = SourceCatalog.metaOf(source)
                    val selected = source in state.selectedSources
                    FilterChip(
                        selected = selected,
                        onClick = { onToggleSource(source) },
                        label = {
                            Text(
                                text = if (meta.isNewInLCStore) "${meta.shortTitle} ✦" else meta.shortTitle,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        },
                        shape = RoundedCornerShape(999.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = meta.accent.copy(alpha = 0.16f),
                            selectedLabelColor = meta.accent,
                        ),
                    )
                }
            }
        }

        // Results / History / Loading
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.isSearching) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularProgressIndicator(strokeWidth = 3.dp)
                            Text(
                                text = "正在并行检索 ${state.selectedSources.size} 个应用源…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else if (state.results.isNotEmpty()) {
                item {
                    Text(
                        text = "聚合去重共 ${state.results.size} 个应用",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                items(state.results, key = { "${it.primary.packageName}:${it.primary.appId}:${it.primary.source.token}" }) { item ->
                    AggregatedAppResultCard(
                        result = item,
                        onOpenAppDetail = onOpenAppDetail,
                        onDownloadApp = onDownloadApp,
                    )
                }
            } else {
                // Idle State: Search History + Trending Tags
                if (state.history.isNotEmpty()) {
                    item {
                        EditorialSectionHeader(
                            kicker = "RECENT",
                            title = "最近搜索",
                            actionLabel = "清空",
                            onActionClick = onClearHistory,
                        )
                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            state.history.take(12).forEach { kw ->
                                Surface(
                                    onClick = {
                                        onQueryChange(kw)
                                        onSearch(kw)
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                ) {
                                    Text(
                                        text = kw,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                item {
                    Spacer(Modifier.height(8.dp))
                    EditorialSectionHeader(
                        kicker = "SUGGESTED",
                        title = "热门探索词",
                    )
                    Spacer(Modifier.height(10.dp))
                    val suggestions = listOf("Telegram", "Bilibili", "微信", "Mihon", "Termux", "Clash", "LocalSend", "F-Droid")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        suggestions.forEach { kw ->
                            Surface(
                                onClick = {
                                    onQueryChange(kw)
                                    onSearch(kw)
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            ) {
                                Text(
                                    text = kw,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAllSourcesSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAllSourcesSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item {
                    Text(
                        text = "选择参与聚合搜索的应用源 (${state.selectedSources.size}/${SourceCatalog.all.size})",
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
                SourceGroup.entries.forEach { group ->
                    val groupItems = SourceCatalog.all.filter { it.group == group }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = group.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                groupItems.forEach { meta ->
                                    val selected = meta.source in state.selectedSources
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onToggleSource(meta.source) },
                                        label = {
                                            Text(
                                                text = if (meta.isNewInLCStore) "${meta.title} · NEW" else meta.title,
                                                style = MaterialTheme.typography.labelMedium,
                                            )
                                        },
                                        shape = RoundedCornerShape(999.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AggregatedAppResultCard(
    result: AggregatedSearchResult,
    onOpenAppDetail: (MarketAppInfo) -> Unit,
    onDownloadApp: (MarketAppInfo) -> Unit,
) {
    val app = result.primary
    var expanded by remember { mutableStateOf(false) }

    BentoCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 22.dp,
        onClick = { onOpenAppDetail(app) },
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AppIconCard(
                    iconUrl = app.icon,
                    appName = app.displayName,
                    size = 54.dp,
                    cornerRadius = 15.dp,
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
                        text = listOfNotNull(
                            app.versionName.takeIf { it.isNotBlank() }?.let { "v$it" },
                            app.apkSize.takeIf { it > 0 }?.let { FormatUtils.formatSize(it) },
                            app.publisherName.takeIf { it.isNotBlank() },
                        ).joinToString(" · ").ifBlank { app.packageName },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        result.variants.take(3).forEach { v ->
                            SourcePill(source = v.source)
                        }
                        if (result.variants.any { it.source.capabilities.supportsHistoricalVersions }) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f),
                            ) {
                                Text(
                                    text = "支持历史版本",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                )
                            }
                        }
                        if (result.variants.size > 3) {
                            Text(
                                text = "+${result.variants.size - 3} 源",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                Surface(
                    onClick = { onDownloadApp(app) },
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        text = "获取",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    )
                }
            }

            // Multi-source version comparison toggle
            if (result.variants.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { expanded = !expanded }
                        .padding(top = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "对比 ${result.variants.size} 个来源的版本与体积",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                AnimatedVisibility(visible = expanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        result.variants.forEach { variant ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenAppDetail(variant) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    SourcePill(source = variant.source)
                                    Text(
                                        text = "v${variant.versionName.ifBlank { "?" }}",
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                    if (variant.apkSize > 0) {
                                        Text(
                                            text = FormatUtils.formatSize(variant.apkSize),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Text(
                                    text = "进入详情 →",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
