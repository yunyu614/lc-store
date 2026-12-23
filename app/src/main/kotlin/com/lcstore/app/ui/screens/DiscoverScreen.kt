package com.lcstore.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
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
import com.lcstore.app.ui.components.SourcePill
import com.lcstore.app.ui.model.SourceCatalog
import com.lcstore.app.ui.viewmodel.DiscoverUiState

@Composable
fun DiscoverScreen(
    state: DiscoverUiState,
    onSelectSource: (AppSource) -> Unit,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAppDetail: (MarketAppInfo) -> Unit,
    onDownloadApp: (MarketAppInfo) -> Unit,
) {
    val isDark = MaterialTheme.colorScheme.background.red < 0.2f
    val heroGradient = if (isDark) {
        Brush.verticalGradient(
            listOf(Color(0xFF14214A), Color(0xFF1A2D66), MaterialTheme.colorScheme.background),
        )
    } else {
        Brush.verticalGradient(
            listOf(Color(0xFF2848C8), Color(0xFF5377F0), Color(0xFF8AA8FF)),
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // 1. Atmospheric Full-Bleed Gradient Header + Seamless Curved Sheet Top
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(heroGradient)
                    .statusBarsPadding(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 22.dp, end = 20.dp, top = 16.dp, bottom = 18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "发现",
                                style = MaterialTheme.typography.displaySmall,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                text = "LC Store · 多源精选画报",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.82f),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.2f))
                                    .clickable(onClick = onRefresh),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "刷新",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.2f))
                                    .clickable(onClick = onOpenSettings),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = "设置",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }

                    // Featured Hero Spotlight nestled inside the atmospheric header
                    val hero = state.items.firstOrNull()
                    if (hero != null) {
                        Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
                            HeroEditorialSpotlight(
                                item = hero,
                                source = state.activeFeedSource,
                                onOpenAppDetail = onOpenAppDetail,
                                onDownloadApp = onDownloadApp,
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                    }

                    // Curved top edge of the lower white/alabaster canvas
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(24.dp)
                            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                            .background(MaterialTheme.colorScheme.background),
                    )
                }
            }
        }

        // 2. Clean Source Switcher Pills (no cluttered 4-tile grid!)
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(SourceCatalog.todayFeedSources) { source ->
                    val meta = SourceCatalog.metaOf(source)
                    val selected = state.activeFeedSource == source
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectSource(source) },
                        label = {
                            Text(
                                text = meta.shortTitle,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        },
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

        // 3. Loading / Error / Clean Curated Cards
        if (state.isLoading && state.items.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(strokeWidth = 3.dp)
                }
            }
        } else if (state.error != null && state.items.isEmpty()) {
            item {
                BentoCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = state.error,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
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
            items(state.items.drop(1)) { item ->
                Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                    EditorialFeedCard(
                        item = item,
                        source = state.activeFeedSource,
                        onOpenAppDetail = onOpenAppDetail,
                        onDownloadApp = onDownloadApp,
                    )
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
            .height(250.dp)
            .clip(shape)
            .background(Color(0xFF121826))
            .border(1.dp, Color.White.copy(alpha = 0.25f), shape)
            .clickable(enabled = featuredApp != null) {
                featuredApp?.let(onOpenAppDetail)
            },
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
                        listOf(
                            Color.Black.copy(alpha = 0.12f),
                            Color.Black.copy(alpha = 0.35f),
                            Color.Black.copy(alpha = 0.85f),
                        ),
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.22f),
                ) {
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
                        AppIconCard(
                            iconUrl = featuredApp.icon,
                            appName = featuredApp.displayName,
                            size = 42.dp,
                            cornerRadius = 12.dp,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = featuredApp.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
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
    BentoCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 24.dp,
        onClick = { app?.let(onOpenAppDetail) },
    ) {
        if (item.coverImage.isNotBlank()) {
            AsyncImage(
                model = item.coverImage,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp),
            )
        }
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SourcePill(source = source)
                if (item.awardName.isNotBlank()) {
                    Text(
                        text = item.awardName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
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
                    AppIconCard(
                        iconUrl = app.icon,
                        appName = app.displayName,
                        size = 44.dp,
                        cornerRadius = 12.dp,
                    )
                    Column(modifier = Modifier.weight(1f)) {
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
