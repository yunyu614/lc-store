package com.lcstore.app.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lcstore.app.domain.model.install.InstallUserAction
import com.lcstore.app.domain.model.market.MarketAppInfo
import com.lcstore.app.ui.components.FloatingLiquidGlassDock
import com.lcstore.app.ui.components.NavTabItem
import com.lcstore.app.ui.screens.AboutScreen
import com.lcstore.app.ui.screens.AppDetailScreen
import com.lcstore.app.ui.screens.DiscoverScreen
import com.lcstore.app.ui.screens.HubScreen
import com.lcstore.app.ui.screens.OpenSourceScreen
import com.lcstore.app.ui.screens.SearchScreen
import com.lcstore.app.ui.screens.SettingsScreen
import com.lcstore.app.ui.theme.LCStoreTheme
import com.lcstore.app.ui.viewmodel.LCStoreViewModel
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import org.koin.androidx.compose.koinViewModel

private object Routes {
    const val DISCOVER = "discover"
    const val OPEN_SOURCE = "open_source"
    const val MINE = "mine"
}

private enum class OverlayPage {
    SEARCH,
    DETAIL,
    SETTINGS,
    ABOUT,
}

@Composable
fun LCStoreApp(
    viewModel: LCStoreViewModel = koinViewModel(),
) {
    val context = LocalContext.current
    val discoverState by viewModel.discover.collectAsStateWithLifecycle()
    val searchState by viewModel.search.collectAsStateWithLifecycle()
    val openSourceState by viewModel.openSource.collectAsStateWithLifecycle()
    val hubState by viewModel.hub.collectAsStateWithLifecycle()
    val detailState by viewModel.detail.collectAsStateWithLifecycle()
    val settingsState by viewModel.settings.collectAsStateWithLifecycle()
    val downloadStates by viewModel.downloadStates.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val repoPendingAction by viewModel.pendingUserAction.collectAsStateWithLifecycle()
    val localPendingAction by viewModel.localPermissionPrompt.collectAsStateWithLifecycle()

    val activePermissionAction = localPendingAction ?: repoPendingAction

    var selectedTab by rememberSaveable { mutableStateOf(Routes.DISCOVER) }
    val overlayStack = remember { mutableStateListOf<OverlayPage>() }
    val snackbarHostState = remember { SnackbarHostState() }
    val hazeState = rememberHazeState()

    LaunchedEffect(toastMessage) {
        val msg = toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeToast()
    }

    BackHandler(enabled = overlayStack.isNotEmpty()) {
        overlayStack.removeAt(overlayStack.lastIndex)
    }

    fun popOverlay() {
        if (overlayStack.isNotEmpty()) overlayStack.removeAt(overlayStack.lastIndex)
    }

    fun openDetail(app: MarketAppInfo) {
        viewModel.openAppDetail(app)
        overlayStack.add(OverlayPage.DETAIL)
    }

    fun openUnknownSourcesSettings() {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}"),
            )
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS)
        }.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    val navTabs = listOf(
        NavTabItem(Routes.DISCOVER, "发现", Icons.Rounded.AutoAwesome),
        NavTabItem(Routes.OPEN_SOURCE, "开源", Icons.Rounded.Code),
        NavTabItem(
            Routes.MINE,
            "我的",
            Icons.Rounded.Person,
            badgeCount = hubState.updates.size + downloadStates.size,
        ),
    )

    LCStoreTheme(
        themeMode = settingsState.themeMode,
        amoledBlack = settingsState.amoledBlack,
    ) {
        val currentOverlay = overlayStack.lastOrNull()

        Box(modifier = Modifier.fillMaxSize()) {
            // Main Content Layer (acts as live blur source for the floating glass dock)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(state = hazeState),
            ) {
                when (currentOverlay) {
                    OverlayPage.SEARCH -> {
                        SearchScreen(
                            state = searchState,
                            onBack = ::popOverlay,
                            onQueryChange = viewModel::updateSearchQuery,
                            onSearch = viewModel::performSearch,
                            onToggleSource = viewModel::toggleSearchSource,
                            onToggleFilterAds = viewModel::toggleFilterAds,
                            onClearHistory = viewModel::clearSearchHistory,
                            onOpenAppDetail = ::openDetail,
                            onDownloadApp = { viewModel.startDownload(it) },
                        )
                    }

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
                            onLoadHistory = viewModel::loadHistoricalVersions,
                            onDownloadHistory = viewModel::downloadHistoricalVersion,
                            onLoadComments = viewModel::loadComments,
                            onTranslateIntro = viewModel::translateIntroduction,
                            onToggleShowOriginal = viewModel::toggleShowOriginalText,
                        )
                    }

                    OverlayPage.SETTINGS -> {
                        SettingsScreen(
                            state = settingsState,
                            onBack = ::popOverlay,
                            onOpenAbout = { overlayStack.add(OverlayPage.ABOUT) },
                            onSetThemeMode = viewModel::setThemeMode,
                            onSetAmoledBlack = viewModel::setAmoledBlack,
                            onSetAutoTranslate = viewModel::setAutoTranslateEnabled,
                            onSetInstallerMode = viewModel::setInstallerMode,
                            onSetSaveToDownloads = viewModel::setSaveToDownloads,
                            onSetDeltaUpdate = viewModel::setDeltaUpdateEnabled,
                        )
                    }

                    OverlayPage.ABOUT -> {
                        AboutScreen(onBack = ::popOverlay)
                    }

                    null -> {
                        when (selectedTab) {
                            Routes.DISCOVER -> DiscoverScreen(
                                state = discoverState,
                                onSelectSource = viewModel::selectDiscoverSource,
                                onRefresh = viewModel::refreshDiscover,
                                onOpenSettings = { overlayStack.add(OverlayPage.SETTINGS) },
                                onOpenAppDetail = ::openDetail,
                                onDownloadApp = { viewModel.startDownload(it) },
                            )

                            Routes.OPEN_SOURCE -> OpenSourceScreen(
                                state = openSourceState,
                                onSelectSource = viewModel::selectOpenSource,
                                onToggleGithubSort = viewModel::toggleGithubSort,
                                onRefresh = viewModel::refreshOpenSource,
                                onLoadMore = viewModel::loadMoreOpenSource,
                                onOpenGithubRepo = { entry ->
                                    viewModel.openGithubRepoDetail(entry)
                                    overlayStack.add(OverlayPage.DETAIL)
                                },
                                onOpenAppDetail = ::openDetail,
                                onDownloadApp = { viewModel.startDownload(it) },
                            )

                            Routes.MINE -> HubScreen(
                                state = hubState,
                                downloads = downloadStates,
                                favorites = favorites,
                                onCheckUpdates = viewModel::checkUpdates,
                                onUpdateAll = viewModel::updateAllApps,
                                onToggleUpdateSource = viewModel::toggleUpdateSource,
                                onDownloadUpdate = { viewModel.startDownload(it, isUpdate = true) },
                                onInstallDownloaded = viewModel::installDownloaded,
                                onCancelDownload = viewModel::cancelDownload,
                                onClearDownload = viewModel::clearDownload,
                                onOpenAppDetail = ::openDetail,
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
                                onOpenSettings = { overlayStack.add(OverlayPage.SETTINGS) },
                                onOpenAbout = { overlayStack.add(OverlayPage.ABOUT) },
                            )
                        }
                    }
                }
            }

            // Real Frosted Glass Split Floating Bottom Dock (iOS 26 Liquid Glass Style)
            if (currentOverlay == null) {
                FloatingLiquidGlassDock(
                    items = navTabs,
                    selectedRoute = selectedTab,
                    hazeState = hazeState,
                    searchIcon = Icons.Rounded.Search,
                    onSelect = { selectedTab = it },
                    onOpenSearch = { overlayStack.add(OverlayPage.SEARCH) },
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = if (currentOverlay == null) 94.dp else 20.dp),
            )
        }

        // Native Chinese Permission & Install Error Dialog
        when (val action = activePermissionAction) {
            InstallUserAction.GrantUnknownSourcesPermission -> {
                AlertDialog(
                    onDismissRequest = { viewModel.consumePendingUserAction() },
                    title = { Text("需要授予「安装未知应用」权限") },
                    text = {
                        Text("LC Store 需要获得系统「安装未知应用」权限后，才能为您安装下载的 APK 与开源模块。请点击下方按钮前往系统设置开启，开启后返回即可继续安装。")
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                viewModel.consumePendingUserAction()
                                openUnknownSourcesSettings()
                            },
                        ) {
                            Text("前往系统设置开启")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { viewModel.consumePendingUserAction() }) {
                            Text("暂不开启")
                        }
                    },
                )
            }

            is InstallUserAction.InstallationFailed -> {
                val localizedMsg = if (action.message.contains("install unknown apps", ignoreCase = true)) {
                    "尚未开启「安装未知应用」权限，请先前往系统设置授予 LC Store 安装权限。"
                } else {
                    action.message.ifBlank { "安装过程中发生未知错误，请稍后重试。" }
                }
                AlertDialog(
                    onDismissRequest = { viewModel.consumePendingUserAction() },
                    title = { Text("安装未完成") },
                    text = { Text(localizedMsg) },
                    confirmButton = {
                        if (action.message.contains("install unknown apps", ignoreCase = true)) {
                            Button(
                                onClick = {
                                    viewModel.consumePendingUserAction()
                                    openUnknownSourcesSettings()
                                },
                            ) {
                                Text("前往授权")
                            }
                        } else {
                            Button(onClick = { viewModel.consumePendingUserAction() }) {
                                Text("知道了")
                            }
                        }
                    },
                    dismissButton = {
                        if (action.message.contains("install unknown apps", ignoreCase = true)) {
                            TextButton(onClick = { viewModel.consumePendingUserAction() }) {
                                Text("取消")
                            }
                        }
                    },
                )
            }

            null -> Unit
        }
    }
}
