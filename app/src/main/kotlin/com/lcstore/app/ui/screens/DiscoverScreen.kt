package com.lcstore.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.lcstore.app.domain.model.market.AppSource
import com.lcstore.app.domain.model.market.MarketAppInfo
import com.lcstore.app.domain.model.today.TodayFeaturedItem
import com.lcstore.app.ui.components.AppIconCard
import com.lcstore.app.ui.components.BentoCard
import com.lcstore.app.ui.components.FormatUtils
import com.lcstore.app.ui.components.ShimmerAppListSkeleton
import com.lcstore.app.ui.components.SourcePill
import com.lcstore.app.ui.model.SourceCatalog
import com.lcstore.app.ui.viewmodel.DiscoverUiState
import com.lcstore.app.ui.viewmodel.SearchUiState

@Composable
fun DiscoverScreen(
    state: DiscoverUiState,
    searchState: SearchUiState,
    onSelectSource: (AppSource) -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onSearchActiveChange: (Boolean) -> Unit,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit,
    onToggleSearchSource: (AppSource) -> Unit,
    onToggleFilterAds: () -> Unit,
    onClearHistory: () -> Unit,
    onOpenAppDetail: (MarketAppInfo) -> Unit,
    onDownloadApp: (MarketAppInfo) -> Unit,
) {
    // Seamless in-place transition into Multi-Source Search when the top search bar is activated
    if (searchState.isSearchActive) {
        SearchScreen(
            state = searchState,
            onBack = { onSearchActiveChange(false) },
            onQueryChange = onQueryChange,
            onSearch = onSearch,
            onToggleSource = onToggleSearchSource,
            onToggleFilterAds = onToggleFilterAds,
            onClearHistory = onClearHistory,
            onOpenAppDetail = onOpenAppDetail,
            onDownloadApp = onDownloadApp,
        )
        return
    }

    val listState = rememberLazyListState()
    LaunchedEffect(listState, state.activeFeedSource, state.hasMore, state.isLoadingMore) {
        snapshotFlow {
            val total = listState.layoutInfo.totalItemsCount
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 4 && lastVisible >= total - 3
        }
            .distinctUntilChanged()
            .filter { it }
            .collect {
                if (state.hasMore && !state.isLoading && !state.isLoadingMore) onLoadMore()
            }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // 1. Clean Editorial Masthead + Inline Search Bar (native App Store feel!)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "LC STORE",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "推荐",
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                    Surface(
                        onClick = onRefresh,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "刷新",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(10.dp).size(20.dp),
                        )
                    }
                }

                // Inline Pill Search Bar — taps straight into in-place multi-source search
                Surface(
                    onClick = { onSearchActiveChange(true) },
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "多源聚合搜索（已启 ${searchState.selectedSources.size} 个应用源）…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // Source Switcher Pills
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(SourceCatalog.todayFeedSources) { source ->
                        val meta = SourceCatalog.metaOf(source)
                        val selected = state.activeFeedSource == source
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectSource(source) },
                            label = { Text(meta.shortTitle, style = MaterialTheme.typography.labelLarge) },
                            shape = RoundedCornerShape(999.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                containerColor = MaterialTheme.colorScheme.surface,
                            ),
                            border = null,
                        )
                    }
                }
            }
        }

        // 2. Loading / Error / Hero + Magazine Feed
        if (state.isLoading && state.items.isEmpty()) {
            item { ShimmerAppListSkeleton(count = 5) }
        } else if (state.error != null && state.items.isEmpty()) {
            item {
                BentoCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(state.error, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Surface(
                            onClick = onRefresh,
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primary,
                        ) {
                            Text(
                                text = "重新加载",
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }
        } else {
            val hero = state.items.firstOrNull()
            if (hero != null) {
                item {
                    HeroEditorialSpotlight(
                        item = hero,
                        source = state.activeFeedSource,
                        onOpenAppDetail = onOpenAppDetail,
                        onDownloadApp = onDownloadApp,
                    )
                }
            }

            items(state.items.drop(1)) { item ->
                EditorialFeedCard(
                    item = item,
                    source = state.activeFeedSource,
                    onOpenAppDetail = onOpenAppDetail,
                    onDownloadApp = onDownloadApp,
                )
            }

            if (state.items.isNotEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                        if (state.isLoadingMore) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else if (state.hasMore) {
                            Surface(
                                onClick = onLoadMore,
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.surface,
                            ) {
                                Text(
                                    text = "加载更多推荐",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                                )
                            }
                        } else {
                            Text("已展示全部推荐", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroEditorialSpotlight(
    item: TodayFeaturedItem,
    source: AppSource,
    onOpenAppDetail: (MarketAppInfo) -> Unit,
    onDownloadApp: (MarketAppInfo) -> Unit,
) {
    val featuredApp = item.app ?: item.apps.firstOrNull()
    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(265.dp)
            .clip(shape)
            .background(Color(0xFF121826))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), shape)
            .clickable(enabled = featuredApp != null) { featuredApp?.let(onOpenAppDetail) },
    ) {
        if (item.coverImage.isNotBlank()) {
            AsyncImage(
                model = item.coverImage,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.10f), Color.Black.copy(alpha = 0.35f), Color.Black.copy(alpha = 0.85f)),
                    ),
                ),
        )
        Column(
            modifier = Modifier.fillMaxSize().padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = RoundedCornerShape(999.dp), color = Color.White.copy(alpha = 0.22f)) {
                    Text(
                        text = item.awardName.ifBlank { "今日焦点" },
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                SourcePill(source = source)
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = item.title.ifBlank { featuredApp?.displayName.orEmpty() },
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (featuredApp != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White.copy(alpha = 0.16f))
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        AppIconCard(featuredApp.icon, featuredApp.displayName, size = 42.dp, cornerRadius = 12.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(featuredApp.displayName, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = listOfNotNull(
                                    featuredApp.versionName.takeIf { it.isNotBlank() }?.let { "v$it" },
                                    featuredApp.apkSize.takeIf { it > 0 }?.let { FormatUtils.formatSize(it) },
                                ).joinToString(" · ").ifBlank { featuredApp.publisherName },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.78f),
                                maxLines = 1,
                            )
                        }
                        Surface(
                            onClick = { onDownloadApp(featuredApp) },
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White,
                        ) {
                            Text(
                                text = "获取",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFF111318),
                                modifier = Modifier.padding(horizontal = 15.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorialFeedCard(
    item: TodayFeaturedItem,
    source: AppSource,
    onOpenAppDetail: (MarketAppInfo) -> Unit,
    onDownloadApp: (MarketAppInfo) -> Unit,
) {
    val app = item.app ?: item.apps.firstOrNull()
    BentoCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp, onClick = { app?.let(onOpenAppDetail) }) {
        if (item.coverImage.isNotBlank()) {
            AsyncImage(
                model = item.coverImage,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(148.dp),
            )
        }
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SourcePill(source = source)
                if (item.awardName.isNotBlank()) {
                    Text(item.awardName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text(
                text = item.title.ifBlank { app?.displayName.orEmpty() },
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.summary.isNotBlank()) {
                Text(
                    text = item.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (app != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AppIconCard(app.icon, app.displayName, size = 44.dp, cornerRadius = 12.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(app.displayName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = listOfNotNull(
                                app.versionName.takeIf { it.isNotBlank() }?.let { "v$it" },
                                app.apkSize.takeIf { it > 0 }?.let { FormatUtils.formatSize(it) },
                            ).joinToString(" · ").ifBlank { app.packageName },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                    Surface(
                        onClick = { onDownloadApp(app) },
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = "下载",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        )
                    }
                }
            }
        }
    }
}
