package com.lcstore.app.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.draw.clip
import com.lcstore.app.domain.model.installer.InstallerMode
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.lcstore.app.domain.model.download.DownloadPhase
import com.lcstore.app.domain.model.install.InstallUserAction
import com.lcstore.app.domain.model.market.MarketAppInfo
import com.lcstore.app.ui.components.FormatUtils
import com.lcstore.app.ui.components.NavTabItem
import com.lcstore.app.ui.liquid.LiquidGlassDock
import com.lcstore.app.ui.liquid.LiquidMiniDownloadBar
import com.lcstore.app.ui.liquid.LiquidToastPill
import com.lcstore.app.ui.liquid.LocalLiquidBackdrop
import com.lcstore.app.ui.liquid.LocalLiquidQuality
import com.lcstore.app.ui.screens.AboutScreen
import com.lcstore.app.ui.screens.AppDetailScreen
import com.lcstore.app.ui.screens.CategoryScreen
import com.lcstore.app.ui.screens.ChannelsAndNetworkScreen
import com.lcstore.app.ui.screens.DiscoverScreen
import com.lcstore.app.ui.screens.DownloadsSubScreen
import com.lcstore.app.ui.screens.FavoritesSubScreen
import com.lcstore.app.ui.screens.InstalledAppsSubScreen
import com.lcstore.app.ui.screens.MineScreen
import com.lcstore.app.ui.screens.OnboardingScreen
import com.lcstore.app.ui.screens.OpenSourceScreen
import com.lcstore.app.ui.screens.UpdatesSubScreen
import com.lcstore.app.ui.theme.LCStoreTheme
import com.lcstore.app.ui.viewmodel.LCStoreViewModel
import org.koin.androidx.compose.koinViewModel

private object Routes {
    const val DISCOVER = "discover"
    const val CATEGORY = "category"
    const val OPEN_SOURCE = "open_source"
    const val MINE = "mine"
}

private enum class OverlayPage {
    DETAIL,
    UPDATES,
    DOWNLOADS,
    FAVORITES,
    INSTALLED,
    CHANNELS_NETWORK,
    ABOUT,
}

@Composable
fun LCStoreApp(
    deepLinkPackage: String? = null,
    onConsumeDeepLink: () -> Unit = {},
    viewModel: LCStoreViewModel = koinViewModel(),
) {
    val context = LocalContext.current
    val discoverState by viewModel.discover.collectAsStateWithLifecycle()
    val categoryState by viewModel.category.collectAsStateWithLifecycle()
    val searchState by viewModel.search.collectAsStateWithLifecycle()
    val openSourceState by viewModel.openSource.collectAsStateWithLifecycle()
    val mineState by viewModel.mine.collectAsStateWithLifecycle()
    val detailState by viewModel.detail.collectAsStateWithLifecycle()
    val settingsState by viewModel.settings.collectAsStateWithLifecycle()
    val githubToken by viewModel.githubTokenState.collectAsStateWithLifecycle()
    val githubLogin by viewModel.githubLogin.collectAsStateWithLifecycle()
    val downloadStates by viewModel.downloadStates.collectAsStateWithLifecycle()
    val pendingMeteredDownloads by viewModel.pendingMeteredDownloads.collectAsStateWithLifecycle()
    val showInstallerConfirmDialog by viewModel.showInstallerConfirmDialog.collectAsStateWithLifecycle()
    val savedPackages by viewModel.savedPackages.collectAsStateWithLifecycle()
    val downloadHistory by viewModel.downloadHistory.collectAsStateWithLifecycle()
    val onceIgnores by viewModel.onceIgnores.collectAsStateWithLifecycle()
    val permanentIgnores by viewModel.permanentIgnores.collectAsStateWithLifecycle()
    val installerCandidates by viewModel.installerCandidates.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val selfUpdate by viewModel.selfUpdate.collectAsStateWithLifecycle()
    val repoPendingAction by viewModel.pendingUserAction.collectAsStateWithLifecycle()
    val installerAlert by viewModel.installerAlert.collectAsStateWithLifecycle()
    val channelHealth by viewModel.channelHealth.collectAsStateWithLifecycle()
    val isProbingChannels by viewModel.isProbingChannels.collectAsStateWithLifecycle()
    val proxySettings by viewModel.proxySettings.collectAsStateWithLifecycle()
    val featureSettings by viewModel.featureSettings.collectAsStateWithLifecycle()
    val diagnosticLogState by viewModel.diagnosticLogState.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableStateOf(Routes.DISCOVER) }
    val overlayStack = remember { mutableStateListOf<OverlayPage>() }
    val snackbarHostState = remember { SnackbarHostState() }
    val uiScope = rememberCoroutineScope()
    val backdrop = rememberLayerBackdrop()

    LaunchedEffect(selectedTab) {
        when (selectedTab) {
            Routes.CATEGORY -> viewModel.ensureCategoryLoaded()
            Routes.OPEN_SOURCE -> viewModel.ensureOpenSourceLoaded()
        }
    }

    LaunchedEffect(toastMessage) {
        val msg = toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeToast()
    }

    LaunchedEffect(deepLinkPackage) {
        val pkg = deepLinkPackage ?: return@LaunchedEffect
        viewModel.openAppDetail(
            MarketAppInfo(
                appId = 0L,
                packageName = pkg,
                displayName = pkg.substringAfterLast('.'),
                publisherName = "",
                versionName = "",
                versionCode = 0L,
                icon = "",
                apkSize = 0L,
                ratingScore = 0.0,
                source = com.lcstore.app.domain.model.market.AppSource.WANDOUJIA,
            ),
        )
        overlayStack.add(OverlayPage.DETAIL)
        onConsumeDeepLink()
    }

    fun popOverlay() {
        if (overlayStack.isNotEmpty()) {
            val popped = overlayStack.removeAt(overlayStack.lastIndex)
            if (popped == OverlayPage.DETAIL) {
                viewModel.popAppDetail()
            }
        }
    }

    BackHandler(enabled = overlayStack.isNotEmpty() || (selectedTab == Routes.DISCOVER && searchState.isSearchActive)) {
        if (overlayStack.isNotEmpty()) {
            popOverlay()
        } else if (selectedTab == Routes.DISCOVER && searchState.isSearchActive) {
            viewModel.setSearchActive(false)
        }
    }

    fun openDetail(app: MarketAppInfo) {
        viewModel.openAppDetail(app)
        overlayStack.add(OverlayPage.DETAIL)
    }

    fun openUnknownSourcesSettings() {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS)
        }.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    // 4-tab Icon-Only Liquid Glass Bottom Dock (推荐 / 分类 / 开源 / 我的)
    val navTabs = listOf(
        NavTabItem(Routes.DISCOVER, "推荐", Icons.Outlined.AutoAwesome, Icons.Rounded.AutoAwesome),
        NavTabItem(Routes.CATEGORY, "分类", Icons.Outlined.Category, Icons.Rounded.Category),
        NavTabItem(Routes.OPEN_SOURCE, "开源", Icons.Outlined.Code, Icons.Rounded.Code),
        NavTabItem(
            Routes.MINE,
            "我的",
            Icons.Outlined.Person,
            Icons.Rounded.Person,
            badgeCount = mineState.updates.size + downloadStates.size,
        ),
    )

    LCStoreTheme(
        themeMode = settingsState.themeMode,
        amoledBlack = settingsState.amoledBlack,
    ) {
        if (!settingsState.eulaAccepted) {
            OnboardingScreen(onAccepted = viewModel::acceptEula)
            return@LCStoreTheme
        }

        val currentOverlay = overlayStack.lastOrNull()
        val showBottomDock = currentOverlay == null && !(selectedTab == Routes.DISCOVER && searchState.isSearchActive)
        val activeDownloads = remember(downloadStates) {
            downloadStates.values.filter {
                it.phase in setOf(
                    DownloadPhase.QUEUED,
                    DownloadPhase.DOWNLOADING,
                    DownloadPhase.FINALIZING,
                    DownloadPhase.INSTALLING,
                )
            }
        }

        CompositionLocalProvider(
            LocalLiquidBackdrop provides null,
            LocalLiquidQuality provides settingsState.liquidGlassQuality,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .layerBackdrop(backdrop),
                ) {
                AnimatedContent(
                    targetState = currentOverlay,
                    transitionSpec = {
                        if (targetState != null) {
                            (slideInHorizontally(tween(240)) { it / 4 } + fadeIn(tween(220))) togetherWith
                                (fadeOut(tween(180)))
                        } else {
                            (fadeIn(tween(200))) togetherWith
                                (slideOutHorizontally(tween(220)) { it / 4 } + fadeOut(tween(180)))
                        }
                    },
                    label = "overlayTransition",
                ) { overlay ->
                    when (overlay) {
                        OverlayPage.DETAIL -> {
                            val pkg = detailState.app?.packageName.orEmpty()
                            AppDetailScreen(
                                state = detailState,
                                downloadState = downloadStates[pkg],
                                onBack = ::popOverlay,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onDownload = { viewModel.startDownload(it) },
                                onInstallDownloaded = viewModel::installDownloaded,
                                onLaunchApp = viewModel::launchInstalledApp,
                                onSwitchSource = { alt -> viewModel.openAppDetail(alt, replaceCurrent = true) },
                                onLoadHistory = viewModel::loadHistoricalVersions,
                                onDownloadHistory = viewModel::downloadHistoricalVersion,
                                onDownloadGithubRelease = viewModel::downloadGithubRelease,
                                onLoadComments = viewModel::loadComments,
                                onTranslateIntro = viewModel::translateIntroduction,
                                onToggleShowOriginal = viewModel::toggleShowOriginalText,
                            )
                        }

                        OverlayPage.UPDATES -> UpdatesSubScreen(
                            state = mineState,
                            downloads = downloadStates,
                            onceIgnores = onceIgnores,
                            permanentIgnores = permanentIgnores,
                            onBack = ::popOverlay,
                            onCheckUpdates = { viewModel.checkUpdates(silent = false) },
                            onUpdateAll = viewModel::updateAllApps,
                            onToggleUpdateSource = viewModel::toggleUpdateSource,
                            onDownloadUpdate = { viewModel.startDownload(it, isUpdate = true) },
                            onInstallDownloaded = viewModel::installDownloaded,
                            onIgnoreOnce = viewModel::ignoreUpdateOnce,
                            onIgnorePermanently = viewModel::ignoreUpdatePermanently,
                            onRestoreOnce = viewModel::restoreOnceIgnore,
                            onRestorePermanent = viewModel::restorePermanentIgnore,
                            onOpenAppDetail = ::openDetail,
                        )

                        OverlayPage.DOWNLOADS -> DownloadsSubScreen(
                            downloads = downloadStates,
                            savedPackages = savedPackages,
                            downloadHistory = downloadHistory,
                            deleteAfterInstall = settingsState.deleteAfterInstall,
                            onSetDeleteAfterInstall = viewModel::setDeleteAfterInstall,
                            onBack = ::popOverlay,
                            onRefreshSaved = viewModel::refreshSavedPackages,
                            onInstallDownloaded = viewModel::installDownloaded,
                            onRetryDownload = viewModel::retryDownload,
                            onCancelDownload = viewModel::cancelDownload,
                            onClearDownload = viewModel::clearDownload,
                            onInstallSaved = viewModel::installSavedPackage,
                            onDeleteSaved = viewModel::deleteSavedPackage,
                            onDeleteAllSaved = viewModel::deleteAllSavedPackages,
                            onOpenHistoryEntry = { entry ->
                                openDetail(
                                    MarketAppInfo(
                                        appId = entry.appId,
                                        packageName = entry.packageName,
                                        displayName = entry.displayName,
                                        publisherName = "",
                                        versionName = entry.versionName,
                                        versionCode = entry.versionCode,
                                        icon = entry.icon,
                                        apkSize = 0L,
                                        ratingScore = 0.0,
                                        source = entry.source ?: com.lcstore.app.domain.model.market.AppSource.WANDOUJIA,
                                    ),
                                )
                            },
                            onClearHistory = viewModel::clearDownloadHistory,
                        )

                        OverlayPage.FAVORITES -> FavoritesSubScreen(
                            favorites = favorites,
                            onBack = ::popOverlay,
                            onOpenFavorite = { fav ->
                                openDetail(
                                    MarketAppInfo(
                                        appId = fav.appId,
                                        packageName = fav.packageName,
                                        displayName = fav.displayName,
                                        publisherName = "",
                                        versionName = "",
                                        versionCode = 0L,
                                        icon = fav.icon,
                                        apkSize = 0L,
                                        ratingScore = 0.0,
                                        openLink = fav.openLink,
                                        source = fav.source,
                                    ),
                                )
                            },
                            onRemoveFavorite = viewModel::removeFavorite,
                        )

                        OverlayPage.INSTALLED -> InstalledAppsSubScreen(
                            state = mineState,
                            onBack = ::popOverlay,
                            onOpenAppDetail = ::openDetail,
                            onExportJson = viewModel::exportAppsToJson,
                            onParseImportJson = viewModel::parseImportedAppsJson,
                            onBatchDownloadImported = viewModel::batchDownloadImportedApps,
                            onShowMessage = { msg ->
                                uiScope.launch { snackbarHostState.showSnackbar(msg) }
                            },
                        )

                        OverlayPage.CHANNELS_NETWORK -> ChannelsAndNetworkScreen(
                            healthStates = channelHealth,
                            isProbing = isProbingChannels,
                            proxySettings = proxySettings,
                            featureSettings = featureSettings,
                            diagnosticLogState = diagnosticLogState,
                            selectedSearchSources = searchState.selectedSources,
                            onBack = ::popOverlay,
                            onProbeAll = viewModel::probeAllChannels,
                            onProbeSingle = viewModel::probeChannel,
                            onResetAllCircuits = viewModel::resetAllChannelCircuits,
                            onToggleSearchSource = viewModel::toggleSearchSource,
                            onSaveProxy = viewModel::saveProxySettings,
                            onApplyOverseasPreset = viewModel::applyOverseasProxyPreset,
                            onSetFdroidMirror = viewModel::setFdroidMirror,
                            onSetGithubMirror = viewModel::setGithubReleaseMirror,
                            onSetDiagnosticLogEnabled = viewModel::setDiagnosticLogEnabled,
                            onClearDiagnosticLogs = viewModel::clearDiagnosticLogs,
                        )

                        OverlayPage.ABOUT -> AboutScreen(onBack = ::popOverlay)

                        null -> {
                            AnimatedContent(
                                targetState = selectedTab,
                                transitionSpec = {
                                    (fadeIn(tween(180)) + scaleIn(tween(180), initialScale = 0.985f)) togetherWith
                                        fadeOut(tween(140))
                                },
                                label = "tabTransition",
                            ) { tab ->
                                when (tab) {
                                    Routes.DISCOVER -> DiscoverScreen(
                                        state = discoverState,
                                        searchState = searchState,
                                        proxyEnabled = proxySettings.enabled,
                                        onOpenChannelsNetwork = { overlayStack.add(OverlayPage.CHANNELS_NETWORK) },
                                        onSelectSource = viewModel::selectDiscoverSource,
                                        onRefresh = viewModel::refreshDiscover,
                                        onLoadMore = viewModel::loadMoreDiscover,
                                        onSearchActiveChange = viewModel::setSearchActive,
                                        onQueryChange = viewModel::updateSearchQuery,
                                        onSearch = viewModel::performSearch,
                                        onToggleSearchSource = viewModel::toggleSearchSource,
                                        onToggleFilterAds = viewModel::toggleFilterAds,
                                        onClearHistory = viewModel::clearSearchHistory,
                                        onOpenAppDetail = ::openDetail,
                                        onDownloadApp = { viewModel.startDownload(it) },
                                    )

                                    Routes.CATEGORY -> CategoryScreen(
                                        state = categoryState,
                                        onSelectSource = viewModel::selectCategorySource,
                                        onSelectCategory = viewModel::selectCategoryType,
                                        onSelectAppSub = viewModel::selectAppSubCategory,
                                        onSelectGameSub = viewModel::selectGameSubCategory,
                                        onSelectOption = viewModel::selectCategoryOption,
                                        onRefresh = viewModel::loadCategoryApps,
                                        onLoadMore = viewModel::loadMoreCategoryApps,
                                        onOpenAppDetail = ::openDetail,
                                        onDownloadApp = { viewModel.startDownload(it) },
                                    )

                                    Routes.OPEN_SOURCE -> OpenSourceScreen(
                                        state = openSourceState,
                                        isGithubLoggedIn = githubToken.loggedIn,
                                        onSelectSource = viewModel::selectOpenSource,
                                        onToggleGithubSort = viewModel::toggleGithubSort,
                                        onRefresh = viewModel::refreshOpenSource,
                                        onLoadMore = viewModel::loadMoreOpenSource,
                                        onOpenGithubLogin = {
                                            selectedTab = Routes.MINE
                                            viewModel.startGithubDeviceLogin()
                                        },
                                        onOpenGithubRepo = { entry ->
                                            viewModel.openGithubRepoDetail(entry)
                                            overlayStack.add(OverlayPage.DETAIL)
                                        },
                                        onOpenAppDetail = ::openDetail,
                                        onDownloadApp = { viewModel.startDownload(it) },
                                    )

                                    Routes.MINE -> MineScreen(
                                        mineState = mineState,
                                        settingsState = settingsState,
                                        downloads = downloadStates,
                                        savedPackagesCount = savedPackages.size,
                                        installerCandidates = installerCandidates,
                                        favorites = favorites,
                                        githubToken = githubToken,
                                        githubLogin = githubLogin,
                                        onOpenUpdates = {
                                            viewModel.loadInstalledApps()
                                            overlayStack.add(OverlayPage.UPDATES)
                                        },
                                        onOpenDownloads = {
                                            viewModel.refreshSavedPackages()
                                            overlayStack.add(OverlayPage.DOWNLOADS)
                                        },
                                        onOpenFavorites = { overlayStack.add(OverlayPage.FAVORITES) },
                                        onOpenInstalled = {
                                            viewModel.loadInstalledApps()
                                            overlayStack.add(OverlayPage.INSTALLED)
                                        },
                                        onOpenChannelsNetwork = { overlayStack.add(OverlayPage.CHANNELS_NETWORK) },
                                        onOpenAbout = { overlayStack.add(OverlayPage.ABOUT) },
                                        proxySettings = proxySettings,
                                        channelHealth = channelHealth,
                                        onSetLiquidGlassQuality = viewModel::setLiquidGlassQuality,
                                        onExportBackup = viewModel::exportSettingsBackup,
                                        onRestoreBackup = viewModel::restoreSettingsBackup,
                                        onShowMessage = { msg ->
                                            uiScope.launch { snackbarHostState.showSnackbar(msg) }
                                        },
                                        onStartGithubLogin = viewModel::startGithubDeviceLogin,
                                        onCancelGithubLogin = viewModel::cancelGithubDeviceLogin,
                                        onLogoutGithub = viewModel::logoutGithub,
                                        onSetThemeMode = viewModel::setThemeMode,
                                        onSetAmoledBlack = viewModel::setAmoledBlack,
                                        onSetAutoTranslate = viewModel::setAutoTranslateEnabled,
                                        onSetInstallerMode = viewModel::setInstallerMode,
                                        onLoadInstallerCandidates = viewModel::loadInstallerCandidates,
                                        onSelectThirdPartyInstaller = viewModel::selectThirdPartyInstaller,
                                        onSetConfirmInstallerOnInstall = viewModel::setConfirmInstallerOnInstall,
                                        onSetAutoUpdateEnabled = viewModel::setAutoUpdateEnabled,
                                        onSetAutoDownloadUpdates = viewModel::setAutoDownloadUpdates,
                                        onSetAutoUpdateWifiOnly = viewModel::setAutoUpdateWifiOnly,
                                        onSetDownloadConcurrency = viewModel::setDownloadConcurrency,
                                        onSetDeleteAfterInstall = viewModel::setDeleteAfterInstall,
                                        onSetSaveToDownloads = viewModel::setSaveToDownloads,
                                        onSetDeltaUpdate = viewModel::setDeltaUpdateEnabled,
                                    )
                                }
                            }
                        }
                    }
                }
            }

                if (showBottomDock && activeDownloads.isNotEmpty()) {
                    LiquidMiniDownloadBar(
                        activeDownloads = activeDownloads,
                        onClick = {
                            viewModel.refreshSavedPackages()
                            overlayStack.add(OverlayPage.DOWNLOADS)
                        },
                        backdrop = backdrop,
                        quality = settingsState.liquidGlassQuality,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 90.dp),
                    )
                }

                if (showBottomDock) {
                    LiquidGlassDock(
                        items = navTabs,
                        selectedRoute = selectedTab,
                        onSelect = { selectedTab = it },
                        onOpenSearch = {
                            selectedTab = Routes.DISCOVER
                            viewModel.setSearchActive(true)
                        },
                        backdrop = backdrop,
                        quality = settingsState.liquidGlassQuality,
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                }

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(
                            bottom = when {
                                showBottomDock && activeDownloads.isNotEmpty() -> 158.dp
                                showBottomDock -> 98.dp
                                else -> 28.dp
                            },
                        ),
                ) { data ->
                    LiquidToastPill(
                        message = data.visuals.message,
                        backdrop = backdrop,
                        quality = settingsState.liquidGlassQuality,
                    )
                }
            }
        }

        // Silent-check LC Store Self-Update Dialog (only shown when a newer GitHub Release exists)
        selfUpdate?.let { update ->
            AlertDialog(
                onDismissRequest = { viewModel.dismissSelfUpdate() },
                title = { Text("发现 LC Store 新版本 ${update.tagName}") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (update.apkSize > 0L) {
                            Text(
                                text = "安装包大小：${FormatUtils.formatSize(update.apkSize)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Text(
                            text = update.releaseNotes.ifBlank { "包含体验优化与稳定性修复，推荐立即更新。" }.take(600),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                confirmButton = {
                    Button(onClick = { viewModel.startSelfUpdate() }) {
                        Text("立即更新")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.dismissSelfUpdate() }) {
                        Text("稍后再说")
                    }
                },
            )
        }

        // Per-Install Installer Confirmation Dialog (scoped strictly to LC Store!)
        if (showInstallerConfirmDialog) {
            var chosenMode by remember(settingsState.installerMode) { mutableStateOf(settingsState.installerMode) }
            var rememberChoice by remember { mutableStateOf(false) }
            val modes = listOf(
                InstallerMode.STANDARD to "系统标准安装",
                InstallerMode.SHIZUKU to "Shizuku 免 Root 静默安装",
                InstallerMode.DHIZUKU to "Dhizuku 静默安装",
                InstallerMode.ROOT to "Root 静默安装",
                InstallerMode.THIRD_PARTY to "第三方安装器${settingsState.thirdPartyInstallerLabel.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()}",
            )
            AlertDialog(
                onDismissRequest = { viewModel.dismissInstallerConfirmDialog() },
                title = { Text("确认本次安装方式") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        modes.forEach { (mode, label) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { chosenMode = mode }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(selected = chosenMode == mode, onClick = { chosenMode = mode })
                                Text(label, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { rememberChoice = !rememberChoice }
                                .padding(top = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = rememberChoice, onCheckedChange = { rememberChoice = it })
                            Text("记住选择，下次直接下载安装", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                },
                confirmButton = {
                    Button(onClick = { viewModel.confirmInstallerAndProceed(chosenMode, rememberChoice) }) {
                        Text("确认并下载")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.dismissInstallerConfirmDialog() }) {
                        Text("取消")
                    }
                },
            )
        }

        // Metered Cellular Network Download Confirmation Dialog (fixes silent stall on mobile data!)
        if (pendingMeteredDownloads.isNotEmpty()) {
            val count = pendingMeteredDownloads.size
            val totalSize = pendingMeteredDownloads.sumOf { it.meta.size }
            AlertDialog(
                onDismissRequest = { viewModel.dismissMeteredDownloads() },
                title = { Text("当前处于移动数据网络") },
                text = {
                    Text(
                        "即将使用移动流量下载 $count 个应用" +
                            (if (totalSize > 0) "（约 ${com.lcstore.app.ui.components.FormatUtils.formatSize(totalSize)}）" else "") +
                            "，是否继续下载？",
                    )
                },
                confirmButton = {
                    Button(onClick = { viewModel.confirmMeteredDownloads() }) {
                        Text("继续下载")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.dismissMeteredDownloads() }) {
                        Text("取消")
                    }
                },
            )
        }

        // Real Installer Permission / Environment Check Alert
        installerAlert?.let { alert ->
            AlertDialog(
                onDismissRequest = { viewModel.dismissInstallerAlert() },
                title = { Text(alert.title) },
                text = { Text(alert.message) },
                confirmButton = {
                    if (alert.actionType == "unknown_sources") {
                        Button(
                            onClick = {
                                viewModel.dismissInstallerAlert()
                                openUnknownSourcesSettings()
                            },
                        ) {
                            Text("前往系统设置开启")
                        }
                    } else {
                        Button(onClick = { viewModel.dismissInstallerAlert() }) {
                            Text("知道了")
                        }
                    }
                },
                dismissButton = {
                    if (alert.actionType == "unknown_sources") {
                        TextButton(onClick = { viewModel.dismissInstallerAlert() }) {
                            Text("取消")
                        }
                    }
                },
            )
        }

        when (val action = repoPendingAction) {
            InstallUserAction.GrantUnknownSourcesPermission -> {
                AlertDialog(
                    onDismissRequest = { viewModel.consumePendingUserAction() },
                    title = { Text("需要授予「安装未知应用」权限") },
                    text = { Text("请前往系统设置允许 LC Store 安装未知应用，授权后即可完成安装。") },
                    confirmButton = {
                        Button(
                            onClick = {
                                viewModel.consumePendingUserAction()
                                openUnknownSourcesSettings()
                            },
                        ) {
                            Text("前往授权")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { viewModel.consumePendingUserAction() }) {
                            Text("取消")
                        }
                    },
                )
            }
            is InstallUserAction.InstallationFailed -> {
                val raw = action.message
                val msg = when {
                    raw.contains("install unknown apps", true) ->
                        "尚未开启「安装未知应用」权限，请先前往系统设置授予 LC Store 安装权限。"
                    raw.contains("UPDATE_INCOMPATIBLE", true) || raw.contains("signature", true) ->
                        "安装包签名与本机已装版本冲突。如需切换渠道安装，请先卸载本机旧版后重试。"
                    raw.contains("VERSION_DOWNGRADE", true) || raw.contains("downgrade", true) ->
                        "系统禁止直接降级覆盖安装。如需回退历史旧版，请先卸载新版，或切换至 Shizuku/Root 安装器。"
                    raw.contains("INSUFFICIENT_STORAGE", true) ->
                        "设备存储空间不足，请清理空间或在「下载中心」删除已存安装包后重试。"
                    raw.contains("NO_MATCHING_ABIS", true) ->
                        "该安装包架构与当前设备不兼容，建议在详情页切换其他应用源下载。"
                    else -> raw.ifBlank { "安装失败，请稍后重试。" }
                }
                AlertDialog(
                    onDismissRequest = { viewModel.consumePendingUserAction() },
                    title = { Text("安装未完成") },
                    text = { Text(msg) },
                    confirmButton = {
                        Button(onClick = { viewModel.consumePendingUserAction() }) { Text("知道了") }
                    },
                )
            }
            null -> Unit
        }
    }
}
