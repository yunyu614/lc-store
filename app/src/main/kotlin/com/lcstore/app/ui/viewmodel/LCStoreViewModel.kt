package com.lcstore.app.ui.viewmodel

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lcstore.app.domain.model.download.DownloadState
import com.lcstore.app.domain.model.installed.InstalledPackage
import com.lcstore.app.domain.model.installer.InstallerMode
import com.lcstore.app.domain.model.market.AppCategory
import com.lcstore.app.domain.model.market.AppComment
import com.lcstore.app.domain.model.market.AppDetail
import com.lcstore.app.domain.model.market.AppSource
import com.lcstore.app.domain.model.market.GithubRankingEntry
import com.lcstore.app.domain.model.market.HistoricalVersion
import com.lcstore.app.domain.model.market.MarketAppInfo
import com.lcstore.app.domain.model.today.TodayFeaturedItem
import com.lcstore.app.domain.repository.DownloadRepository
import com.lcstore.app.domain.repository.FavoriteApp
import com.lcstore.app.domain.repository.FavoritesRepository
import com.lcstore.app.domain.repository.InstalledPackagesRepository
import com.lcstore.app.domain.repository.InstallerPreferencesRepository
import com.lcstore.app.domain.repository.MarketSourceRepository
import com.lcstore.app.domain.repository.SearchHistoryRepository
import com.lcstore.app.domain.repository.TranslationRepository
import com.lcstore.app.domain.repository.TranslationSettings
import com.lcstore.app.ui.model.SourceCatalog
import com.lcstore.app.ui.theme.ThemeMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Aggregated search result grouping identical packageName across multiple app markets. */
data class AggregatedSearchResult(
    val primary: MarketAppInfo,
    val variants: List<MarketAppInfo>,
)

data class DiscoverUiState(
    val activeFeedSource: AppSource = AppSource.XIAOMI,
    val items: List<TodayFeaturedItem> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
)

data class SearchUiState(
    val query: String = "",
    val selectedSources: Set<AppSource> = SourceCatalog.defaultMultiSearch,
    val results: List<AggregatedSearchResult> = emptyList(),
    val history: List<String> = emptyList(),
    val filterAds: Boolean = true,
    val isSearching: Boolean = false,
    val sourceErrors: Map<AppSource, String> = emptyMap(),
)

data class OpenSourceUiState(
    val activeSource: AppSource = AppSource.GITHUB,
    val githubRecentlyUpdated: Boolean = false,
    val githubEntries: List<GithubRankingEntry> = emptyList(),
    val apps: List<MarketAppInfo> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
)

data class HubUiState(
    val updateSources: Set<AppSource> = setOf(AppSource.XIAOMI, AppSource.WANDOUJIA, AppSource.FDROID),
    val updates: List<MarketAppInfo> = emptyList(),
    val isCheckingUpdates: Boolean = false,
    val updateError: String? = null,
    val installedApps: List<InstalledPackage> = emptyList(),
    val isLoadingInstalled: Boolean = false,
)

data class DetailUiState(
    val app: MarketAppInfo? = null,
    val detail: AppDetail? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    val historicalVersions: List<HistoricalVersion> = emptyList(),
    val isLoadingHistory: Boolean = false,
    val comments: List<AppComment> = emptyList(),
    val isLoadingComments: Boolean = false,
    val translatedIntro: String? = null,
    val isTranslating: Boolean = false,
    val isFavorite: Boolean = false,
)

data class SettingsUiState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val amoledBlack: Boolean = false,
    val installerMode: InstallerMode = InstallerMode.STANDARD,
    val saveToDownloads: Boolean = false,
    val deltaUpdateEnabled: Boolean = true,
)

class LCStoreViewModel(
    private val context: Context,
    private val marketSource: MarketSourceRepository,
    private val downloads: DownloadRepository,
    private val favoritesRepo: FavoritesRepository,
    private val installedRepo: InstalledPackagesRepository,
    private val searchHistoryRepo: SearchHistoryRepository,
    private val installerPrefs: InstallerPreferencesRepository,
    private val translationRepo: TranslationRepository,
) : ViewModel() {

    private val _discover = MutableStateFlow(DiscoverUiState())
    val discover: StateFlow<DiscoverUiState> = _discover.asStateFlow()

    private val _search = MutableStateFlow(SearchUiState())
    val search: StateFlow<SearchUiState> = _search.asStateFlow()

    private val _openSource = MutableStateFlow(OpenSourceUiState())
    val openSource: StateFlow<OpenSourceUiState> = _openSource.asStateFlow()

    private val _hub = MutableStateFlow(HubUiState())
    val hub: StateFlow<HubUiState> = _hub.asStateFlow()

    private val _detail = MutableStateFlow(DetailUiState())
    val detail: StateFlow<DetailUiState> = _detail.asStateFlow()

    private val _settings = MutableStateFlow(SettingsUiState())
    val settings: StateFlow<SettingsUiState> = _settings.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    val downloadStates: StateFlow<Map<String, DownloadState>> = downloads.states

    val favorites: StateFlow<List<FavoriteApp>> = favoritesRepo.favorites
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var searchJob: Job? = null
    private var openSourceJob: Job? = null
    private var detailJob: Job? = null
    private var updateJob: Job? = null

    init {
        loadDiscoverFeed(AppSource.XIAOMI)
        loadSearchHistory()
        loadOpenSource(AppSource.GITHUB)
        loadSettings()
        loadInstalledApps()
        loadCachedUpdates()
    }

    fun consumeToast() {
        _toastMessage.value = null
    }

    private fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    // ─── DISCOVER ──────────────────────────────────────────────────────────────

    fun selectDiscoverSource(source: AppSource) {
        if (_discover.value.activeFeedSource == source && _discover.value.items.isNotEmpty()) return
        loadDiscoverFeed(source)
    }

    fun refreshDiscover() {
        loadDiscoverFeed(_discover.value.activeFeedSource)
    }

    private fun loadDiscoverFeed(source: AppSource) {
        viewModelScope.launch {
            _discover.update { it.copy(activeFeedSource = source, isLoading = true, error = null) }
            runCatching {
                marketSource.goldMiFeed(source, page = 0, pageSize = 12)
            }.onSuccess { page ->
                _discover.update { it.copy(items = page.items, isLoading = false, error = null) }
            }.onFailure { err ->
                if (err is CancellationException) throw err
                _discover.update { it.copy(isLoading = false, error = err.message ?: "加载推荐流失败") }
            }
        }
    }

    // ─── MULTI-SOURCE AGGREGATED SEARCH ────────────────────────────────────────

    private fun loadSearchHistory() {
        viewModelScope.launch {
            runCatching { searchHistoryRepo.load() }
                .onSuccess { list -> _search.update { it.copy(history = list) } }
        }
    }

    fun updateSearchQuery(query: String) {
        _search.update { it.copy(query = query) }
    }

    fun toggleSearchSource(source: AppSource) {
        _search.update { state ->
            val next = state.selectedSources.toMutableSet()
            if (source in next && next.size > 1) {
                next.remove(source)
            } else {
                next.add(source)
            }
            state.copy(selectedSources = next)
        }
        if (_search.value.query.isNotBlank()) {
            performSearch(_search.value.query)
        }
    }

    fun setSearchSources(sources: Set<AppSource>) {
        if (sources.isEmpty()) return
        _search.update { it.copy(selectedSources = sources) }
        if (_search.value.query.isNotBlank()) {
            performSearch(_search.value.query)
        }
    }

    fun toggleFilterAds() {
        _search.update { it.copy(filterAds = !it.filterAds) }
    }

    fun clearSearchHistory() {
        viewModelScope.launch {
            runCatching { searchHistoryRepo.clear() }
            _search.update { it.copy(history = emptyList()) }
        }
    }

    fun performSearch(rawQuery: String = _search.value.query) {
        val query = rawQuery.trim()
        if (query.isBlank()) return
        _search.update { it.copy(query = query, isSearching = true, sourceErrors = emptyMap()) }

        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            runCatching {
                searchHistoryRepo.add(query)
                _search.update { it.copy(history = searchHistoryRepo.load()) }
            }

            val sources = _search.value.selectedSources.toList()
            val errors = mutableMapOf<AppSource, String>()
            val rawApps = coroutineScope {
                sources.map { source ->
                    async {
                        runCatching {
                            marketSource.search(source, query, page = 0).items
                        }.onFailure { err ->
                            if (err is CancellationException) throw err
                            synchronized(errors) {
                                errors[source] = err.message ?: "搜索失败"
                            }
                        }.getOrDefault(emptyList())
                    }
                }.awaitAll().flatten()
            }

            val filtered = if (_search.value.filterAds) {
                rawApps.filterNot { it.isAd }
            } else {
                rawApps
            }

            // Group by packageName (preserving best-matched order)
            val grouped = linkedMapOf<String, MutableList<MarketAppInfo>>()
            for (app in filtered) {
                val key = app.packageName.ifBlank { "${app.source.token}:${app.appId}" }.lowercase()
                grouped.getOrPut(key) { mutableListOf() }.add(app)
            }

            val aggregated = grouped.values.map { variants ->
                val deduped = variants.distinctBy { it.source }
                val primary = deduped.maxByOrNull {
                    (if (it.icon.isNotBlank()) 10 else 0) + (if (it.apkSize > 0) 5 else 0)
                } ?: deduped.first()
                AggregatedSearchResult(primary = primary, variants = deduped)
            }

            _search.update {
                it.copy(
                    results = aggregated,
                    isSearching = false,
                    sourceErrors = errors,
                )
            }
        }
    }

    // ─── OPEN SOURCE LAB ───────────────────────────────────────────────────────

    fun selectOpenSource(source: AppSource) {
        if (_openSource.value.activeSource == source &&
            (_openSource.value.apps.isNotEmpty() || _openSource.value.githubEntries.isNotEmpty())
        ) return
        loadOpenSource(source, _openSource.value.githubRecentlyUpdated)
    }

    fun toggleGithubSort(recentlyUpdated: Boolean) {
        loadOpenSource(AppSource.GITHUB, recentlyUpdated)
    }

    fun refreshOpenSource() {
        loadOpenSource(_openSource.value.activeSource, _openSource.value.githubRecentlyUpdated, refresh = true)
    }

    private fun loadOpenSource(
        source: AppSource,
        recentlyUpdated: Boolean = false,
        refresh: Boolean = false,
    ) {
        openSourceJob?.cancel()
        openSourceJob = viewModelScope.launch {
            _openSource.update {
                it.copy(
                    activeSource = source,
                    githubRecentlyUpdated = recentlyUpdated,
                    isLoading = true,
                    error = null,
                )
            }
            runCatching {
                when (source) {
                    AppSource.GITHUB -> {
                        val page = marketSource.githubRanking(
                            category = AppCategory.APPS,
                            page = 0,
                            recentlyUpdated = recentlyUpdated,
                            minStars = 100,
                            refresh = refresh,
                        )
                        _openSource.update {
                            it.copy(githubEntries = page.items, apps = emptyList(), isLoading = false)
                        }
                    }
                    AppSource.CODEBERG, AppSource.GITEE -> {
                        val page = marketSource.search(source, "android", page = 0)
                        _openSource.update {
                            it.copy(apps = page.items, githubEntries = emptyList(), isLoading = false)
                        }
                    }
                    else -> {
                        val page = marketSource.search(source, "a", page = 0)
                        _openSource.update {
                            it.copy(apps = page.items, githubEntries = emptyList(), isLoading = false)
                        }
                    }
                }
            }.onFailure { err ->
                if (err is CancellationException) throw err
                _openSource.update { it.copy(isLoading = false, error = err.message ?: "加载开源列表失败") }
            }
        }
    }

    // ─── HUB: UPDATES, DOWNLOADS, INSTALLED ────────────────────────────────────

    private fun loadCachedUpdates() {
        viewModelScope.launch {
            runCatching { marketSource.loadReconciledCachedUpdates() }
                .onSuccess { list -> _hub.update { it.copy(updates = list) } }
        }
    }

    fun loadInstalledApps() {
        viewModelScope.launch {
            _hub.update { it.copy(isLoadingInstalled = true) }
            runCatching { installedRepo.installed() }
                .onSuccess { list ->
                    val sorted = list.filterNot { it.isSystemApp }.sortedBy { it.packageName }
                    _hub.update { it.copy(installedApps = sorted, isLoadingInstalled = false) }
                }
                .onFailure {
                    _hub.update { it.copy(isLoadingInstalled = false) }
                }
        }
    }

    fun checkUpdates() {
        updateJob?.cancel()
        updateJob = viewModelScope.launch {
            _hub.update { it.copy(isCheckingUpdates = true, updateError = null) }
            val merged = linkedMapOf<String, MarketAppInfo>()
            val sources = _hub.value.updateSources.toList()
            var firstError: String? = null
            for (source in sources) {
                runCatching {
                    marketSource.checkUpdatesFlow(source).collect { batch ->
                        for (item in batch) {
                            val existing = merged[item.packageName]
                            if (existing == null || item.versionCode > existing.versionCode) {
                                merged[item.packageName] = item
                            }
                        }
                        _hub.update { it.copy(updates = merged.values.toList()) }
                    }
                }.onFailure { err ->
                    if (err is CancellationException) throw err
                    if (firstError == null) firstError = err.message
                }
            }
            _hub.update {
                it.copy(
                    isCheckingUpdates = false,
                    updateError = if (merged.isEmpty()) firstError else null,
                )
            }
            if (merged.isEmpty() && firstError == null) {
                showToast("所有应用均已是最新版本")
            }
        }
    }

    fun toggleUpdateSource(source: AppSource) {
        _hub.update { state ->
            val next = state.updateSources.toMutableSet()
            if (source in next && next.size > 1) next.remove(source) else next.add(source)
            state.copy(updateSources = next)
        }
    }

    fun updateAllApps() {
        val list = _hub.value.updates
        if (list.isEmpty()) return
        list.forEach { startDownload(it, isUpdate = true) }
        showToast("已加入 ${list.size} 个更新任务到下载队列")
    }

    // ─── APP DETAIL ────────────────────────────────────────────────────────────

    fun openAppDetail(app: MarketAppInfo) {
        detailJob?.cancel()
        _detail.value = DetailUiState(
            app = app,
            isLoading = true,
            isFavorite = favorites.value.any { it.packageName == app.packageName && it.source == app.source },
        )
        detailJob = viewModelScope.launch {
            // Try cache first for instant paint
            runCatching {
                marketSource.cachedAppDetail(app.source, app.appId, app.packageName)
            }.getOrNull()?.let { cached ->
                _detail.update { it.copy(detail = cached) }
            }

            runCatching {
                marketSource.appDetail(app.source, app.appId, app.packageName)
            }.onSuccess { detail ->
                _detail.update { it.copy(app = detail.app, detail = detail, isLoading = false, error = null) }
            }.onFailure { err ->
                if (err is CancellationException) throw err
                _detail.update { it.copy(isLoading = false, error = err.message ?: "加载应用详情失败") }
            }
        }
    }

    fun openGithubRepoDetail(entry: GithubRankingEntry) {
        val placeholder = MarketAppInfo(
            appId = entry.repository.hashCode().toLong().and(Long.MAX_VALUE).coerceAtLeast(1L),
            packageName = "",
            displayName = entry.name,
            publisherName = entry.repository.substringBefore('/'),
            versionName = "Release",
            versionCode = 0L,
            icon = entry.iconUrl,
            apkSize = 0L,
            ratingScore = 0.0,
            openLink = entry.repoUrl,
            source = AppSource.GITHUB,
        )
        openAppDetail(placeholder)
    }

    fun loadHistoricalVersions(source: AppSource? = null) {
        val app = _detail.value.app ?: return
        val targetSource = source ?: if (app.source.capabilities.supportsHistoricalVersions) {
            app.source
        } else {
            AppSource.WANDOUJIA
        }
        viewModelScope.launch {
            _detail.update { it.copy(isLoadingHistory = true) }
            runCatching {
                marketSource.historicalVersions(targetSource, app.appId, app.packageName, offset = 0)
            }.onSuccess { page ->
                _detail.update { it.copy(historicalVersions = page.items, isLoadingHistory = false) }
            }.onFailure { err ->
                if (err is CancellationException) throw err
                _detail.update { it.copy(isLoadingHistory = false) }
                showToast("该来源暂未收录历史版本")
            }
        }
    }

    fun loadComments(source: AppSource? = null) {
        val app = _detail.value.app ?: return
        val targetSource = source ?: if (app.source.capabilities.supportsComments) app.source else AppSource.XIAOMI
        viewModelScope.launch {
            _detail.update { it.copy(isLoadingComments = true) }
            runCatching {
                marketSource.appComments(targetSource, app)
            }.onSuccess { res ->
                _detail.update { it.copy(comments = res.items, isLoadingComments = false) }
            }.onFailure { err ->
                if (err is CancellationException) throw err
                _detail.update { it.copy(isLoadingComments = false) }
            }
        }
    }

    fun translateIntroduction() {
        val intro = _detail.value.detail?.introduction?.takeIf { it.isNotBlank() } ?: return
        viewModelScope.launch {
            _detail.update { it.copy(isTranslating = true) }
            runCatching {
                val settings = runCatching { translationRepo.settings.first() }.getOrDefault(TranslationSettings())
                translationRepo.translate(intro, "zh-CN", settings)
            }.onSuccess { translated ->
                _detail.update { it.copy(translatedIntro = translated, isTranslating = false) }
            }.onFailure { err ->
                if (err is CancellationException) throw err
                _detail.update { it.copy(isTranslating = false) }
                showToast("翻译失败：${err.message ?: "请检查网络"}")
            }
        }
    }

    fun toggleFavorite() {
        val app = _detail.value.app ?: return
        viewModelScope.launch {
            val fav = FavoriteApp(
                appId = app.appId,
                packageName = app.packageName,
                displayName = app.displayName,
                icon = app.icon,
                source = app.source,
                openLink = app.openLink,
                addedAt = System.currentTimeMillis(),
            )
            val nowFav = favoritesRepo.toggle(fav)
            _detail.update { it.copy(isFavorite = nowFav) }
            showToast(if (nowFav) "已加入收藏夹" else "已移出收藏夹")
        }
    }

    // ─── DOWNLOAD & INSTALL ────────────────────────────────────────────────────

    fun startDownload(app: MarketAppInfo, isUpdate: Boolean = false) {
        viewModelScope.launch {
            runCatching {
                if (isUpdate) {
                    marketSource.downloadUpdateMeta(app.source, app)
                } else {
                    marketSource.downloadMeta(app.source, app)
                }
            }.onSuccess { meta ->
                downloads.start(meta, installAfterDownload = true)
                showToast("开始下载 ${app.displayName}")
            }.onFailure { err ->
                if (err is CancellationException) throw err
                showToast("获取下载链接失败：${err.message ?: "请稍后重试"}")
            }
        }
    }

    fun downloadHistoricalVersion(source: AppSource, version: HistoricalVersion) {
        viewModelScope.launch {
            runCatching {
                marketSource.historicalDownloadMeta(source, version)
            }.onSuccess { meta ->
                downloads.start(meta, installAfterDownload = true)
                showToast("开始下载历史版本 v${version.versionName}")
            }.onFailure { err ->
                if (err is CancellationException) throw err
                showToast("获取历史版本链接失败：${err.message ?: "暂不可用"}")
            }
        }
    }

    fun installDownloaded(packageName: String) {
        downloads.install(packageName)
    }

    fun cancelDownload(packageName: String) {
        downloads.cancel(packageName)
    }

    fun clearDownload(packageName: String) {
        downloads.clear(packageName)
    }

    fun launchInstalledApp(packageName: String) {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName)
        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(intent) }
        } else {
            showToast("未找到可启动的主入口")
        }
    }

    // ─── SETTINGS ──────────────────────────────────────────────────────────────

    private fun loadSettings() {
        viewModelScope.launch {
            val mode = runCatching { installerPrefs.mode() }.getOrDefault(InstallerMode.STANDARD)
            val save = runCatching { installerPrefs.saveToDownloads() }.getOrDefault(false)
            val delta = runCatching { installerPrefs.deltaUpdateEnabled() }.getOrDefault(true)
            _settings.update {
                it.copy(
                    installerMode = mode,
                    saveToDownloads = save,
                    deltaUpdateEnabled = delta,
                )
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        _settings.update { it.copy(themeMode = mode) }
    }

    fun setAmoledBlack(enabled: Boolean) {
        _settings.update { it.copy(amoledBlack = enabled) }
    }

    fun setInstallerMode(mode: InstallerMode) {
        viewModelScope.launch {
            runCatching { installerPrefs.setMode(mode) }
            _settings.update { it.copy(installerMode = mode) }
            showToast("安装器已切换为 ${mode.name}")
        }
    }

    fun setSaveToDownloads(enabled: Boolean) {
        viewModelScope.launch {
            runCatching { installerPrefs.setSaveToDownloads(enabled) }
            _settings.update { it.copy(saveToDownloads = enabled) }
        }
    }

    fun setDeltaUpdateEnabled(enabled: Boolean) {
        viewModelScope.launch {
            runCatching { installerPrefs.setDeltaUpdateEnabled(enabled) }
            _settings.update { it.copy(deltaUpdateEnabled = enabled) }
        }
    }
}
