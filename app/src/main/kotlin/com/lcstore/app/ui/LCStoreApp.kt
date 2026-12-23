package com.lcstore.app.ui

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.lcstore.app.domain.model.market.MarketAppInfo
import com.lcstore.app.ui.components.FloatingGlassNavDock
import com.lcstore.app.ui.components.NavTabItem
import com.lcstore.app.ui.screens.AppDetailScreen
import com.lcstore.app.ui.screens.DiscoverScreen
import com.lcstore.app.ui.screens.HubScreen
import com.lcstore.app.ui.screens.OpenSourceScreen
import com.lcstore.app.ui.screens.SearchScreen
import com.lcstore.app.ui.screens.SettingsScreen
import com.lcstore.app.ui.theme.LCStoreTheme
import com.lcstore.app.ui.viewmodel.LCStoreViewModel
import org.koin.androidx.compose.koinViewModel

private object Routes {
    const val DISCOVER = "discover"
    const val SEARCH = "search"
    const val OPEN_SOURCE = "open_source"
    const val HUB = "hub"
    const val DETAIL = "detail"
    const val SETTINGS = "settings"
}

@Composable
fun LCStoreApp(
    viewModel: LCStoreViewModel = koinViewModel(),
) {
    val discoverState by viewModel.discover.collectAsStateWithLifecycle()
    val searchState by viewModel.search.collectAsStateWithLifecycle()
    val openSourceState by viewModel.openSource.collectAsStateWithLifecycle()
    val hubState by viewModel.hub.collectAsStateWithLifecycle()
    val detailState by viewModel.detail.collectAsStateWithLifecycle()
    val settingsState by viewModel.settings.collectAsStateWithLifecycle()
    val downloadStates by viewModel.downloadStates.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: Routes.DISCOVER
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(toastMessage) {
        val msg = toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeToast()
    }

    val topLevelRoutes = setOf(Routes.DISCOVER, Routes.SEARCH, Routes.OPEN_SOURCE, Routes.HUB)
    val navTabs = listOf(
        NavTabItem(Routes.DISCOVER, "发现", Icons.Rounded.AutoAwesome),
        NavTabItem(Routes.SEARCH, "搜索", Icons.Rounded.Search),
        NavTabItem(Routes.OPEN_SOURCE, "开源", Icons.Rounded.Code),
        NavTabItem(
            Routes.HUB,
            "管理",
            Icons.Rounded.GridView,
            badgeCount = hubState.updates.size + downloadStates.size,
        ),
    )

    fun navigateTop(route: String) {
        if (currentRoute == route) return
        navController.navigate(route) {
            popUpTo(Routes.DISCOVER) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openDetail(app: MarketAppInfo) {
        viewModel.openAppDetail(app)
        navController.navigate(Routes.DETAIL)
    }

    LCStoreTheme(
        themeMode = settingsState.themeMode,
        amoledBlack = settingsState.amoledBlack,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = Routes.DISCOVER,
                enterTransition = { fadeIn() },
                exitTransition = { fadeOut() },
            ) {
                composable(Routes.DISCOVER) {
                    DiscoverScreen(
                        state = discoverState,
                        updateCount = hubState.updates.size,
                        favoriteCount = favorites.size,
                        onSelectSource = viewModel::selectDiscoverSource,
                        onRefresh = viewModel::refreshDiscover,
                        onOpenSearch = { navigateTop(Routes.SEARCH) },
                        onOpenOpenSource = { navigateTop(Routes.OPEN_SOURCE) },
                        onOpenHub = { navigateTop(Routes.HUB) },
                        onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                        onOpenAppDetail = ::openDetail,
                        onDownloadApp = { viewModel.startDownload(it) },
                    )
                }

                composable(Routes.SEARCH) {
                    SearchScreen(
                        state = searchState,
                        onQueryChange = viewModel::updateSearchQuery,
                        onSearch = viewModel::performSearch,
                        onToggleSource = viewModel::toggleSearchSource,
                        onToggleFilterAds = viewModel::toggleFilterAds,
                        onClearHistory = viewModel::clearSearchHistory,
                        onOpenAppDetail = ::openDetail,
                        onDownloadApp = { viewModel.startDownload(it) },
                    )
                }

                composable(Routes.OPEN_SOURCE) {
                    OpenSourceScreen(
                        state = openSourceState,
                        onSelectSource = viewModel::selectOpenSource,
                        onToggleGithubSort = viewModel::toggleGithubSort,
                        onRefresh = viewModel::refreshOpenSource,
                        onOpenGithubRepo = { entry ->
                            viewModel.openGithubRepoDetail(entry)
                            navController.navigate(Routes.DETAIL)
                        },
                        onOpenAppDetail = ::openDetail,
                        onDownloadApp = { viewModel.startDownload(it) },
                    )
                }

                composable(Routes.HUB) {
                    HubScreen(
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
                        onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                    )
                }

                composable(Routes.DETAIL) {
                    val pkg = detailState.app?.packageName.orEmpty()
                    AppDetailScreen(
                        state = detailState,
                        downloadState = downloadStates[pkg],
                        onBack = { navController.popBackStack() },
                        onToggleFavorite = viewModel::toggleFavorite,
                        onDownload = { viewModel.startDownload(it) },
                        onInstallDownloaded = viewModel::installDownloaded,
                        onLaunchApp = viewModel::launchInstalledApp,
                        onLoadHistory = viewModel::loadHistoricalVersions,
                        onDownloadHistory = viewModel::downloadHistoricalVersion,
                        onLoadComments = viewModel::loadComments,
                        onTranslateIntro = viewModel::translateIntroduction,
                    )
                }

                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        state = settingsState,
                        onBack = { navController.popBackStack() },
                        onSetThemeMode = viewModel::setThemeMode,
                        onSetAmoledBlack = viewModel::setAmoledBlack,
                        onSetInstallerMode = viewModel::setInstallerMode,
                        onSetSaveToDownloads = viewModel::setSaveToDownloads,
                        onSetDeltaUpdate = viewModel::setDeltaUpdateEnabled,
                    )
                }
            }

            // Floating Glass Bottom Navigation Dock on Top-Level Screens
            if (currentRoute in topLevelRoutes) {
                FloatingGlassNavDock(
                    items = navTabs,
                    selectedRoute = currentRoute,
                    onSelect = ::navigateTop,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = if (currentRoute in topLevelRoutes) 92.dp else 20.dp),
            )
        }
    }
}
