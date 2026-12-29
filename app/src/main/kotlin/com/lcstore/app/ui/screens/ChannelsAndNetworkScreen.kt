package com.lcstore.app.ui.screens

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lcstore.app.domain.model.market.AppSource
import com.lcstore.app.domain.model.preference.FdroidMirror
import com.lcstore.app.domain.repository.ChannelHealthLevel
import com.lcstore.app.domain.repository.ChannelHealthStatus
import com.lcstore.app.domain.repository.DiagnosticLogState
import com.lcstore.app.domain.repository.FeaturePreferences
import com.lcstore.app.domain.repository.ProxyProtocol
import com.lcstore.app.domain.repository.SourceProxySettings
import com.lcstore.app.ui.components.BentoCard
import com.lcstore.app.ui.components.ChannelHealthBadge
import com.lcstore.app.ui.components.FormatUtils
import com.lcstore.app.ui.components.SourcePill
import com.lcstore.app.ui.liquid.LiquidActionButton
import com.lcstore.app.ui.liquid.LiquidIconButton
import com.lcstore.app.ui.model.SourceCatalog
import com.lcstore.app.ui.model.SourceGroup
import com.lcstore.app.ui.theme.AmberGold
import com.lcstore.app.ui.theme.EditorialCoral
import com.lcstore.app.ui.theme.EmeraldMint

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChannelsAndNetworkScreen(
    healthStates: Map<AppSource, ChannelHealthStatus>,
    isProbing: Boolean,
    proxySettings: SourceProxySettings,
    featureSettings: FeaturePreferences,
    diagnosticLogState: DiagnosticLogState,
    selectedSearchSources: Set<AppSource>,
    onBack: () -> Unit,
    onProbeAll: () -> Unit,
    onProbeSingle: (AppSource) -> Unit,
    onResetAllCircuits: () -> Unit,
    onToggleSearchSource: (AppSource) -> Unit,
    onSaveProxy: (SourceProxySettings) -> Unit,
    onApplyOverseasPreset: (SourceProxySettings) -> Unit,
    onSetFdroidMirror: (FdroidMirror) -> Unit,
    onSetGithubMirror: (String) -> Unit,
    onSetDiagnosticLogEnabled: (Boolean) -> Unit,
    onClearDiagnosticLogs: () -> Unit,
) {
    var activeTab by remember { mutableIntStateOf(0) }

    // Local editable proxy draft synchronized with saved proxySettings
    var enabled by remember { mutableStateOf(proxySettings.enabled) }
    var followSystem by remember { mutableStateOf(proxySettings.followSystemProxy) }
    var protocol by remember { mutableStateOf(proxySettings.protocol) }
    var host by remember { mutableStateOf(proxySettings.host) }
    var portText by remember { mutableStateOf(proxySettings.port.toString()) }
    var username by remember { mutableStateOf(proxySettings.username) }
    var password by remember { mutableStateOf(proxySettings.password) }
    var proxySources by remember { mutableStateOf(proxySettings.sources) }
    var githubMirrorText by remember { mutableStateOf(featureSettings.githubReleaseMirror) }

    LaunchedEffect(proxySettings) {
        enabled = proxySettings.enabled
        followSystem = proxySettings.followSystemProxy
        protocol = proxySettings.protocol
        host = proxySettings.host
        portText = proxySettings.port.toString()
        username = proxySettings.username
        password = proxySettings.password
        proxySources = proxySettings.sources
    }
    LaunchedEffect(featureSettings.githubReleaseMirror) {
        githubMirrorText = featureSettings.githubReleaseMirror
    }

    val healthyCount = healthStates.values.count { it.level == ChannelHealthLevel.HEALTHY }
    val slowCount = healthStates.values.count { it.level == ChannelHealthLevel.SLOW }
    val errorCount = healthStates.values.count {
        it.level in setOf(
            ChannelHealthLevel.NEEDS_PROXY,
            ChannelHealthLevel.RATE_LIMITED,
            ChannelHealthLevel.DEGRADED,
            ChannelHealthLevel.CIRCUIT_OPEN,
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Floating Glass Top Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    LiquidIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "返回",
                        onClick = onBack,
                    )
                    Column {
                        Text(
                            text = "CHANNELS & NETWORK",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "渠道与网络中心",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }
                LiquidIconButton(
                    icon = Icons.Rounded.Speed,
                    contentDescription = "全渠道测速",
                    onClick = onProbeAll,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }

        // Section Switcher
        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                listOf("渠道诊断", "分流代理", "镜像与日志").forEachIndexed { idx, label ->
                    SegmentedButton(
                        selected = activeTab == idx,
                        onClick = { activeTab = idx },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = 3),
                        label = { Text(label, maxLines = 1) },
                    )
                }
            }
        }

        when (activeTab) {
            0 -> {
                // Health Overview Summary Card
                item {
                    BentoCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text("32 渠道实时健康度", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = if (isProbing) "正在并发测速中…" else "已开启 ${selectedSearchSources.size} 个默认聚合搜索源",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (isProbing) {
                                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.4.dp)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                HealthStatTile("畅通", healthyCount.toString(), EmeraldMint, Modifier.weight(1f))
                                HealthStatTile("偏慢", slowCount.toString(), AmberGold, Modifier.weight(1f))
                                HealthStatTile("异常/需代理", errorCount.toString(), EditorialCoral, Modifier.weight(1f))
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                LiquidActionButton(
                                    onClick = onProbeAll,
                                    enabled = !isProbing,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Rounded.NetworkCheck, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Text("一键全渠道测速", color = Color.White, style = MaterialTheme.typography.labelLarge)
                                }
                                OutlinedButton(
                                    onClick = onResetAllCircuits,
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier.height(46.dp),
                                ) {
                                    Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(4.dp))
                                    Text("重置熔断")
                                }
                            }
                        }
                    }
                }

                // Grouped 32 Channels List
                SourceGroup.entries.forEach { group ->
                    val groupSources = SourceCatalog.all.filter { it.group == group }
                    item(key = "group_${group.name}") {
                        Text(
                            text = "${group.label} (${groupSources.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 4.dp, start = 4.dp),
                        )
                    }
                    items(groupSources, key = { it.source.token }) { meta ->
                        val status = healthStates[meta.source] ?: ChannelHealthStatus(meta.source)
                        val isSearchEnabled = meta.source in selectedSearchSources
                        val isProxied = proxySettings.appliesTo(meta.source)
                        BentoCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        SourcePill(source = meta.source, showNewTag = true)
                                        Text(
                                            text = meta.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    ChannelHealthBadge(level = status.level, latencyMs = status.lastLatencyMs)
                                }

                                if (!status.lastError.isNullOrBlank()) {
                                    Text(
                                        text = status.lastError!!,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = EditorialCoral,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    val caps = buildList {
                                        add("搜索")
                                        if (meta.source.capabilities.supportsUpdates) add("更新")
                                        if (meta.source.capabilities.supportsHistoricalVersions) add("历史版")
                                        if (meta.source.capabilities.supportsComments) add("评论")
                                        if (isProxied) add("走代理")
                                    }.joinToString(" · ")
                                    Text(
                                        text = caps,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Surface(
                                            onClick = { onProbeSingle(meta.source) },
                                            shape = RoundedCornerShape(999.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainer,
                                        ) {
                                            Text(
                                                text = "测速",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            )
                                        }
                                        Surface(
                                            onClick = { onToggleSearchSource(meta.source) },
                                            shape = RoundedCornerShape(999.dp),
                                            color = if (isSearchEnabled) {
                                                MaterialTheme.colorScheme.primaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.surfaceContainer
                                            },
                                        ) {
                                            Text(
                                                text = if (isSearchEnabled) "已入聚合搜" else "加入搜索",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isSearchEnabled) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                // Proxy & Split Routing Config
                item {
                    BentoCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("启用按源分流代理", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "仅对下方勾选的渠道生效，国内大厂商店保持直连不降速",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(checked = enabled, onCheckedChange = { enabled = it })
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("跟随系统代理 / VPN", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "已开启系统 VPN 时可直接跟随系统网络栈",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(checked = followSystem, onCheckedChange = { followSystem = it })
                            }

                            if (!followSystem) {
                                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                    ProxyProtocol.entries.forEachIndexed { idx, p ->
                                        SegmentedButton(
                                            selected = protocol == p,
                                            onClick = { protocol = p },
                                            shape = SegmentedButtonDefaults.itemShape(idx, ProxyProtocol.entries.size),
                                            label = { Text(p.name) },
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedTextField(
                                        value = host,
                                        onValueChange = { host = it },
                                        label = { Text("代理主机") },
                                        placeholder = { Text("127.0.0.1") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier.weight(2f),
                                    )
                                    OutlinedTextField(
                                        value = portText,
                                        onValueChange = { portText = it.filter(Char::isDigit).take(5) },
                                        label = { Text("端口") },
                                        placeholder = { Text("7890") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedTextField(
                                        value = username,
                                        onValueChange = { username = it },
                                        label = { Text("用户名（可选）") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier.weight(1f),
                                    )
                                    OutlinedTextField(
                                        value = password,
                                        onValueChange = { password = it },
                                        label = { Text("密码（可选）") },
                                        singleLine = true,
                                        visualTransformation = PasswordVisualTransformation(),
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("代理生效渠道 (${proxySources.size})", style = MaterialTheme.typography.titleSmall)
                                Surface(
                                    onClick = {
                                        proxySources = SourceProxySettings.defaultOverseasSources
                                        enabled = true
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                ) {
                                    Text(
                                        text = "一键选中海外源",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    )
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                SourceCatalog.all.forEach { meta ->
                                    val selected = meta.source in proxySources
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            proxySources = if (selected) {
                                                proxySources - meta.source
                                            } else {
                                                proxySources + meta.source
                                            }
                                        },
                                        label = { Text(meta.shortTitle, style = MaterialTheme.typography.labelSmall) },
                                        shape = RoundedCornerShape(999.dp),
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                LiquidActionButton(
                                    onClick = {
                                        val draft = SourceProxySettings(
                                            enabled = enabled,
                                            protocol = protocol,
                                            host = host.trim().ifBlank { "127.0.0.1" },
                                            port = portText.toIntOrNull()?.coerceIn(1, 65535) ?: 7890,
                                            sources = proxySources,
                                            username = username.trim(),
                                            password = password,
                                            followSystemProxy = followSystem,
                                        )
                                        onSaveProxy(draft)
                                    },
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Text("保存代理配置", color = Color.White, style = MaterialTheme.typography.labelLarge)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val draft = SourceProxySettings(
                                            enabled = true,
                                            protocol = protocol,
                                            host = host.trim().ifBlank { "127.0.0.1" },
                                            port = portText.toIntOrNull()?.coerceIn(1, 65535) ?: 7890,
                                            sources = SourceProxySettings.defaultOverseasSources,
                                            username = username.trim(),
                                            password = password,
                                            followSystemProxy = followSystem,
                                        )
                                        onApplyOverseasPreset(draft)
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier.height(46.dp),
                                ) {
                                    Icon(Icons.Rounded.VpnKey, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(4.dp))
                                    Text("海外预设")
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                // Mirrors & Diagnostic Logs
                item {
                    BentoCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Rounded.CloudSync, null, tint = MaterialTheme.colorScheme.primary)
                                Text("开源镜像加速", style = MaterialTheme.typography.titleMedium)
                            }

                            Text("F-Droid 仓库镜像", style = MaterialTheme.typography.titleSmall)
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                FdroidMirror.entries.forEachIndexed { idx, mirror ->
                                    val label = when (mirror) {
                                        FdroidMirror.OFFICIAL -> "官方源"
                                        FdroidMirror.TUNA -> "清华 TUNA"
                                        FdroidMirror.NJU -> "南大 NJU"
                                    }
                                    SegmentedButton(
                                        selected = featureSettings.fdroidMirror == mirror,
                                        onClick = { onSetFdroidMirror(mirror) },
                                        shape = SegmentedButtonDefaults.itemShape(idx, FdroidMirror.entries.size),
                                        label = { Text(label, maxLines = 1) },
                                    )
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                            Text("GitHub Release 下载加速镜像", style = MaterialTheme.typography.titleSmall)
                            OutlinedTextField(
                                value = githubMirrorText,
                                onValueChange = { githubMirrorText = it },
                                placeholder = { Text("留空直连，例如 https://ghfast.top/") },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            LiquidActionButton(
                                onClick = { onSetGithubMirror(githubMirrorText) },
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("保存 GitHub 镜像设置", color = Color.White, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }

                item {
                    BentoCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Rounded.BugReport, null, tint = MaterialTheme.colorScheme.primary)
                                    Column {
                                        Text("本地网络诊断日志", style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "当前占用 ${FormatUtils.formatSize(diagnosticLogState.sizeBytes)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Switch(
                                    checked = diagnosticLogState.enabled,
                                    onCheckedChange = onSetDiagnosticLogEnabled,
                                )
                            }
                            OutlinedButton(
                                onClick = onClearDiagnosticLogs,
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("清空诊断日志")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HealthStatTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = accent.copy(alpha = 0.10f),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = accent,
                fontWeight = FontWeight.ExtraBold,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}
