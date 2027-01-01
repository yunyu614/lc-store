package com.lcstore.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.lcstore.app.domain.model.market.AppSource
import com.lcstore.app.domain.repository.ChannelHealthLevel
import com.lcstore.app.domain.repository.ChannelHealthStatus
import com.lcstore.app.domain.repository.SourceProxySettings
import com.lcstore.app.ui.liquid.LiquidGlassQuality
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lcstore.app.BuildConfig
import com.lcstore.app.R
import com.lcstore.app.domain.model.download.DownloadState
import com.lcstore.app.domain.model.installer.InstallerCandidate
import com.lcstore.app.domain.model.installer.InstallerMode
import com.lcstore.app.domain.repository.FavoriteApp
import com.lcstore.app.domain.repository.ReleaseTokenState
import com.lcstore.app.ui.components.BentoCard
import com.lcstore.app.ui.theme.CobaltIndigo
import com.lcstore.app.ui.theme.EditorialCoral
import com.lcstore.app.ui.theme.EmeraldMint
import com.lcstore.app.ui.viewmodel.GithubLoginUiState
import com.lcstore.app.ui.viewmodel.MineUiState
import com.lcstore.app.ui.viewmodel.SettingsUiState
import com.lcstore.app.ui.theme.ThemeMode

private enum class MineSheet {
    NONE,
    INSTALLER,
    THIRD_PARTY_PICKER,
    GITHUB,
    APPEARANCE,
    DOWNLOAD_PREFS,
    BACKUP,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MineScreen(
    mineState: MineUiState,
    settingsState: SettingsUiState,
    downloads: Map<String, DownloadState>,
    savedPackagesCount: Int,
    installerCandidates: List<InstallerCandidate>,
    favorites: List<FavoriteApp>,
    githubToken: ReleaseTokenState,
    githubLogin: GithubLoginUiState,
    proxySettings: SourceProxySettings = SourceProxySettings(),
    channelHealth: Map<AppSource, ChannelHealthStatus> = emptyMap(),
    onOpenUpdates: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenInstalled: () -> Unit,
    onOpenChannelsNetwork: () -> Unit = {},
    onOpenAbout: () -> Unit,
    onStartGithubLogin: () -> Unit,
    onCancelGithubLogin: () -> Unit,
    onLogoutGithub: () -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetAmoledBlack: (Boolean) -> Unit,
    onSetLiquidGlassQuality: (LiquidGlassQuality) -> Unit = {},
    onExportBackup: suspend () -> String = { "" },
    onRestoreBackup: (String) -> Unit = {},
    onShowMessage: (String) -> Unit = {},
    onSetAutoTranslate: (Boolean) -> Unit,
    onSetInstallerMode: (InstallerMode) -> Unit,
    onLoadInstallerCandidates: () -> Unit,
    onSelectThirdPartyInstaller: (InstallerCandidate) -> Unit,
    onSetConfirmInstallerOnInstall: (Boolean) -> Unit,
    onSetAutoUpdateEnabled: (Boolean) -> Unit,
    onSetAutoUpdateWifiOnly: (Boolean) -> Unit,
    onSetDownloadConcurrency: (Int) -> Unit,
    onSetDeleteAfterInstall: (Boolean) -> Unit,
    onSetSaveToDownloads: (Boolean) -> Unit,
    onSetDeltaUpdate: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var activeSheet by remember { mutableStateOf(MineSheet.NONE) }

    val installerLabel = when (settingsState.installerMode) {
        InstallerMode.STANDARD -> "系统标准"
        InstallerMode.SHIZUKU -> "Shizuku"
        InstallerMode.DHIZUKU -> "Dhizuku"
        InstallerMode.ROOT -> "Root"
        InstallerMode.THIRD_PARTY -> settingsState.thirdPartyInstallerLabel.ifBlank { "第三方" }
    }
    val themeLabel = when (settingsState.themeMode) {
        ThemeMode.SYSTEM -> "跟随系统"
        ThemeMode.LIGHT -> "浅色"
        ThemeMode.DARK -> if (settingsState.amoledBlack) "纯黑" else "深色"
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 1. Sleek Top Identity Pill Bar (Screenshot 1 inspired compact masthead)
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
                    Image(
                        painter = painterResource(id = R.drawable.ic_launcher_art),
                        contentDescription = "LC Store",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp)),
                    )
                    Column {
                        Text(
                            text = "我的",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            text = if (githubToken.loggedIn) "@${githubToken.login} · 在线" else "LC Store · v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (githubToken.loggedIn) EmeraldMint else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // Compact GitHub status capsule
                Surface(
                    onClick = { activeSheet = MineSheet.GITHUB },
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (githubToken.loggedIn) EmeraldMint else MaterialTheme.colorScheme.outline),
                        )
                        Text(
                            text = if (githubToken.loggedIn) "GitHub 已连" else "登录 GitHub",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }

        // 2. Compact 3-Column Asset Card (Updates / Downloads / Vault)
        item {
            BentoCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CompactStatAction(
                        value = mineState.updates.size.toString(),
                        label = "应用更新",
                        accent = EditorialCoral,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenUpdates,
                    )
                    Box(Modifier.width(0.75.dp).height(28.dp).background(MaterialTheme.colorScheme.outlineVariant))
                    CompactStatAction(
                        value = (downloads.size + savedPackagesCount).toString(),
                        label = "下载中心",
                        accent = CobaltIndigo,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenDownloads,
                    )
                    Box(Modifier.width(0.75.dp).height(28.dp).background(MaterialTheme.colorScheme.outlineVariant))
                    CompactStatAction(
                        value = favorites.size.toString(),
                        label = "我的收藏",
                        accent = EmeraldMint,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenFavorites,
                    )
                }
            }
        }

        // 3. Group 1: Core App Management Entries (Compact Single Rows!)
        item {
            BentoCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
                CompactRowItem(
                    icon = Icons.Rounded.SystemUpdateAlt,
                    iconTint = EditorialCoral,
                    title = "聚合应用更新",
                    subtitle = if (mineState.updates.isNotEmpty()) "${mineState.updates.size} 款可升级" else "检查多源与 LSPosed 新版",
                    trailingValue = if (mineState.updates.isNotEmpty()) "${mineState.updates.size}" else "",
                    onClick = onOpenUpdates,
                )
                RowDivider()
                CompactRowItem(
                    icon = Icons.Rounded.Download,
                    iconTint = CobaltIndigo,
                    title = "下载管理中心",
                    subtitle = if (downloads.isNotEmpty() || savedPackagesCount > 0) {
                        "${downloads.size} 进行中 · $savedPackagesCount 已保存包"
                    } else {
                        "查看下载队列、已存安装包与历史"
                    },
                    trailingValue = if (downloads.size + savedPackagesCount > 0) "${downloads.size + savedPackagesCount}" else "",
                    onClick = onOpenDownloads,
                )
                RowDivider()
                CompactRowItem(
                    icon = Icons.Rounded.Bookmark,
                    iconTint = EmeraldMint,
                    title = "我的收藏",
                    subtitle = "独立管理已收藏的应用与开源项目",
                    trailingValue = if (favorites.isNotEmpty()) "${favorites.size}" else "",
                    onClick = onOpenFavorites,
                )
                RowDivider()
                CompactRowItem(
                    icon = Icons.Rounded.Apps,
                    iconTint = Color(0xFF8B5CF6),
                    title = "已安装应用",
                    subtitle = "按应用名浏览本机应用与历史版本",
                    trailingValue = if (mineState.installedApps.isNotEmpty()) "${mineState.installedApps.size}" else "",
                    onClick = onOpenInstalled,
                )
            }
        }

        // 4. Group 2: Compact Preferences (All Details Neatly Tucked in BottomSheets!)
        item {
            val degradedCount = channelHealth.values.count {
                it.level in setOf(
                    ChannelHealthLevel.NEEDS_PROXY,
                    ChannelHealthLevel.DEGRADED,
                    ChannelHealthLevel.CIRCUIT_OPEN,
                    ChannelHealthLevel.RATE_LIMITED,
                )
            }
            BentoCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
                CompactRowItem(
                    icon = Icons.Rounded.NetworkCheck,
                    iconTint = EmeraldMint,
                    title = "渠道与网络中心",
                    subtitle = if (proxySettings.enabled) {
                        "分流代理已开启（${proxySettings.sources.size} 源）· 测速/镜像/诊断"
                    } else {
                        "32 渠道健康测速、分流代理与 F-Droid/GitHub 镜像"
                    },
                    trailingValue = when {
                        degradedCount > 0 -> "$degradedCount 异常"
                        proxySettings.enabled -> "代理中"
                        else -> "直连"
                    },
                    onClick = onOpenChannelsNetwork,
                )
                RowDivider()
                CompactRowItem(
                    icon = Icons.Rounded.InstallMobile,
                    iconTint = Color(0xFF6366F1),
                    title = "安装器引擎",
                    subtitle = "切换时自动校验系统/Shizuku/Root 权限",
                    trailingValue = installerLabel,
                    onClick = { activeSheet = MineSheet.INSTALLER },
                )
                RowDivider()
                CompactRowItem(
                    icon = Icons.Rounded.Code,
                    iconTint = Color(0xFF0EA5E9),
                    title = "GitHub 账号授权",
                    subtitle = if (githubToken.loggedIn) "@${githubToken.login}" else "登录后限额提升至 5000次/小时",
                    trailingValue = githubLogin.quota?.let { "${it.first}/${it.second}" } ?: if (githubToken.loggedIn) "已登录" else "未登录",
                    onClick = { activeSheet = MineSheet.GITHUB },
                )
                RowDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFF59E0B).copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Translate, null, tint = Color(0xFFF59E0B), modifier = Modifier.size(18.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("自动翻译英文介绍", style = MaterialTheme.typography.bodyLarge, maxLines = 1)
                        Text("英文应用简介与日志自动转中文", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                    Switch(checked = settingsState.autoTranslateEnabled, onCheckedChange = onSetAutoTranslate)
                }
                RowDivider()
                CompactRowItem(
                    icon = Icons.Rounded.Palette,
                    iconTint = Color(0xFFEC4899),
                    title = "外观与液态玻璃",
                    subtitle = "主题色彩、AMOLED 纯黑与玻璃折射质感",
                    trailingValue = "$themeLabel · ${settingsState.liquidGlassQuality.label}",
                    onClick = { activeSheet = MineSheet.APPEARANCE },
                )
                RowDivider()
                CompactRowItem(
                    icon = Icons.Rounded.Tune,
                    iconTint = Color(0xFF14B8A6),
                    title = "自动更新与下载策略",
                    subtitle = if (settingsState.autoUpdateEnabled) {
                        if (settingsState.autoUpdateWifiOnly) "后台自动检查 · 仅 Wi-Fi" else "后台自动检查 · 所有网络"
                    } else {
                        "自动更新、Wi-Fi 限制与差分增量"
                    },
                    trailingValue = if (settingsState.autoUpdateEnabled) "已开启" else "手动",
                    onClick = { activeSheet = MineSheet.DOWNLOAD_PREFS },
                )
            }
        }

        // 5. Group 3: Backup & About
        item {
            BentoCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
                CompactRowItem(
                    icon = Icons.Rounded.Backup,
                    iconTint = Color(0xFF3B82F6),
                    title = "配置备份与还原",
                    subtitle = "导出或恢复代理、镜像与偏好设置 JSON",
                    trailingValue = "",
                    onClick = { activeSheet = MineSheet.BACKUP },
                )
                RowDivider()
                CompactRowItem(
                    icon = Icons.Rounded.Info,
                    iconTint = MaterialTheme.colorScheme.primary,
                    title = "关于 LC Store",
                    subtitle = "作者、免责声明与 GitHub 开源仓库",
                    trailingValue = "v${BuildConfig.VERSION_NAME}",
                    onClick = onOpenAbout,
                )
            }
        }
    }

    // ─── CLEAN MODAL BOTTOM SHEETS ─────────────────────────────────────────────

    if (activeSheet != MineSheet.NONE) {
        ModalBottomSheet(
            onDismissRequest = { activeSheet = MineSheet.NONE },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 22.dp, end = 22.dp, bottom = 34.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                when (activeSheet) {
                    MineSheet.INSTALLER -> {
                        Text("选择安装器引擎", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "切换时将实时校验对应权限与后台服务状态",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        val options = listOf(
                            InstallerMode.STANDARD to ("系统标准安装" to "检测「安装未知应用」权限"),
                            InstallerMode.SHIZUKU to ("Shizuku 静默安装" to "检测 Shizuku 服务并拉起授权"),
                            InstallerMode.DHIZUKU to ("Dhizuku 静默安装" to "检测 Dhizuku 设备所有者环境"),
                            InstallerMode.ROOT to ("Root 特权静默安装" to "实时验证 su 权限"),
                            InstallerMode.THIRD_PARTY to ("第三方安装器" to "导出后交由外部安装器"),
                        )
                        options.forEach { (mode, info) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        if (mode == InstallerMode.THIRD_PARTY) {
                                            onLoadInstallerCandidates()
                                            activeSheet = MineSheet.THIRD_PARTY_PICKER
                                        } else {
                                            onSetInstallerMode(mode)
                                            activeSheet = MineSheet.NONE
                                        }
                                    }
                                    .padding(vertical = 10.dp, horizontal = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(info.first, style = MaterialTheme.typography.bodyLarge)
                                    Text(info.second, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (settingsState.installerMode == mode) {
                                    Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.primary)
                                } else if (mode == InstallerMode.THIRD_PARTY) {
                                    Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("每次安装前弹窗确认安装器", style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    text = "开启后点击下载安装时可临时选择安装方式（仅作用于本应用）",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = settingsState.confirmInstallerOnInstall,
                                onCheckedChange = onSetConfirmInstallerOnInstall,
                            )
                        }
                    }

                    MineSheet.THIRD_PARTY_PICKER -> {
                        Text("选择本机第三方安装器", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "请选择用于接管安装 APK 的应用（共检测到 ${installerCandidates.size} 个）",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (installerCandidates.isEmpty()) {
                            Text(
                                text = "未检测到其他可处理 APK 的第三方安装器，请先安装如 InstallerX / MT 管理器等应用，或先授予读取应用列表权限。",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            installerCandidates.forEach { cand ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            onSelectThirdPartyInstaller(cand)
                                            activeSheet = MineSheet.NONE
                                        }
                                        .padding(vertical = 10.dp, horizontal = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(cand.label, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(cand.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    if (settingsState.installerMode == InstallerMode.THIRD_PARTY &&
                                        settingsState.thirdPartyInstallerPackage == cand.packageName
                                    ) {
                                        Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }

                    MineSheet.GITHUB -> {
                        Text("GitHub 账号授权", style = MaterialTheme.typography.titleLarge)
                        if (githubToken.loggedIn) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "已登录 @${githubToken.login.ifBlank { "GitHub" }}",
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = githubLogin.quota?.let { "当前 API 剩余额度：${it.first} / ${it.second}" }
                                            ?: "API 限额已提升至 5000 次/小时",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        onLogoutGithub()
                                        activeSheet = MineSheet.NONE
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                ) {
                                    Text("退出登录", maxLines = 1, softWrap = false)
                                }
                            }
                        } else if (githubLogin.deviceStart != null) {
                            val start = githubLogin.deviceStart
                            Text(
                                text = "复制下方 8 位设备码并在浏览器完成授权（已等待 ${githubLogin.waitingSeconds}s）：",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = start.userCode,
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(16.dp),
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText("GitHub Code", start.userCode))
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(start.verifyUrl)).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        runCatching { context.startActivity(intent) }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Rounded.OpenInNew, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("复制并去授权", maxLines = 1, softWrap = false)
                                }
                                OutlinedButton(onClick = onCancelGithubLogin, shape = RoundedCornerShape(14.dp)) {
                                    Text("取消", maxLines = 1, softWrap = false)
                                }
                            }
                        } else {
                            Text(
                                text = githubLogin.error ?: "登录 GitHub 后可将 API 限额从 60 次/小时提升至 5000 次/小时，畅享开源榜单与全部历史 Release。",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (githubLogin.error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Button(
                                onClick = onStartGithubLogin,
                                enabled = !githubLogin.isStarting,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                if (githubLogin.isStarting) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                                    Spacer(Modifier.width(8.dp))
                                }
                                Text(if (githubLogin.isStarting) "获取设备码中…" else "使用 GitHub 设备码登录", maxLines = 1)
                            }
                        }
                    }

                    MineSheet.APPEARANCE -> {
                        Text("外观与主题", style = MaterialTheme.typography.titleLarge)
                        val modes = listOf(ThemeMode.SYSTEM to "跟随系统", ThemeMode.LIGHT to "浅色", ThemeMode.DARK to "深色")
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            modes.forEachIndexed { i, (mode, label) ->
                                SegmentedButton(
                                    selected = settingsState.themeMode == mode,
                                    onClick = { onSetThemeMode(mode) },
                                    shape = SegmentedButtonDefaults.itemShape(i, modes.size),
                                ) {
                                    Text(label, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("AMOLED 纯黑背景", style = MaterialTheme.typography.bodyLarge)
                                Text("深色模式下启用纯黑画布", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = settingsState.amoledBlack, onCheckedChange = onSetAmoledBlack)
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("液态玻璃质感（AndroidLiquidGlass）", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "Android 13+ 支持完整 AGSL 透镜折射；低版本自动平滑降级",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                LiquidGlassQuality.entries.forEachIndexed { idx, quality ->
                                    SegmentedButton(
                                        selected = settingsState.liquidGlassQuality == quality,
                                        onClick = { onSetLiquidGlassQuality(quality) },
                                        shape = SegmentedButtonDefaults.itemShape(idx, LiquidGlassQuality.entries.size),
                                    ) {
                                        Text(quality.label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }

                    MineSheet.DOWNLOAD_PREFS -> {
                        Text("自动更新与下载策略", style = MaterialTheme.typography.titleLarge)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("后台定期自动检查更新", style = MaterialTheme.typography.bodyLarge)
                                Text("每 12 小时在后台扫描新版本并联动更新", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = settingsState.autoUpdateEnabled, onCheckedChange = onSetAutoUpdateEnabled)
                        }
                        Text(
                            "后台任务只检查并发送通知；下载与安装由你打开应用后确认（Android 12+ 不再从后台直接启动下载服务）。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("仅在 Wi-Fi 下自动检查与下载", style = MaterialTheme.typography.bodyLarge)
                                Text("开启后移动数据下不会消耗流量进行后台检查或下载", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = settingsState.autoUpdateWifiOnly, onCheckedChange = onSetAutoUpdateWifiOnly)
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("同时下载任务数（推荐 2，更稳定防断流）", style = MaterialTheme.typography.bodyMedium)
                            val counts = listOf(1, 2, 3)
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                counts.forEachIndexed { idx, count ->
                                    SegmentedButton(
                                        selected = settingsState.downloadConcurrency == count,
                                        onClick = { onSetDownloadConcurrency(count) },
                                        shape = SegmentedButtonDefaults.itemShape(idx, counts.size),
                                    ) {
                                        Text("${count} 个", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("本地差分增量合成", style = MaterialTheme.typography.bodyLarge)
                                Text("可用时仅下载补丁包并在本机合成完整 APK", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = settingsState.deltaUpdateEnabled, onCheckedChange = onSetDeltaUpdate)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("安装完成后自动删除安装包", style = MaterialTheme.typography.bodyLarge)
                                Text("安装成功后自动清理本地 APK 缓存以节省手机存储空间", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = settingsState.deleteAfterInstall, onCheckedChange = onSetDeleteAfterInstall)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("保留 APK 到系统下载目录", style = MaterialTheme.typography.bodyLarge)
                                Text("安装完成后在 Download 目录保留副本", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = settingsState.saveToDownloads, onCheckedChange = onSetSaveToDownloads)
                        }
                    }

                    MineSheet.BACKUP -> {
                        var importDraft by remember { mutableStateOf("") }
                        Text("配置备份与还原", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "当前备份包含忽略列表、发布源/频道、收藏等已支持配置；不包含主题、安装器、代理、翻译密钥、GitHub 令牌和搜索/更新源选择。导出内容会复制到剪贴板。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = {
                                scope.launch {
                                    val exported = onExportBackup()
                                    if (exported.isNotBlank()) {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("LCStore Backup", exported))
                                        onShowMessage("已复制配置备份 JSON 到剪贴板")
                                    } else {
                                        onShowMessage("当前没有可导出的配置")
                                    }
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("导出配置并复制到剪贴板")
                        }
                        OutlinedTextField(
                            value = importDraft,
                            onValueChange = { importDraft = it },
                            label = { Text("粘贴备份 JSON") },
                            minLines = 3,
                            maxLines = 5,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedButton(
                            onClick = {
                                if (importDraft.isNotBlank()) {
                                    onRestoreBackup(importDraft)
                                    activeSheet = MineSheet.NONE
                                }
                            },
                            enabled = importDraft.isNotBlank(),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("立即还原配置")
                        }
                    }

                    MineSheet.NONE -> Unit
                }
            }
        }
    }
}

@Composable
private fun CompactStatAction(
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(value, style = MaterialTheme.typography.headlineSmall, color = accent, fontWeight = FontWeight.ExtraBold)
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun CompactRowItem(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    trailingValue: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconTint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (trailingValue.isNotBlank()) {
            Text(
                text = trailingValue,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun RowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 62.dp, end = 16.dp),
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
    )
}
