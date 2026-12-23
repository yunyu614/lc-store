package com.lcstore.app.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lcstore.app.domain.model.market.AppCategory
import com.lcstore.app.domain.model.market.AppSource
import com.lcstore.app.domain.model.market.AppSubCategory
import com.lcstore.app.domain.model.market.GameSubCategory
import com.lcstore.app.domain.model.market.MarketAppInfo
import com.lcstore.app.ui.components.AppIconCard
import com.lcstore.app.ui.components.BentoCard
import com.lcstore.app.ui.components.FormatUtils
import com.lcstore.app.ui.components.ShimmerAppListSkeleton
import com.lcstore.app.ui.components.SourcePill
import com.lcstore.app.ui.model.SourceCatalog
import com.lcstore.app.ui.viewmodel.CategoryUiState
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter

@Composable
fun CategoryScreen(
    state: CategoryUiState,
    onSelectSource: (AppSource) -> Unit,
    onSelectCategory: (AppCategory) -> Unit,
    onSelectAppSub: (AppSubCategory) -> Unit,
    onSelectGameSub: (GameSubCategory) -> Unit,
    onSelectOption: (String) -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenAppDetail: (MarketAppInfo) -> Unit,
    onDownloadApp: (MarketAppInfo) -> Unit,
) {
    val listState = rememberLazyListState()

    LaunchedEffect(listState, state.source, state.hasMore, state.isLoadingMore) {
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
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Header
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "分类与榜单",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )

                // Apps / Games Toggle
                val types = listOf(AppCategory.APPS to "应用", AppCategory.GAMES to "游戏")
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    types.forEachIndexed { idx, (cat, label) ->
                        SegmentedButton(
                            selected = state.category == cat,
                            onClick = { onSelectCategory(cat) },
                            shape = SegmentedButtonDefaults.itemShape(idx, types.size),
                        ) {
                            Text(label, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                // Store Source Row (Android-focused, expanded with +2 sources each!)
                val sources = if (state.category == AppCategory.GAMES) {
                    listOf(AppSource.TAPTAP, AppSource.XIAOMI, AppSource.OPPO, AppSource.KUAIBAO, AppSource.BOX7723)
                } else {
                    listOf(AppSource.XIAOMI, AppSource.OPPO, AppSource.GOOGLE, AppSource.COOLAPK, AppSource.FDROID)
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(sources) { src ->
                        val meta = SourceCatalog.metaOf(src)
                        FilterChip(
                            selected = state.source == src,
                            onClick = { onSelectSource(src) },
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

                // Sub-Category Chips
                when {
                    state.source == AppSource.XIAOMI && state.category == AppCategory.APPS -> {
                        val labels = mapOf(
                            AppSubCategory.TOOLS to "效率工具",
                            AppSubCategory.MEDIA to "影音视听",
                            AppSubCategory.SOCIAL to "社交通讯",
                            AppSubCategory.OFFICE to "商务办公",
                            AppSubCategory.EDUCATION to "学习教育",
                            AppSubCategory.SHOPPING to "购物生活",
                            AppSubCategory.SPORTS to "运动健康",
                            AppSubCategory.PHOTOGRAPHY to "摄影美化",
                            AppSubCategory.NEWS to "新闻阅读",
                            AppSubCategory.TRAVEL to "出行导航",
                            AppSubCategory.FINANCE to "金融理财",
                            AppSubCategory.LIFESTYLE to "居家生活",
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(AppSubCategory.entries) { sub ->
                                FilterChip(
                                    selected = state.appSubCategory == sub,
                                    onClick = { onSelectAppSub(sub) },
                                    label = { Text(labels[sub] ?: sub.name, style = MaterialTheme.typography.labelMedium) },
                                    shape = RoundedCornerShape(999.dp),
                                )
                            }
                        }
                    }
                    state.source == AppSource.XIAOMI && state.category == AppCategory.GAMES -> {
                        val labels = mapOf(
                            GameSubCategory.ALL to "全部游戏",
                            GameSubCategory.STRATEGY to "策略",
                            GameSubCategory.ACTION to "动作",
                            GameSubCategory.RACING to "竞速",
                            GameSubCategory.RPG to "角色扮演",
                            GameSubCategory.CARD to "卡牌",
                            GameSubCategory.FIGHTING to "格斗",
                            GameSubCategory.CASUAL to "休闲",
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(labels.keys.toList()) { sub ->
                                FilterChip(
                                    selected = state.gameSubCategory == sub,
                                    onClick = { onSelectGameSub(sub) },
                                    label = { Text(labels[sub] ?: sub.name, style = MaterialTheme.typography.labelMedium) },
                                    shape = RoundedCornerShape(999.dp),
                                )
                            }
                        }
                    }
                    state.dynamicOptions.isNotEmpty() -> {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(state.dynamicOptions) { opt ->
                                val title = when (opt.id) {
                                    "hot" -> "热门榜"
                                    "new" -> "新品榜"
                                    "sell" -> "热销榜"
                                    else -> opt.name
                                }
                                FilterChip(
                                    selected = state.selectedOptionId == opt.id,
                                    onClick = { onSelectOption(opt.id) },
                                    label = { Text(title, style = MaterialTheme.typography.labelMedium) },
                                    shape = RoundedCornerShape(999.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        if (state.isLoading) {
            item { ShimmerAppListSkeleton(count = 6) }
        } else if (state.error != null && state.apps.isEmpty()) {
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
                                color = MaterialTheme.colorScheme.onPrimary,
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }
        } else {
            items(state.apps, key = { "${it.source.token}:${it.appId}:${it.packageName}" }) { app ->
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
                            size = 52.dp,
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
                                text = listOfNotNull(
                                    app.versionName.takeIf { it.isNotBlank() }?.let { "v$it" },
                                    app.apkSize.takeIf { it > 0 }?.let { FormatUtils.formatSize(it) },
                                    app.category.takeIf { it.isNotBlank() },
                                ).joinToString(" · ").ifBlank { app.packageName },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            SourcePill(source = app.source)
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
                }
            }

            if (state.apps.isNotEmpty()) {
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
                                    text = "加载更多",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
