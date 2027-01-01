package com.lcstore.app.ui.liquid

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.spring
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceAtMost
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.fastRoundToInt
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.isRenderEffectSupported
import com.kyant.backdrop.isRuntimeShaderSupported
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule
import com.kyant.shapes.RoundedRectangle
import com.lcstore.app.domain.model.download.DownloadPhase
import com.lcstore.app.domain.model.download.DownloadState
import com.lcstore.app.ui.components.NavTabItem
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.tanh

/**
 * Hardware-adaptive Liquid Glass surface powered by Kyant0/AndroidLiquidGlass.
 * - API 33+ (ULTRA): vibrancy + blur + AGSL lens refraction + Highlight + Shadow
 * - API 31–32 (BALANCED): RenderEffect blur + Highlight + subtle glass tint
 * - API 26–30 / REDUCED: high-clarity frosted surface + specular border + soft shadow
 */
fun Modifier.liquidGlassSurface(
    backdrop: Backdrop?,
    shape: Shape = Capsule(),
    quality: LiquidGlassQuality = LiquidGlassQuality.ULTRA,
    tint: Color = Color.Unspecified,
    surfaceColor: Color = Color.Unspecified,
    blurRadius: Dp = 10.dp,
    lensHeight: Dp = 14.dp,
    lensAmount: Dp = 24.dp,
    isDark: Boolean = false,
): Modifier = composed {
    val defaultFill = if (surfaceColor.isSpecified) {
        surfaceColor
    } else if (isDark) {
        Color(0xFF141822).copy(alpha = if (backdrop == null || quality == LiquidGlassQuality.REDUCED) 0.88f else 0.44f)
    } else {
        Color(0xFFFAFAFC).copy(alpha = if (backdrop == null || quality == LiquidGlassQuality.REDUCED) 0.92f else 0.56f)
    }

    val useBackdrop = backdrop != null && quality != LiquidGlassQuality.REDUCED && isRenderEffectSupported()
    if (useBackdrop && backdrop != null) {
        val useLens = quality == LiquidGlassQuality.ULTRA && isRuntimeShaderSupported()
        this.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                vibrancy()
                blur(blurRadius.toPx())
                if (useLens) {
                    lens(lensHeight.toPx(), lensAmount.toPx())
                }
            },
            highlight = { Highlight.Default },
            shadow = {
                Shadow(
                    radius = 16.dp,
                    color = Color.Black.copy(alpha = if (isDark) 0.34f else 0.10f),
                )
            },
            onDrawSurface = {
                if (tint.isSpecified) {
                    drawRect(tint, blendMode = BlendMode.Hue)
                    drawRect(tint.copy(alpha = 0.72f))
                }
                drawRect(defaultFill)
            },
        )
    } else {
        val borderBrush = Brush.verticalGradient(
            if (isDark) {
                listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.06f))
            } else {
                listOf(Color.White.copy(alpha = 0.90f), Color.Black.copy(alpha = 0.08f))
            },
        )
        this
            .shadow(
                elevation = 8.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.08f),
                spotColor = Color.Black.copy(alpha = 0.14f),
            )
            .clip(shape)
            .background(if (tint.isSpecified) tint.copy(alpha = 0.88f) else defaultFill)
            .border(0.8.dp, borderBrush, shape)
    }
}

/**
 * Interactive Liquid Glass Pill Button inspired by Kyant0/AndroidLiquidGlass LiquidButton.
 */
@Composable
fun LiquidActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = LocalLiquidBackdrop.current,
    quality: LiquidGlassQuality = LocalLiquidQuality.current,
    tint: Color = Color.Unspecified,
    surfaceColor: Color = Color.Unspecified,
    height: Dp = 46.dp,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    val isDark = MaterialTheme.colorScheme.background.red < 0.2f
    val scope = rememberCoroutineScope()
    val highlight = remember(scope) { InteractiveHighlight(scope) }
    val useBackdrop = backdrop != null && quality != LiquidGlassQuality.REDUCED && isRenderEffectSupported()
    val useLens = quality == LiquidGlassQuality.ULTRA && isRuntimeShaderSupported()

    val baseModifier = if (useBackdrop && backdrop != null) {
        modifier.drawBackdrop(
            backdrop = backdrop,
            shape = { Capsule() },
            effects = {
                vibrancy()
                blur(4.dp.toPx())
                if (useLens) {
                    lens(12.dp.toPx(), 22.dp.toPx())
                }
            },
            layerBlock = if (enabled) {
                {
                    val width = size.width
                    val h = size.height
                    val progress = highlight.pressProgress
                    val scale = lerp(1f, 1f + 4.dp.toPx() / h.coerceAtLeast(1f), progress)
                    val maxOffset = size.minDimension.coerceAtLeast(1f)
                    val offset = highlight.offset
                    translationX = maxOffset * tanh(0.05f * offset.x / maxOffset)
                    translationY = maxOffset * tanh(0.05f * offset.y / maxOffset)

                    val maxDragScale = 4.dp.toPx() / h.coerceAtLeast(1f)
                    val angle = atan2(offset.y, offset.x)
                    scaleX = scale + maxDragScale * abs(cos(angle) * offset.x / size.maxDimension.coerceAtLeast(1f)) *
                        (width / h.coerceAtLeast(1f)).fastCoerceAtMost(1f)
                    scaleY = scale + maxDragScale * abs(sin(angle) * offset.y / size.maxDimension.coerceAtLeast(1f)) *
                        (h / width.coerceAtLeast(1f)).fastCoerceAtMost(1f)
                }
            } else {
                null
            },
            onDrawSurface = {
                if (tint.isSpecified) {
                    drawRect(tint, blendMode = BlendMode.Hue)
                    drawRect(tint.copy(alpha = if (enabled) 0.78f else 0.35f))
                } else if (surfaceColor.isSpecified) {
                    drawRect(surfaceColor)
                } else {
                    drawRect(
                        if (isDark) Color(0xFF1A2030).copy(alpha = 0.56f)
                        else Color.White.copy(alpha = 0.68f),
                    )
                }
            },
        )
    } else {
        modifier.liquidGlassSurface(
            backdrop = backdrop,
            shape = Capsule(),
            quality = LiquidGlassQuality.REDUCED,
            tint = tint,
            surfaceColor = surfaceColor,
            isDark = isDark,
        )
    }

    Row(
        modifier = baseModifier
            .clickable(
                enabled = enabled,
                interactionSource = null,
                indication = if (useBackdrop) null else LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            )
            .then(
                if (enabled && useBackdrop) {
                    Modifier
                        .then(highlight.modifier)
                        .then(highlight.gestureModifier)
                } else {
                    Modifier
                },
            )
            .height(height)
            .padding(horizontal = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/**
 * Circular Liquid Glass Icon Button for top bars, search orb, and floating controls.
 */
@Composable
fun LiquidIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = LocalLiquidBackdrop.current,
    quality: LiquidGlassQuality = LocalLiquidQuality.current,
    size: Dp = 44.dp,
    iconSize: Dp = 20.dp,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    containerTint: Color = Color.Unspecified,
) {
    val isDark = MaterialTheme.colorScheme.background.red < 0.2f
    Box(
        modifier = modifier
            .size(size)
            .liquidGlassSurface(
                backdrop = backdrop,
                shape = CircleShape,
                quality = quality,
                tint = containerTint,
                blurRadius = 8.dp,
                lensHeight = 10.dp,
                lensAmount = 18.dp,
                isDark = isDark,
            )
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}

/**
 * True Kyant0 LiquidBottomTabs Dock + Floating Liquid Search Orb (iOS 26 Liquid Glass layout).
 * Supports both tap and smooth horizontal drag with damped spring refraction!
 */
@Composable
fun LiquidGlassDock(
    items: List<NavTabItem>,
    selectedRoute: String,
    onSelect: (String) -> Unit,
    onOpenSearch: () -> Unit,
    backdrop: Backdrop? = LocalLiquidBackdrop.current,
    quality: LiquidGlassQuality = LocalLiquidQuality.current,
    modifier: Modifier = Modifier,
) {
    val isDark = MaterialTheme.colorScheme.background.red < 0.2f
    val containerColor = if (isDark) Color(0xFF121622).copy(alpha = 0.42f) else Color(0xFFFAFAFC).copy(alpha = 0.46f)
    val selectedIndex = items.indexOfFirst { it.route == selectedRoute }.coerceAtLeast(0)
    val tabsCount = items.size.coerceAtLeast(1)
    val useBackdrop = backdrop != null && quality != LiquidGlassQuality.REDUCED && isRenderEffectSupported()
    val useLens = quality == LiquidGlassQuality.ULTRA && isRuntimeShaderSupported()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BoxWithConstraints(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart,
        ) {
            val density = LocalDensity.current
            val tabWidthPx = with(density) {
                ((constraints.maxWidth.toFloat() - 8.dp.toPx()) / tabsCount).coerceAtLeast(1f)
            }
            val offsetAnimation = remember { Animatable(0f) }
            val panelOffset by remember(density) {
                derivedStateOf {
                    val w = constraints.maxWidth.coerceAtLeast(1)
                    val fraction = (offsetAnimation.value / w).fastCoerceIn(-1f, 1f)
                    with(density) {
                        4.dp.toPx() * fraction.sign * EaseOut.transform(abs(fraction))
                    }
                }
            }

            val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
            val scope = rememberCoroutineScope()
            var currentIndex by remember { mutableIntStateOf(selectedIndex) }
            val dragAnim = remember(scope, tabsCount) {
                DampedDragAnimation(
                    animationScope = scope,
                    initialValue = selectedIndex.toFloat(),
                    valueRange = 0f..(tabsCount - 1).toFloat(),
                    visibilityThreshold = 0.001f,
                    initialScale = 1f,
                    pressedScale = 1.24f,
                    onDragStarted = {},
                    onDragStopped = {
                        val targetIdx = targetValue.fastRoundToInt().fastCoerceIn(0, tabsCount - 1)
                        currentIndex = targetIdx
                        animateToValue(targetIdx.toFloat())
                        scope.launch { offsetAnimation.animateTo(0f, spring(1f, 300f, 0.5f)) }
                    },
                    onDrag = { _, dragAmount ->
                        updateValue(
                            (targetValue + dragAmount.x / tabWidthPx * if (isLtr) 1f else -1f)
                                .fastCoerceIn(0f, (tabsCount - 1).toFloat()),
                        )
                        scope.launch { offsetAnimation.snapTo(offsetAnimation.value + dragAmount.x) }
                    },
                )
            }

            LaunchedEffect(selectedIndex) {
                if (currentIndex != selectedIndex) {
                    currentIndex = selectedIndex
                    dragAnim.animateToValue(selectedIndex.toFloat())
                }
            }
            LaunchedEffect(dragAnim) {
                snapshotFlow { currentIndex }
                    .drop(1)
                    .collectLatest { idx ->
                        items.getOrNull(idx)?.let { onSelect(it.route) }
                    }
            }

            val highlight = remember(scope) {
                InteractiveHighlight(
                    animationScope = scope,
                    position = { size, _ ->
                        Offset(
                            if (isLtr) (dragAnim.value + 0.5f) * tabWidthPx + panelOffset
                            else size.width - (dragAnim.value + 0.5f) * tabWidthPx + panelOffset,
                            size.height / 2f,
                        )
                    },
                )
            }

            // Dock Glass Container
            Box(
                modifier = Modifier
                    .graphicsLayer { translationX = panelOffset }
                    .let { base ->
                        if (useBackdrop && backdrop != null) {
                            base.drawBackdrop(
                                backdrop = backdrop,
                                shape = { Capsule() },
                                effects = {
                                    vibrancy()
                                    blur(10.dp.toPx())
                                    if (useLens) {
                                        lens(20.dp.toPx(), 24.dp.toPx())
                                    }
                                },
                                highlight = { Highlight.Default },
                                shadow = {
                                    Shadow(
                                        radius = 20.dp,
                                        color = Color.Black.copy(alpha = if (isDark) 0.40f else 0.12f),
                                    )
                                },
                                layerBlock = {
                                    val p = dragAnim.pressProgress
                                    val s = lerp(1f, 1f + 12.dp.toPx() / size.width.coerceAtLeast(1f), p)
                                    scaleX = s
                                    scaleY = s
                                },
                                onDrawSurface = { drawRect(containerColor) },
                            )
                        } else {
                            base.liquidGlassSurface(
                                backdrop = backdrop,
                                shape = Capsule(),
                                quality = LiquidGlassQuality.REDUCED,
                                isDark = isDark,
                            )
                        }
                    }
                    .then(highlight.modifier)
                    .height(62.dp)
                    .fillMaxWidth()
                    .padding(4.dp),
            ) {
                // Active Refractive Bubble Indicator
                val bubbleFill = if (isDark) {
                    Color.White.copy(alpha = 0.14f)
                } else {
                    Color.White.copy(alpha = 0.68f)
                }
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            val clamped = dragAnim.value.fastCoerceIn(0f, (tabsCount - 1).toFloat())
                            translationX = if (isLtr) clamped * tabWidthPx else (tabsCount - 1 - clamped) * tabWidthPx
                            scaleX = lerp(1f, 1.08f, dragAnim.pressProgress)
                            scaleY = lerp(1f, 1.08f, dragAnim.pressProgress)
                        }
                        .width(with(density) { tabWidthPx.toDp() })
                        .fillMaxHeight()
                        .let { indicatorMod ->
                            if (useBackdrop && useLens && backdrop != null) {
                                indicatorMod.drawBackdrop(
                                    backdrop = backdrop,
                                    shape = { Capsule() },
                                    effects = {
                                        val p = dragAnim.pressProgress
                                        lens(10.dp.toPx() + 8.dp.toPx() * p, 16.dp.toPx() + 8.dp.toPx() * p)
                                    },
                                    highlight = { Highlight.Default },
                                    innerShadow = {
                                        InnerShadow(
                                            radius = 6.dp,
                                            color = Color.White.copy(alpha = if (isDark) 0.10f else 0.35f),
                                        )
                                    },
                                    onDrawSurface = { drawRect(bubbleFill) },
                                )
                            } else {
                                indicatorMod
                                    .clip(Capsule())
                                    .background(bubbleFill)
                                    .border(
                                        0.75.dp,
                                        Color.White.copy(alpha = if (isDark) 0.22f else 0.85f),
                                        Capsule(),
                                    )
                            }
                        },
                )

                // Tab Items Row (supports both tap and drag)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight()
                        .then(dragAnim.modifier),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    items.forEachIndexed { idx, item ->
                        val isSelected = idx == selectedIndex
                        val tint by animateColorAsState(
                            targetValue = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
                            },
                            label = "liquidTabTint",
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(Capsule())
                                .semantics { selected = isSelected }
                                .clickable(
                                    interactionSource = null,
                                    indication = null,
                                    role = Role.Tab,
                                ) {
                                    currentIndex = idx
                                    dragAnim.animateToValue(idx.toFloat())
                                    onSelect(item.route)
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                        ) {
                            Box {
                                Icon(
                                    imageVector = if (isSelected) item.selectedIcon else item.icon,
                                    contentDescription = item.label,
                                    tint = tint,
                                    modifier = Modifier.size(22.dp),
                                )
                                if (item.badgeCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.secondary),
                                    )
                                }
                            }
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = tint,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }

        // Detached Floating Liquid Search Orb (iOS 26 Liquid Glass companion button)
        LiquidIconButton(
            icon = Icons.Rounded.Search,
            contentDescription = "多源搜索",
            onClick = onOpenSearch,
            backdrop = backdrop,
            quality = quality,
            size = 60.dp,
            iconSize = 24.dp,
            tint = MaterialTheme.colorScheme.primary,
        )
    }
}

/**
 * Floating Liquid Glass Toast Pill.
 */
@Composable
fun LiquidToastPill(
    message: String,
    backdrop: Backdrop? = LocalLiquidBackdrop.current,
    quality: LiquidGlassQuality = LocalLiquidQuality.current,
    modifier: Modifier = Modifier,
) {
    val isDark = MaterialTheme.colorScheme.background.red < 0.2f
    Box(
        modifier = modifier
            .padding(horizontal = 24.dp)
            .liquidGlassSurface(
                backdrop = backdrop,
                shape = Capsule(),
                quality = quality,
                blurRadius = 12.dp,
                lensHeight = 10.dp,
                lensAmount = 16.dp,
                isDark = isDark,
            )
            .padding(horizontal = 18.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Global Floating Mini Download Capsule shown above the Bottom Dock while downloads are active.
 */
@Composable
fun LiquidMiniDownloadBar(
    activeDownloads: List<DownloadState>,
    onClick: () -> Unit,
    backdrop: Backdrop? = LocalLiquidBackdrop.current,
    quality: LiquidGlassQuality = LocalLiquidQuality.current,
    modifier: Modifier = Modifier,
) {
    val primary = activeDownloads.firstOrNull() ?: return
    val isDark = MaterialTheme.colorScheme.background.red < 0.2f
    val pct = primary.progress?.coerceIn(0, 100)
    val speed = com.lcstore.app.ui.components.FormatUtils.formatSpeed(primary.bytesPerSecond)
    val phaseText = when (primary.phase) {
        DownloadPhase.QUEUED -> "排队中"
        DownloadPhase.DOWNLOADING -> buildString {
            append(if (pct != null) "$pct%" else "下载中")
            if (speed.isNotBlank()) append(" · $speed")
        }
        DownloadPhase.FINALIZING -> "校验落位中"
        DownloadPhase.PAUSED -> "已暂停"
        DownloadPhase.INSTALLING -> "安装中"
        DownloadPhase.AWAITING_USER_ACTION -> "等待确认安装"
        DownloadPhase.DOWNLOADED -> "待安装"
        DownloadPhase.FAILED -> "下载失败"
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .liquidGlassSurface(
                backdrop = backdrop,
                shape = RoundedRectangle(20.dp),
                quality = quality,
                blurRadius = 10.dp,
                lensHeight = 10.dp,
                lensAmount = 18.dp,
                isDark = isDark,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.Download,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (activeDownloads.size > 1) {
                        "${primary.displayName} 等 ${activeDownloads.size} 个任务"
                    } else {
                        primary.displayName
                    },
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = phaseText,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            if (primary.phase == DownloadPhase.DOWNLOADING && pct != null) {
                LinearProgressIndicator(
                    progress = { pct / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp)),
                )
            } else {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp)),
                )
            }
        }
    }
}
