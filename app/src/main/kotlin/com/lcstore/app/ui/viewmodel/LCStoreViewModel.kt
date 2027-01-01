package com.lcstore.app.ui.viewmodel

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lcstore.app.BuildConfig
import com.lcstore.app.domain.model.download.DownloadMeta
import com.lcstore.app.domain.model.download.DownloadPart
import com.lcstore.app.domain.model.download.DownloadPhase
import com.lcstore.app.domain.model.download.DownloadState
import com.lcstore.app.domain.model.install.InstallUserAction
import com.lcstore.app.domain.model.installed.InstalledPackage
import com.lcstore.app.domain.model.installer.InstallerCandidate
import com.lcstore.app.domain.model.installer.InstallerMode
import com.lcstore.app.domain.model.installer.SavedPackage
import com.lcstore.app.domain.model.market.AppCategory
import com.lcstore.app.domain.model.market.AppComment
import com.lcstore.app.domain.model.market.AppDetail
import com.lcstore.app.domain.model.market.AppSource
import com.lcstore.app.domain.model.market.AppSubCategory
import com.lcstore.app.domain.model.market.CategoryOption
import com.lcstore.app.domain.model.market.GameSubCategory
import com.lcstore.app.domain.model.market.GithubRankingEntry
import com.lcstore.app.domain.model.market.GithubRelease
import com.lcstore.app.domain.model.market.HistoricalVersion
import com.lcstore.app.domain.model.market.MarketAppInfo
import com.lcstore.app.domain.model.market.isReservation
import com.lcstore.app.domain.model.preference.FdroidMirror
import com.lcstore.app.domain.model.today.TodayFeaturedItem
import com.lcstore.app.domain.model.update.IgnoredUpdate
import com.lcstore.app.domain.model.update.UpdateHistoryEntry
import com.lcstore.app.domain.repository.AppUpdateRepository
import com.lcstore.app.domain.repository.ChannelHealthRepository
import com.lcstore.app.domain.repository.ChannelHealthStatus
import com.lcstore.app.domain.repository.DeviceLoginStart
import com.lcstore.app.domain.repository.DiagnosticLogRepository
import com.lcstore.app.domain.repository.DiagnosticLogState
import com.lcstore.app.domain.repository.DownloadRepository
import com.lcstore.app.domain.repository.FavoriteApp
import com.lcstore.app.domain.repository.FavoritesRepository
import com.lcstore.app.domain.repository.FeaturePreferences
import com.lcstore.app.domain.repository.FeaturePreferencesRepository
import com.lcstore.app.domain.repository.GithubRepository
import com.lcstore.app.domain.repository.InstalledPackagesRepository
import com.lcstore.app.domain.repository.InstallerDiscoveryRepository
import com.lcstore.app.domain.repository.InstallerPreferencesRepository
import com.lcstore.app.domain.repository.MarketSourceRepository
import com.lcstore.app.domain.repository.MeteredDownloadConfirmation
import com.lcstore.app.domain.repository.MeteredDownloadRequest
import com.lcstore.app.domain.repository.ReleaseTokenRepository
import com.lcstore.app.domain.repository.ReleaseTokenState
import com.lcstore.app.domain.repository.SavedPackageRepository
import com.lcstore.app.domain.repository.SearchHistoryRepository
import com.lcstore.app.domain.repository.SettingsBackupRepository
import com.lcstore.app.domain.repository.SourceProxyRepository
import com.lcstore.app.domain.repository.SourceProxySettings
import com.lcstore.app.domain.repository.TranslationRepository
import com.lcstore.app.domain.repository.TranslationSettings
import com.lcstore.app.domain.repository.UpdateHistoryRepository
import com.lcstore.app.domain.repository.UpdatePreferencesRepository
import com.lcstore.app.domain.repository.isValidGithubReleaseMirror
import com.lcstore.app.install.InstallerCheckResult
import com.lcstore.app.install.InstallerPermissionChecker
import com.lcstore.app.ui.liquid.LiquidGlassQuality
import com.lcstore.app.update.AutoUpdateScheduler
import com.lcstore.app.ui.model.SourceCatalog
import com.lcstore.app.ui.theme.ThemeMode
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AggregatedSearchResult(
    val primary: MarketAppInfo,
    val variants: List<MarketAppInfo>,
)

data class DiscoverUiState(
    val activeFeedSource: AppSource = AppSource.XIAOMI,
    val items: List<TodayFeaturedItem> = emptyList(),
    val currentPage: Int = 0,
    val hasMore: Boolean = true,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val error: String? = null,
)

data class CategoryUiState(
    val source: AppSource = AppSource.XIAOMI,
    val category: AppCategory = AppCategory.APPS,
    val appSubCategory: AppSubCategory = AppSubCategory.TOOLS,
    val gameSubCategory: GameSubCategory = GameSubCategory.ALL,
    val dynamicOptions: List<CategoryOption> = emptyList(),
    val selectedOptionId: String? = null,
    val apps: List<MarketAppInfo> = emptyList(),
    val currentPage: Int = 0,
    val hasMore: Boolean = true,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val error: String? = null,
)

data class SearchUiState(
    val query: String = "",
    val isSearchActive: Boolean = false,
    val selectedSources: Set<AppSource> = SourceCatalog.defaultMultiSearch,
    val results: List<AggregatedSearchResult> = emptyList(),
    val history: List<String> = emptyList(),
    val filterAds: Boolean = true,
    val isSearching: Boolean = false,
    val completedSources: Int = 0,
    val totalSources: Int = 0,
    val sourceErrors: Map<AppSource, String> = emptyMap(),
)

data class OpenSourceUiState(
    val activeSource: AppSource = AppSource.GITHUB,
    val githubRecentlyUpdated: Boolean = false,
    val githubEntries: List<GithubRankingEntry> = emptyList(),
    val apps: List<MarketAppInfo> = emptyList(),
    val currentPage: Int = 0,
    val hasMore: Boolean = true,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val error: String? = null,
    val isRateLimited: Boolean = false,
)

data class InstalledAppUiItem(
    val packageName: String,
    val appName: String,
    val versionName: String,
    val versionCode: Long,
    val isSystemApp: Boolean,
)

data class MineUiState(
    val updateSources: Set<AppSource> = setOf(AppSource.XIAOMI, AppSource.WANDOUJIA),
    val updates: List<MarketAppInfo> = emptyList(),
    val isCheckingUpdates: Boolean = false,
    val checkingLabel: String = "",
    val updateError: String? = null,
    val installedApps: List<InstalledAppUiItem> = emptyList(),
    val isLoadingInstalled: Boolean = false,
)

data class DetailUiState(
    val app: MarketAppInfo? = null,
    val detail: AppDetail? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    val historySource: AppSource = AppSource.WANDOUJIA,
    val historicalVersions: List<HistoricalVersion> = emptyList(),
    val githubReleases: List<GithubRelease> = emptyList(),
    val isLoadingHistory: Boolean = false,
    val historyError: String? = null,
    val comments: List<AppComment> = emptyList(),
    val isLoadingComments: Boolean = false,
    val alternatives: List<MarketAppInfo> = emptyList(),
    val isLoadingAlternatives: Boolean = false,
    val translatedIntro: String? = null,
    val translatedChangeLog: String? = null,
    val showOriginalText: Boolean = false,
    val isTranslating: Boolean = false,
    val isFavorite: Boolean = false,
)

data class GithubLoginUiState(
    val deviceStart: DeviceLoginStart? = null,
    val waitingSeconds: Int = 0,
    val isStarting: Boolean = false,
    val error: String? = null,
    val quota: Pair<Int, Int>? = null,
)

data class InstallerAlertState(
    val title: String,
    val message: String,
    val actionType: String = "none", // "unknown_sources", "shizuku", "none"
)

data class SelfUpdateInfo(
    val versionName: String,
    val versionCode: Long = 0L,
    val tagName: String,
    val releaseNotes: String,
    val downloadUrl: String,
    val apkSize: Long,
    val htmlUrl: String,
    val assetName: String = "",
    val sha256: String = "",
)

@Serializable
data class ExportedAppEntry(
    val packageName: String,
    val appName: String,
    val versionName: String = "",
)

data class SettingsUiState(
    val eulaAccepted: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val amoledBlack: Boolean = false,
    val liquidGlassQuality: LiquidGlassQuality = LiquidGlassQuality.ULTRA,
    val autoTranslateEnabled: Boolean = true,
    val autoUpdateEnabled: Boolean = false,
    val autoUpdateWifiOnly: Boolean = true,
    val downloadConcurrency: Int = 2,
    val confirmInstallerOnInstall: Boolean = false,
    val installerMode: InstallerMode = InstallerMode.STANDARD,
    val thirdPartyInstallerPackage: String = "",
    val thirdPartyInstallerLabel: String = "",
    val saveToDownloads: Boolean = false,
    val deleteAfterInstall: Boolean = true,
    val deltaUpdateEnabled: Boolean = true,
)

class LCStoreViewModel(
    private val context: Context,
    private val marketSource: MarketSourceRepository,
    private val githubRepo: GithubRepository,
    private val releaseTokenRepo: ReleaseTokenRepository,
    private val downloads: DownloadRepository,
    private val meteredConfirmation: MeteredDownloadConfirmation,
    private val featurePrefs: FeaturePreferencesRepository,
    private val savedPackageRepo: SavedPackageRepository,
    private val updateHistoryRepo: UpdateHistoryRepository,
    private val installerDiscoveryRepo: InstallerDiscoveryRepository,
    private val updatePrefs: UpdatePreferencesRepository,
    private val favoritesRepo: FavoritesRepository,
    private val installedRepo: InstalledPackagesRepository,
    private val searchHistoryRepo: SearchHistoryRepository,
    private val installerPrefs: InstallerPreferencesRepository,
    private val translationRepo: TranslationRepository,
    private val channelHealthRepo: ChannelHealthRepository,
    private val sourceProxyRepo: SourceProxyRepository,
    private val appUpdateRepo: AppUpdateRepository,
    private val diagnosticLogRepo: DiagnosticLogRepository,
    private val settingsBackupRepo: SettingsBackupRepository,
) : ViewModel() {

    private val uiPrefs = context.getSharedPreferences("lcstore_ui_prefs", Context.MODE_PRIVATE)

    private fun loadPersistedSources(key: String, fallback: Set<AppSource>): Set<AppSource> =
        uiPrefs.getString(key, null)
            ?.split(',')
            ?.mapNotNull { name -> runCatching { AppSource.valueOf(name) }.getOrNull() }
            ?.toSet()
            ?.takeIf { it.isNotEmpty() }
            ?: fallback

    private val _discover = MutableStateFlow(DiscoverUiState())
    val discover: StateFlow<DiscoverUiState> = _discover.asStateFlow()

    private val _category = MutableStateFlow(CategoryUiState())
    val category: StateFlow<CategoryUiState> = _category.asStateFlow()

    private val _search = MutableStateFlow(
        SearchUiState(selectedSources = loadPersistedSources("search_sources", SourceCatalog.defaultMultiSearch)),
    )
    val search: StateFlow<SearchUiState> = _search.asStateFlow()

    private val _openSource = MutableStateFlow(OpenSourceUiState())
    val openSource: StateFlow<OpenSourceUiState> = _openSource.asStateFlow()

    private val _mine = MutableStateFlow(
        MineUiState(updateSources = loadPersistedSources("update_sources", setOf(AppSource.XIAOMI, AppSource.WANDOUJIA))),
    )
    val mine: StateFlow<MineUiState> = _mine.asStateFlow()

    private val _detail = MutableStateFlow(DetailUiState())
    val detail: StateFlow<DetailUiState> = _detail.asStateFlow()

    private val _settings = MutableStateFlow(
        SettingsUiState(
            eulaAccepted = uiPrefs.getBoolean("eula_accepted", false),
            themeMode = runCatching {
                ThemeMode.valueOf(uiPrefs.getString("theme_mode", ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name)
            }.getOrDefault(ThemeMode.SYSTEM),
            amoledBlack = uiPrefs.getBoolean("amoled_black", false),
            liquidGlassQuality = runCatching {
                LiquidGlassQuality.valueOf(
                    uiPrefs.getString("liquid_glass_quality", LiquidGlassQuality.ULTRA.name) ?: LiquidGlassQuality.ULTRA.name,
                )
            }.getOrDefault(LiquidGlassQuality.ULTRA),
            autoTranslateEnabled = uiPrefs.getBoolean("auto_translate", true),
            autoUpdateEnabled = uiPrefs.getBoolean("auto_update_enabled", false),
            autoUpdateWifiOnly = uiPrefs.getBoolean("auto_update_wifi_only", true),
            downloadConcurrency = uiPrefs.getInt("download_concurrency", 2).coerceIn(1, 3),
            confirmInstallerOnInstall = uiPrefs.getBoolean("confirm_installer_on_install", false),
        ),
    )
    val settings: StateFlow<SettingsUiState> = _settings.asStateFlow()

    private val _showInstallerConfirmDialog = MutableStateFlow(false)
    val showInstallerConfirmDialog: StateFlow<Boolean> = _showInstallerConfirmDialog.asStateFlow()
    private var pendingAfterInstallerConfirm: (() -> Unit)? = null
    private val exportJson = Json { prettyPrint = true; ignoreUnknownKeys = true }

    private val _githubLogin = MutableStateFlow(GithubLoginUiState())
    val githubLogin: StateFlow<GithubLoginUiState> = _githubLogin.asStateFlow()

    private val _installerAlert = MutableStateFlow<InstallerAlertState?>(null)
    val installerAlert: StateFlow<InstallerAlertState?> = _installerAlert.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _selfUpdate = MutableStateFlow<SelfUpdateInfo?>(null)
    val selfUpdate: StateFlow<SelfUpdateInfo?> = _selfUpdate.asStateFlow()

    private val _savedPackages = MutableStateFlow<List<SavedPackage>>(emptyList())
    val savedPackages: StateFlow<List<SavedPackage>> = _savedPackages.asStateFlow()

    private val _installerCandidates = MutableStateFlow<List<InstallerCandidate>>(emptyList())
    val installerCandidates: StateFlow<List<InstallerCandidate>> = _installerCandidates.asStateFlow()

    val downloadStates: StateFlow<Map<String, DownloadState>> = downloads.states
    val pendingMeteredDownloads: StateFlow<List<MeteredDownloadRequest>> = meteredConfirmation.pendingDownloads
    val downloadHistory: StateFlow<List<UpdateHistoryEntry>> = updateHistoryRepo.entries
    val onceIgnores: StateFlow<List<IgnoredUpdate>> = updatePrefs.onceIgnores
    val permanentIgnores: StateFlow<List<IgnoredUpdate>> = updatePrefs.permanentIgnores
    val pendingUserAction: StateFlow<InstallUserAction?> = downloads.pendingUserAction
    val githubTokenState: StateFlow<ReleaseTokenState> = releaseTokenRepo.state
    val channelHealth: StateFlow<Map<AppSource, ChannelHealthStatus>> = channelHealthRepo.states
    val isProbingChannels: StateFlow<Boolean> = channelHealthRepo.isProbing
    val proxySettings: StateFlow<SourceProxySettings> = sourceProxyRepo.observe()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SourceProxySettings())
    val featureSettings: StateFlow<FeaturePreferences> = featurePrefs.settings
    val diagnosticLogState: StateFlow<DiagnosticLogState> = diagnosticLogRepo.state

    val favorites: StateFlow<List<FavoriteApp>> = favoritesRepo.favorites
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val detailHistoryStack = ArrayDeque<DetailUiState>()
    private var categoryInitialized = false
    private var openSourceInitialized = false
    private var searchJob: Job? = null
    private var openSourceJob: Job? = null
    private var categoryJob: Job? = null
    private var detailJob: Job? = null
    private var alternativesJob: Job? = null
    private var commentsJob: Job? = null
    private var historyJob: Job? = null
    private var translateJob: Job? = null
    private var detailRequestId: Long = 0L
    private var updateJob: Job? = null
    private var githubLoginJob: Job? = null

    init {
        loadDiscoverFeed(AppSource.XIAOMI)
        loadSearchHistory()
        loadSettings()
        loadCachedUpdates()
        refreshSavedPackages()
        loadInstallerCandidates()
        AutoUpdateScheduler.sync(context, _settings.value.autoUpdateEnabled, _settings.value.autoUpdateWifiOnly)
        if (_settings.value.eulaAccepted) {
            viewModelScope.launch {
                delay(2_200L)
                loadInstalledApps()
                refreshGithubQuota()
                checkUpdates(silent = true)
                checkSelfUpdate()
            }
        }

        // Keep Updates list, Download Center saved packages & installed apps in sync in real time!
        viewModelScope.launch {
            downloads.installedPackages.collect { installedPkg ->
                _mine.update { st ->
                    st.copy(updates = st.updates.filterNot { it.packageName == installedPkg })
                }
                refreshSavedPackages()
                loadInstalledApps()
            }
        }
        // 仅在下载进入终态或已保存包 ID 变化时刷新 MediaStore 列表，避免进度每变 1% 触发全量扫描
        viewModelScope.launch {
            downloads.states
                .map { states ->
                    states.values
                        .filter { it.savedPackageId != null || it.phase in setOf(DownloadPhase.DOWNLOADED, DownloadPhase.FAILED) }
                        .map { Triple(it.packageName, it.phase, it.savedPackageId) }
                        .toSet()
                }
                .distinctUntilChanged()
                .collect {
                    refreshSavedPackages()
                }
        }
    }

    fun refreshSavedPackages() {
        viewModelScope.launch {
            runCatching { savedPackageRepo.list() }
                .onSuccess { _savedPackages.value = it }
        }
    }

    fun installSavedPackage(id: String) {
        viewModelScope.launch {
            if (!verifyCurrentInstallerReady()) return@launch
            runCatching { savedPackageRepo.install(id) }
                .onFailure { showToast("拉起安装失败：${it.message ?: "请重试"}") }
        }
    }

    fun deleteSavedPackage(id: String) {
        viewModelScope.launch {
            runCatching { savedPackageRepo.delete(id) }
            refreshSavedPackages()
            showToast("已删除安装包")
        }
    }

    fun deleteAllSavedPackages() {
        viewModelScope.launch {
            val all = _savedPackages.value
            all.forEach { pkg -> runCatching { savedPackageRepo.delete(pkg.id) } }
            refreshSavedPackages()
            showToast("已清空全部已保存安装包")
        }
    }

    fun clearDownloadHistory() {
        viewModelScope.launch {
            runCatching { updateHistoryRepo.clear() }
            showToast("已清空下载与安装记录")
        }
    }

    fun loadInstallerCandidates() {
        viewModelScope.launch {
            runCatching { installerDiscoveryRepo.listCandidates() }
                .onSuccess { list ->
                    _installerCandidates.value = list
                    val pkg = _settings.value.thirdPartyInstallerPackage
                    val matched = list.firstOrNull { it.packageName == pkg }
                    if (matched != null) {
                        _settings.update { it.copy(thirdPartyInstallerLabel = matched.label) }
                    }
                }
        }
    }

    fun selectThirdPartyInstaller(candidate: InstallerCandidate) {
        viewModelScope.launch {
            runCatching {
                installerPrefs.setThirdPartyInstallerPackage(candidate.packageName)
                installerPrefs.setMode(InstallerMode.THIRD_PARTY)
            }
            _settings.update {
                it.copy(
                    installerMode = InstallerMode.THIRD_PARTY,
                    thirdPartyInstallerPackage = candidate.packageName,
                    thirdPartyInstallerLabel = candidate.label,
                )
            }
            showToast("已切换第三方安装器：${candidate.label}")
        }
    }

    fun consumeToast() {
        _toastMessage.value = null
    }

    fun dismissInstallerAlert() {
        _installerAlert.value = null
    }

    fun consumePendingUserAction() {
        downloads.consumePendingUserAction()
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

    fun confirmMeteredDownloads() = meteredConfirmation.confirmDownloads()
    fun dismissMeteredDownloads() = meteredConfirmation.dismissDownloads()

    fun acceptEula() {
        uiPrefs.edit().putBoolean("eula_accepted", true).apply()
        _settings.update { it.copy(eulaAccepted = true) }
        loadInstalledApps()
        checkUpdates(silent = true)
        checkSelfUpdate()
    }

    fun dismissSelfUpdate() {
        _selfUpdate.value = null
    }

    fun startSelfUpdate() {
        val info = _selfUpdate.value ?: return
        viewModelScope.launch {
            if (!verifyCurrentInstallerReady()) return@launch
            _selfUpdate.value = null
            val meta = DownloadMeta(
                appId = 0L,
                packageName = context.packageName,
                displayName = "LC Store",
                versionName = info.versionName,
                versionCode = info.versionCode.takeIf { it > 0L } ?: 0L,
                url = info.downloadUrl,
                size = info.apkSize,
                parts = listOf(
                    DownloadPart(
                        name = "base.apk",
                        type = "base",
                        url = info.downloadUrl,
                        size = info.apkSize,
                        hash = info.sha256,
                    ),
                ),
                source = AppSource.GITHUB,
            )
            downloads.start(meta, installAfterDownload = true)
            showToast("正在下载 LC Store ${info.tagName}…")
        }
    }

    fun ensureCategoryLoaded() {
        if (!categoryInitialized && _category.value.apps.isEmpty() && !_category.value.isLoading) {
            categoryInitialized = true
            loadCategoryApps()
        }
    }

    fun ensureOpenSourceLoaded() {
        if (!openSourceInitialized &&
            _openSource.value.apps.isEmpty() &&
            _openSource.value.githubEntries.isEmpty() &&
            !_openSource.value.isLoading
        ) {
            openSourceInitialized = true
            loadOpenSource(_openSource.value.activeSource)
        }
    }

    // ─── CHANNELS, PROXY, MIRROR, DIAGNOSTICS & BACKUP ─────────────────────────

    fun probeChannel(source: AppSource) {
        viewModelScope.launch {
            channelHealthRepo.probeSource(source)
        }
    }

    fun probeAllChannels() {
        viewModelScope.launch {
            showToast("正在并发测速全部 ${SourceCatalog.all.size} 个应用源…")
            channelHealthRepo.probeSources(SourceCatalog.all.map { it.source })
            showToast("全渠道连通性诊断完成")
        }
    }

    fun resetChannelCircuit(source: AppSource) {
        channelHealthRepo.resetCircuit(source)
        showToast("已重置 ${SourceCatalog.metaOf(source).shortTitle} 熔断状态")
    }

    fun resetAllChannelCircuits() {
        channelHealthRepo.resetAllCircuits()
        showToast("已重置全部渠道状态")
    }

    fun saveProxySettings(settings: SourceProxySettings) {
        viewModelScope.launch {
            runCatching { sourceProxyRepo.save(settings) }
                .onSuccess {
                    channelHealthRepo.resetAllCircuits()
                    showToast(
                        if (!settings.enabled) "已关闭分流代理"
                        else if (settings.followSystemProxy) "已开启跟随系统代理（${settings.sources.size} 源）"
                        else "已保存代理 ${settings.host}:${settings.port}（${settings.sources.size} 源）",
                    )
                }
                .onFailure { err ->
                    showToast(err.message ?: "代理配置无效")
                }
        }
    }

    fun applyOverseasProxyPreset(current: SourceProxySettings) {
        saveProxySettings(
            current.copy(
                enabled = true,
                sources = SourceProxySettings.defaultOverseasSources,
            ),
        )
    }

    fun setFdroidMirror(mirror: FdroidMirror) {
        viewModelScope.launch {
            runCatching { featurePrefs.setFdroidMirror(mirror) }
                .onSuccess { showToast("已切换 F-Droid 镜像：${mirror.name}") }
                .onFailure { showToast("切换 F-Droid 镜像失败") }
        }
    }

    fun setGithubReleaseMirror(rawUrl: String) {
        val trimmed = rawUrl.trim()
        if (!isValidGithubReleaseMirror(trimmed)) {
            showToast("镜像地址格式无效，请以 https:// 开头")
            return
        }
        viewModelScope.launch {
            runCatching { featurePrefs.setGithubReleaseMirror(trimmed) }
                .onSuccess {
                    showToast(if (trimmed.isEmpty()) "已关闭 GitHub 下载加速镜像" else "已保存 GitHub 下载镜像")
                }
        }
    }

    fun setDiagnosticLogEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val ok = runCatching { diagnosticLogRepo.setEnabled(enabled) }.getOrDefault(false)
            if (ok) showToast(if (enabled) "已开启本地诊断日志" else "已关闭本地诊断日志")
        }
    }

    fun clearDiagnosticLogs() {
        viewModelScope.launch {
            runCatching { diagnosticLogRepo.clear() }
            showToast("已清空诊断日志")
        }
    }

    suspend fun exportSettingsBackup(): String = runCatching { settingsBackupRepo.export() }.getOrDefault("")

    fun restoreSettingsBackup(raw: String) {
        viewModelScope.launch {
            runCatching { settingsBackupRepo.restore(raw, replaceConflicts = true) }
                .onSuccess { count ->
                    loadSettings()
                    showToast("已成功还原 $count 项配置")
                }
                .onFailure { err ->
                    showToast("还原配置失败：${err.message ?: "格式无效"}")
                }
        }
    }

    fun setLiquidGlassQuality(quality: LiquidGlassQuality) {
        uiPrefs.edit().putString("liquid_glass_quality", quality.name).apply()
        _settings.update { it.copy(liquidGlassQuality = quality) }
        showToast("已切换液态玻璃质感：${quality.label}")
    }

    private fun checkSelfUpdate() {
        viewModelScope.launch {
            val latest = runCatching { appUpdateRepo.latest() }.getOrNull() ?: return@launch
            val hasNewerCode = latest.versionCode > 0L && latest.versionCode > BuildConfig.VERSION_CODE.toLong()
            if (hasNewerCode || isRemoteVersionNewer(latest.versionName, BuildConfig.VERSION_NAME)) {
                _selfUpdate.value = SelfUpdateInfo(
                    versionName = latest.versionName,
                    versionCode = latest.versionCode,
                    tagName = "v${latest.versionName}",
                    releaseNotes = latest.changelog,
                    downloadUrl = latest.downloadUrl,
                    apkSize = latest.size,
                    htmlUrl = latest.releaseUrl,
                    assetName = latest.assetName,
                    sha256 = latest.sha256,
                )
            }
        }
    }

    private fun isRemoteVersionNewer(remote: String, local: String): Boolean {
        val rParts = remote.removePrefix("v").removePrefix("V").substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }
        val lParts = local.removePrefix("v").removePrefix("V").substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(rParts.size, lParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val l = lParts.getOrElse(i) { 0 }
            if (r != l) return r > l
        }
        return false
    }

    fun setConfirmInstallerOnInstall(enabled: Boolean) {
        uiPrefs.edit().putBoolean("confirm_installer_on_install", enabled).apply()
        _settings.update { it.copy(confirmInstallerOnInstall = enabled) }
    }

    fun confirmInstallerAndProceed(mode: InstallerMode, rememberChoice: Boolean) {
        _showInstallerConfirmDialog.value = false
        val action = pendingAfterInstallerConfirm
        pendingAfterInstallerConfirm = null
        viewModelScope.launch {
            if (rememberChoice) {
                setConfirmInstallerOnInstall(false)
            }
            when (val check = InstallerPermissionChecker.check(context, mode)) {
                InstallerCheckResult.Ready -> {
                    runCatching { installerPrefs.setMode(mode) }
                    _settings.update { it.copy(installerMode = mode) }
                    action?.invoke()
                }
                InstallerCheckResult.NeedsUnknownSources -> {
                    _installerAlert.value = InstallerAlertState(
                        title = "请先授予「安装未知应用」权限",
                        message = "系统标准安装需要允许 LC Store 安装未知应用，授权后即可继续。",
                        actionType = "unknown_sources",
                    )
                }
                InstallerCheckResult.NeedsShizukuGrant -> {
                    InstallerPermissionChecker.requestShizukuPermission()
                    _installerAlert.value = InstallerAlertState(
                        title = "等待 Shizuku 授权",
                        message = "请在弹出的 Shizuku 窗口中点击「始终允许」后重试。",
                        actionType = "shizuku",
                    )
                }
                is InstallerCheckResult.Unavailable -> {
                    _installerAlert.value = InstallerAlertState(check.title, check.reason, "none")
                }
            }
        }
    }

    fun dismissInstallerConfirmDialog() {
        _showInstallerConfirmDialog.value = false
        pendingAfterInstallerConfirm = null
    }

    fun exportAppsToJson(items: List<InstalledAppUiItem>): String {
        val entries = items.map { ExportedAppEntry(it.packageName, it.appName, it.versionName) }
        return exportJson.encodeToString(entries)
    }

    fun parseImportedAppsJson(raw: String): List<ExportedAppEntry> =
        runCatching { exportJson.decodeFromString<List<ExportedAppEntry>>(raw) }
            .getOrDefault(emptyList())
            .filter { it.packageName.isNotBlank() }
            .distinctBy { it.packageName.lowercase() }

    fun batchDownloadImportedApps(entries: List<ExportedAppEntry>) {
        if (entries.isEmpty()) return
        showToast("正在为 ${entries.size} 款导入应用解析下载源…")
        viewModelScope.launch {
            if (!verifyCurrentInstallerReady()) return@launch
            var queued = 0
            for (entry in entries) {
                val resolved = resolveAppForMigration(entry)
                if (resolved != null) {
                    runCatching {
                        val meta = marketSource.downloadMeta(resolved.source, resolved)
                        downloads.start(meta, installAfterDownload = true)
                        queued++
                    }
                }
            }
            showToast("已将 $queued / ${entries.size} 款应用加入下载管理中心")
        }
    }

    private suspend fun resolveAppForMigration(entry: ExportedAppEntry): MarketAppInfo? {
        val sources = listOf(AppSource.XIAOMI, AppSource.WANDOUJIA, AppSource.COOLAPK, AppSource.FDROID)
        for (src in sources) {
            val detail = runCatching { marketSource.appDetail(src, 0L, entry.packageName, null) }.getOrNull()
            if (detail != null && detail.app.packageName.equals(entry.packageName, ignoreCase = true)) {
                return detail.app
            }
        }
        for (src in listOf(AppSource.XIAOMI, AppSource.WANDOUJIA)) {
            val hit = runCatching {
                marketSource.search(src, entry.appName.ifBlank { entry.packageName }, 0).items
                    .firstOrNull { it.packageName.equals(entry.packageName, ignoreCase = true) }
            }.getOrNull()
            if (hit != null) return hit
        }
        return null
    }

    fun setAutoUpdateEnabled(enabled: Boolean) {
        uiPrefs.edit().putBoolean("auto_update_enabled", enabled).apply()
        _settings.update { it.copy(autoUpdateEnabled = enabled) }
        AutoUpdateScheduler.sync(context, enabled, _settings.value.autoUpdateWifiOnly)
        showToast(if (enabled) "已开启后台定期自动更新" else "已关闭后台自动更新")
    }

    fun setDownloadConcurrency(count: Int) {
        val clamped = count.coerceIn(1, 3)
        uiPrefs.edit().putInt("download_concurrency", clamped).apply()
        _settings.update { it.copy(downloadConcurrency = clamped) }
        viewModelScope.launch {
            runCatching { installerPrefs.setDownloadConcurrency(clamped) }
        }
        showToast("已设置同时下载任务数为 $clamped")
    }

    fun setAutoUpdateWifiOnly(wifiOnly: Boolean) {
        uiPrefs.edit().putBoolean("auto_update_wifi_only", wifiOnly).apply()
        _settings.update { it.copy(autoUpdateWifiOnly = wifiOnly) }
        AutoUpdateScheduler.sync(context, _settings.value.autoUpdateEnabled, wifiOnly)
    }

    private fun loadDiscoverFeed(source: AppSource) {
        viewModelScope.launch {
            _discover.update {
                it.copy(
                    activeFeedSource = source,
                    currentPage = 0,
                    hasMore = true,
                    isLoading = true,
                    isLoadingMore = false,
                    error = null,
                )
            }
            runCatching {
                marketSource.goldMiFeed(source, page = 0, pageSize = 14)
            }.onSuccess { page ->
                _discover.update {
                    it.copy(
                        items = page.items,
                        currentPage = 0,
                        hasMore = page.hasMore,
                        isLoading = false,
                        error = null,
                    )
                }
            }.onFailure { err ->
                if (err is CancellationException) throw err
                _discover.update { it.copy(isLoading = false, error = err.message ?: "加载推荐流失败") }
            }
        }
    }

    fun loadMoreDiscover() {
        val st = _discover.value
        if (st.isLoading || st.isLoadingMore || !st.hasMore) return
        val nextPage = st.currentPage + 1
        viewModelScope.launch {
            _discover.update { it.copy(isLoadingMore = true) }
            runCatching {
                marketSource.goldMiFeed(st.activeFeedSource, page = nextPage, pageSize = 14)
            }.onSuccess { page ->
                val merged = (st.items + page.items).distinctBy { "${it.rId}:${it.title}:${it.app?.packageName}" }
                _discover.update {
                    it.copy(
                        items = merged,
                        currentPage = nextPage,
                        hasMore = page.hasMore && page.items.isNotEmpty(),
                        isLoadingMore = false,
                    )
                }
            }.onFailure { err ->
                if (err is CancellationException) throw err
                _discover.update { it.copy(isLoadingMore = false, hasMore = false) }
            }
        }
    }

    // ─── CATEGORIES & RANKINGS ─────────────────────────────────────────────────

    fun selectCategorySource(source: AppSource) {
        val nextCat = if (source == AppSource.TAPTAP) AppCategory.GAMES else _category.value.category
        _category.update {
            it.copy(
                source = source,
                category = nextCat,
                dynamicOptions = emptyList(),
                selectedOptionId = null,
                apps = emptyList(),
                currentPage = 0,
            )
        }
        loadCategoryApps()
    }

    fun selectCategoryType(category: AppCategory) {
        val src = when {
            category == AppCategory.GAMES -> AppSource.TAPTAP
            _category.value.source == AppSource.TAPTAP -> AppSource.XIAOMI
            else -> _category.value.source
        }
        _category.update {
            it.copy(
                source = src,
                category = category,
                dynamicOptions = emptyList(),
                selectedOptionId = null,
                apps = emptyList(),
                currentPage = 0,
            )
        }
        loadCategoryApps()
    }

    fun selectAppSubCategory(sub: AppSubCategory) {
        _category.update { it.copy(appSubCategory = sub, currentPage = 0) }
        loadCategoryApps()
    }

    fun selectGameSubCategory(sub: GameSubCategory) {
        _category.update { it.copy(gameSubCategory = sub, currentPage = 0) }
        loadCategoryApps()
    }

    fun selectCategoryOption(optionId: String) {
        _category.update { it.copy(selectedOptionId = optionId, currentPage = 0) }
        loadCategoryApps()
    }

    fun loadCategoryApps() {
        categoryJob?.cancel()
        categoryJob = viewModelScope.launch {
            val st = _category.value
            _category.update { it.copy(isLoading = true, error = null, currentPage = 0) }
            runCatching {
                when (st.source) {
                    AppSource.XIAOMI -> {
                        val page = marketSource.categoryApps(
                            source = AppSource.XIAOMI,
                            category = st.category,
                            subCategory = st.appSubCategory,
                            gameSubCategory = st.gameSubCategory,
                            page = 0,
                        )
                        _category.update { it.copy(apps = page.items, hasMore = page.hasMore, isLoading = false) }
                    }
                    AppSource.HUAWEI -> {
                        val page = marketSource.browseCategory(AppSource.HUAWEI, st.category, null, page = 0)
                        _category.update { it.copy(apps = page.items, hasMore = page.hasMore, isLoading = false) }
                    }
                    AppSource.OPPO, AppSource.TAPTAP, AppSource.GOOGLE -> {
                        var options = st.dynamicOptions
                        if (options.isEmpty()) {
                            options = marketSource.categoryOptions(st.source, st.category)
                        }
                        val optId = st.selectedOptionId ?: options.firstOrNull()?.id
                        val page = marketSource.browseCategory(st.source, st.category, optId, page = 0)
                        _category.update {
                            it.copy(
                                dynamicOptions = options,
                                selectedOptionId = optId,
                                apps = page.items,
                                hasMore = page.hasMore,
                                isLoading = false,
                            )
                        }
                    }
                    AppSource.COOLAPK, AppSource.FDROID, AppSource.KUAIBAO, AppSource.BOX7723 -> {
                        val page = marketSource.browseCategory(st.source, st.category, null, page = 0)
                        _category.update { it.copy(apps = page.items, hasMore = page.hasMore, isLoading = false) }
                    }
                    else -> {
                        val page = marketSource.categoryApps(AppSource.XIAOMI, st.category, st.appSubCategory, st.gameSubCategory, 0)
                        _category.update { it.copy(apps = page.items, hasMore = page.hasMore, isLoading = false) }
                    }
                }
            }.onFailure { err ->
                if (err is CancellationException) throw err
                _category.update { it.copy(isLoading = false, error = err.message ?: "加载分类榜单失败") }
            }
        }
    }

    fun loadMoreCategoryApps() {
        val st = _category.value
        if (st.isLoading || st.isLoadingMore || !st.hasMore) return
        val nextPage = st.currentPage + 1
        viewModelScope.launch {
            _category.update { it.copy(isLoadingMore = true) }
            runCatching {
                val page = when (st.source) {
                    AppSource.XIAOMI -> marketSource.categoryApps(
                        AppSource.XIAOMI, st.category, st.appSubCategory, st.gameSubCategory, nextPage,
                    )
                    else -> marketSource.browseCategory(st.source, st.category, st.selectedOptionId, nextPage)
                }
                val merged = (st.apps + page.items).distinctBy { "${it.source.token}:${it.appId}:${it.packageName}" }
                _category.update {
                    it.copy(
                        apps = merged,
                        currentPage = nextPage,
                        hasMore = page.hasMore && page.items.isNotEmpty(),
                        isLoadingMore = false,
                    )
                }
            }.onFailure { err ->
                if (err is CancellationException) throw err
                _category.update { it.copy(isLoadingMore = false, hasMore = false) }
            }
        }
    }

    // ─── INLINE MULTI-SOURCE SEARCH ────────────────────────────────────────────

    private fun loadSearchHistory() {
        viewModelScope.launch {
            runCatching { searchHistoryRepo.load() }
                .onSuccess { list -> _search.update { it.copy(history = list) } }
        }
    }

    fun setSearchActive(active: Boolean) {
        _search.update { it.copy(isSearchActive = active) }
    }

    fun updateSearchQuery(query: String) {
        _search.update { it.copy(query = query) }
    }

    fun toggleSearchSource(source: AppSource) {
        _search.update { state ->
            val next = state.selectedSources.toMutableSet()
            if (source in next && next.size > 1) next.remove(source) else next.add(source)
            uiPrefs.edit().putString("search_sources", next.joinToString(",") { it.name }).apply()
            state.copy(selectedSources = next)
        }
        if (_search.value.query.isNotBlank()) performSearch(_search.value.query)
    }

    fun toggleFilterAds() {
        _search.update { it.copy(filterAds = !it.filterAds) }
        if (_search.value.query.isNotBlank()) performSearch(_search.value.query)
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
        val sources = _search.value.selectedSources.toList()
        _search.update {
            it.copy(
                query = query,
                isSearchActive = true,
                isSearching = true,
                results = emptyList(),
                completedSources = 0,
                totalSources = sources.size,
                sourceErrors = emptyMap(),
            )
        }

        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            runCatching {
                searchHistoryRepo.add(query)
                _search.update { it.copy(history = searchHistoryRepo.load()) }
            }

            val errors = mutableMapOf<AppSource, String>()
            val collected = mutableListOf<MarketAppInfo>()
            var completed = 0
            val filterAds = _search.value.filterAds

            fun publishIncremental(done: Boolean) {
                val filtered = if (filterAds) collected.filterNot { it.isAd } else collected.toList()
                val grouped = linkedMapOf<String, MutableList<MarketAppInfo>>()
                for (app in filtered) {
                    val key = app.packageName.ifBlank { "${app.source.token}:${app.appId}" }.lowercase()
                    grouped.getOrPut(key) { mutableListOf() }.add(app)
                }
                val aggregated = grouped.values.map { variants ->
                    val deduped = variants.distinctBy { it.source }
                        .sortedWith(
                            compareByDescending<MarketAppInfo> { sourcePrimaryScore(it) }
                                .thenByDescending { it.versionCode },
                        )
                    AggregatedSearchResult(primary = deduped.first(), variants = deduped)
                }.sortedByDescending { res ->
                    val exactName = res.primary.displayName.equals(query, ignoreCase = true)
                    val exactPkg = res.primary.packageName.equals(query, ignoreCase = true)
                    (if (exactPkg) 1000 else 0) + (if (exactName) 500 else 0) + res.variants.size * 10
                }
                _search.update {
                    it.copy(
                        results = aggregated,
                        isSearching = !done,
                        completedSources = completed,
                        totalSources = sources.size,
                        sourceErrors = errors.toMap(),
                    )
                }
            }

            coroutineScope {
                sources.forEach { source ->
                    launch {
                        val items = runCatching {
                            marketSource.search(source, query, page = 0).items
                        }.onFailure { err ->
                            if (err is CancellationException) throw err
                            synchronized(collected) {
                                errors[source] = err.message ?: "搜索失败"
                            }
                        }.getOrDefault(emptyList())

                        synchronized(collected) {
                            collected.addAll(items)
                            completed++
                            publishIncremental(done = completed >= sources.size)
                        }
                    }
                }
            }
            synchronized(collected) {
                publishIncremental(done = true)
            }
        }
    }

    // ─── OPEN SOURCE LAB (GitHub -> LSPosed -> F-Droid -> Izzy -> Codeberg -> Gitee) ──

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
                    currentPage = 0,
                    hasMore = true,
                    isLoading = true,
                    isLoadingMore = false,
                    error = null,
                    isRateLimited = false,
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
                            it.copy(
                                githubEntries = page.items,
                                apps = emptyList(),
                                currentPage = 0,
                                hasMore = page.hasMore,
                                isLoading = false,
                            )
                        }
                    }
                    AppSource.LSPOSED, AppSource.FDROID, AppSource.IZZYONDROID -> {
                        val page = marketSource.search(source, "*", page = 0)
                        _openSource.update {
                            it.copy(
                                apps = page.items,
                                githubEntries = emptyList(),
                                currentPage = 0,
                                hasMore = page.hasMore,
                                isLoading = false,
                            )
                        }
                    }
                    else -> {
                        val page = marketSource.search(source, "android", page = 0)
                        _openSource.update {
                            it.copy(
                                apps = page.items,
                                githubEntries = emptyList(),
                                currentPage = 0,
                                hasMore = page.hasMore,
                                isLoading = false,
                            )
                        }
                    }
                }
            }.onFailure { err ->
                if (err is CancellationException) throw err
                val msg = err.message.orEmpty()
                val limited = msg.contains("rate", ignoreCase = true) ||
                    msg.contains("403") ||
                    msg.contains("限流") ||
                    msg.contains("额度")
                _openSource.update {
                    it.copy(
                        isLoading = false,
                        isRateLimited = limited,
                        error = if (limited) {
                            "GitHub 匿名接口已触发限流（60次/小时），登录 GitHub 账号即可提升至 5000次/小时"
                        } else {
                            msg.ifBlank { "加载失败，请检查网络或重试" }
                        },
                    )
                }
            }
        }
    }

    fun loadMoreOpenSource() {
        val current = _openSource.value
        if (current.isLoading || current.isLoadingMore || !current.hasMore) return
        val nextPage = current.currentPage + 1
        viewModelScope.launch {
            _openSource.update { it.copy(isLoadingMore = true) }
            runCatching {
                when (current.activeSource) {
                    AppSource.GITHUB -> {
                        val page = marketSource.githubRanking(
                            category = AppCategory.APPS,
                            page = nextPage,
                            recentlyUpdated = current.githubRecentlyUpdated,
                            minStars = 100,
                            refresh = false,
                        )
                        val merged = (current.githubEntries + page.items).distinctBy { it.repository }
                        _openSource.update {
                            it.copy(
                                githubEntries = merged,
                                currentPage = nextPage,
                                hasMore = page.hasMore && page.items.isNotEmpty(),
                                isLoadingMore = false,
                            )
                        }
                    }
                    AppSource.LSPOSED, AppSource.FDROID, AppSource.IZZYONDROID -> {
                        val page = marketSource.search(current.activeSource, "*", page = nextPage)
                        val merged = (current.apps + page.items).distinctBy { "${it.source.token}:${it.appId}:${it.packageName}" }
                        _openSource.update {
                            it.copy(
                                apps = merged,
                                currentPage = nextPage,
                                hasMore = page.hasMore && page.items.isNotEmpty(),
                                isLoadingMore = false,
                            )
                        }
                    }
                    else -> {
                        val page = marketSource.search(current.activeSource, "android", page = nextPage)
                        val merged = (current.apps + page.items).distinctBy { "${it.source.token}:${it.appId}:${it.packageName}" }
                        _openSource.update {
                            it.copy(
                                apps = merged,
                                currentPage = nextPage,
                                hasMore = page.hasMore && page.items.isNotEmpty(),
                                isLoadingMore = false,
                            )
                        }
                    }
                }
            }.onFailure { err ->
                if (err is CancellationException) throw err
                _openSource.update { it.copy(isLoadingMore = false, hasMore = false) }
            }
        }
    }

    // ─── GITHUB DEVICE LOGIN & PAT ─────────────────────────────────────────────

    fun refreshGithubQuota() {
        viewModelScope.launch {
            val q = runCatching { releaseTokenRepo.quota() }.getOrNull()
            _githubLogin.update { it.copy(quota = q) }
        }
    }

    fun startGithubDeviceLogin() {
        githubLoginJob?.cancel()
        githubLoginJob = viewModelScope.launch {
            _githubLogin.update { it.copy(isStarting = true, error = null, deviceStart = null, waitingSeconds = 0) }
            runCatching {
                val start = releaseTokenRepo.startDeviceLogin()
                _githubLogin.update { it.copy(isStarting = false, deviceStart = start) }
                val login = releaseTokenRepo.awaitDeviceApproval(start) { sec ->
                    _githubLogin.update { it.copy(waitingSeconds = sec) }
                }
                _githubLogin.update { it.copy(deviceStart = null, waitingSeconds = 0, error = null) }
                showToast("GitHub 登录成功：@$login（额度已提升至 5000次/小时）")
                refreshGithubQuota()
                if (_openSource.value.activeSource == AppSource.GITHUB) refreshOpenSource()
            }.onFailure { err ->
                if (err is CancellationException) throw err
                _githubLogin.update { it.copy(isStarting = false, deviceStart = null, error = err.message ?: "GitHub 登录失败") }
            }
        }
    }

    fun cancelGithubDeviceLogin() {
        githubLoginJob?.cancel()
        _githubLogin.update { it.copy(isStarting = false, deviceStart = null, waitingSeconds = 0, error = null) }
    }

    fun logoutGithub() {
        viewModelScope.launch {
            runCatching { releaseTokenRepo.logout() }
            _githubLogin.update { it.copy(quota = null) }
            showToast("已退出 GitHub 登录")
            refreshGithubQuota()
        }
    }

    // ─── MINE: UPDATES & INSTALLED ─────────────────────────────────────────────

    private fun loadCachedUpdates() {
        viewModelScope.launch {
            runCatching { marketSource.loadReconciledCachedUpdates() }
                .onSuccess { list ->
                    _mine.update { it.copy(updates = list.filterNot { app -> updatePrefs.isIgnored(app) }) }
                }
        }
    }

    fun loadInstalledApps() {
        viewModelScope.launch {
            _mine.update { it.copy(isLoadingInstalled = true) }
            runCatching {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    val pm = context.packageManager
                    installedRepo.installed()
                        .filterNot { it.isSystemApp }
                        .map { pkg ->
                            val label = runCatching {
                                val appInfo = pm.getApplicationInfo(pkg.packageName, 0)
                                pm.getApplicationLabel(appInfo)?.toString().orEmpty()
                            }.getOrDefault("").ifBlank { pkg.packageName }
                            InstalledAppUiItem(
                                packageName = pkg.packageName,
                                appName = label,
                                versionName = pkg.versionName,
                                versionCode = pkg.versionCode,
                                isSystemApp = pkg.isSystemApp,
                            )
                        }
                        .sortedBy { it.appName.lowercase() }
                }
            }.onSuccess { sorted ->
                val installedVersions = sorted.associate { it.packageName to it.versionCode }
                _mine.update { st ->
                    // Automatically remove apps whose installed version already meets or exceeds the pending update
                    val reconciledUpdates = st.updates.filterNot { upd ->
                        val instCode = installedVersions[upd.packageName]
                        instCode != null && upd.versionCode > 0L && instCode >= upd.versionCode
                    }
                    st.copy(
                        installedApps = sorted,
                        updates = reconciledUpdates,
                        isLoadingInstalled = false,
                    )
                }
            }.onFailure {
                _mine.update { it.copy(isLoadingInstalled = false) }
            }
        }
    }

    fun ignoreUpdateOnce(app: MarketAppInfo) {
        viewModelScope.launch {
            runCatching { updatePrefs.ignoreOnce(app) }
            _mine.update { st -> st.copy(updates = st.updates.filterNot { it.packageName == app.packageName }) }
            showToast("已忽略 ${app.displayName} 本次更新 (v${app.versionName})")
        }
    }

    fun ignoreUpdatePermanently(app: MarketAppInfo) {
        viewModelScope.launch {
            runCatching { updatePrefs.ignorePermanently(app) }
            _mine.update { st -> st.copy(updates = st.updates.filterNot { it.packageName == app.packageName }) }
            showToast("已永久忽略 ${app.displayName} 的更新提醒")
        }
    }

    fun restoreOnceIgnore(packageName: String) {
        viewModelScope.launch {
            runCatching { updatePrefs.removeOnce(packageName) }
            showToast("已恢复更新提醒，重新检查更新即可生效")
        }
    }

    fun restorePermanentIgnore(packageName: String) {
        viewModelScope.launch {
            runCatching { updatePrefs.removePermanent(packageName) }
            showToast("已取消永久忽略，重新检查更新即可生效")
        }
    }

    fun removeFavorite(fav: FavoriteApp) {
        viewModelScope.launch {
            runCatching { favoritesRepo.remove(fav) }
            showToast("已移出收藏夹")
        }
    }

    fun checkUpdates(silent: Boolean = false) {
        updateJob?.cancel()
        updateJob = viewModelScope.launch {
            val sources = _mine.value.updateSources.toList()
            _mine.update {
                it.copy(
                    isCheckingUpdates = true,
                    checkingLabel = "正在并行检查 ${sources.size} 个应用源…",
                    updateError = null,
                )
            }
            val merged = linkedMapOf<String, MarketAppInfo>()
            val errors = mutableListOf<String>()
            coroutineScope {
                sources.map { source ->
                    async {
                        runCatching {
                            marketSource.checkUpdatesFlow(source).collect { batch ->
                                synchronized(merged) {
                                    for (item in batch) {
                                        if (updatePrefs.isIgnored(item)) continue
                                        val existing = merged[item.packageName]
                                        if (existing == null || item.versionCode > existing.versionCode) {
                                            merged[item.packageName] = item
                                        }
                                    }
                                    _mine.update { it.copy(updates = merged.values.toList()) }
                                }
                            }
                        }.onFailure { err ->
                            if (err is CancellationException) throw err
                            synchronized(errors) {
                                errors.add("${SourceCatalog.metaOf(source).shortTitle}: ${err.message ?: "失败"}")
                            }
                        }
                    }
                }.awaitAll()
            }
            _mine.update {
                it.copy(
                    isCheckingUpdates = false,
                    checkingLabel = "",
                    updateError = if (merged.isEmpty() && errors.isNotEmpty() && !silent) errors.first() else null,
                )
            }
            if (!silent && merged.isEmpty() && errors.isEmpty()) showToast("所有应用均已是最新版本")
        }
    }

    fun toggleUpdateSource(source: AppSource) {
        _mine.update { state ->
            val next = state.updateSources.toMutableSet()
            if (source in next && next.size > 1) next.remove(source) else next.add(source)
            uiPrefs.edit().putString("update_sources", next.joinToString(",") { it.name }).apply()
            state.copy(updateSources = next)
        }
    }

    fun updateAllApps() {
        val list = _mine.value.updates
        if (list.isEmpty()) return
        val runAll: () -> Unit = {
            showToast("正在加入 ${list.size} 个更新任务到下载中心…")
            viewModelScope.launch {
                if (!verifyCurrentInstallerReady()) return@launch
                for (app in list) {
                    runCatching {
                        val meta = marketSource.downloadUpdateMeta(app.source, app)
                        downloads.start(meta, installAfterDownload = true)
                    }
                }
            }
        }
        if (_settings.value.confirmInstallerOnInstall) {
            pendingAfterInstallerConfirm = runAll
            _showInstallerConfirmDialog.value = true
        } else {
            runAll()
        }
    }

    fun retryDownload(task: DownloadState) {
        val fromUpdates = _mine.value.updates.firstOrNull { it.packageName == task.packageName }
        if (fromUpdates != null) {
            startDownloadInternal(fromUpdates, isUpdate = true)
            return
        }
        showToast("正在重新解析 ${task.displayName} 下载地址…")
        viewModelScope.launch {
            if (!verifyCurrentInstallerReady()) return@launch
            val src = task.source ?: AppSource.XIAOMI
            val detail = runCatching { marketSource.appDetail(src, task.appId, task.packageName, null) }.getOrNull()
                ?: runCatching { marketSource.appDetail(AppSource.XIAOMI, 0L, task.packageName, null) }.getOrNull()
            if (detail != null) {
                runCatching {
                    val meta = marketSource.downloadMeta(detail.app.source, detail.app)
                    downloads.start(meta, installAfterDownload = true)
                }.onFailure { err ->
                    showToast("重试失败：${err.message ?: "请稍后再试"}")
                }
            } else {
                showToast("未找到 ${task.displayName} 的下载地址，请进入详情页重试")
            }
        }
    }

    // ─── APP DETAIL & AUTO-TRANSLATE & HISTORICAL VERSIONS ─────────────────────

    fun openAppDetail(app: MarketAppInfo, replaceCurrent: Boolean = false) {
        if (!replaceCurrent && _detail.value.app != null) {
            detailHistoryStack.addLast(_detail.value)
        }
        val reqId = ++detailRequestId
        detailJob?.cancel()
        alternativesJob?.cancel()
        commentsJob?.cancel()
        historyJob?.cancel()
        translateJob?.cancel()
        _detail.value = DetailUiState(
            app = app,
            isLoading = true,
            isFavorite = favorites.value.any {
                it.packageName == app.packageName && it.source == app.source && it.appId == app.appId
            },
        )
        detailJob = viewModelScope.launch {
            val externalQuery = app.openLink.takeIf { it.isNotBlank() }
            runCatching {
                marketSource.cachedAppDetail(app.source, app.appId, app.packageName, externalQuery)
            }.getOrNull()?.let { cached ->
                if (reqId == detailRequestId) {
                    _detail.update { it.copy(app = cached.app, detail = cached) }
                }
            }

            runCatching {
                marketSource.appDetail(app.source, app.appId, app.packageName, externalQuery)
            }.onSuccess { detail ->
                if (reqId != detailRequestId) return@onSuccess
                _detail.update { it.copy(app = detail.app, detail = detail, isLoading = false, error = null) }
                if (_settings.value.autoTranslateEnabled) {
                    autoTranslateIfEnglish(detail, reqId)
                }
                if (detail.app.packageName.isNotBlank()) {
                    loadDetailAlternatives(detail.app)
                }
            }.onFailure { err ->
                if (err is CancellationException) throw err
                if (reqId != detailRequestId) return@onFailure
                // Fallback to Xiaomi when opening an installed package directly if Wandoujia missed it
                if (app.appId == 0L && app.packageName.isNotBlank() && app.source != AppSource.XIAOMI) {
                    val fallback = runCatching {
                        marketSource.appDetail(AppSource.XIAOMI, 0L, app.packageName, null)
                    }.getOrNull()
                    if (fallback != null && reqId == detailRequestId) {
                        _detail.update { it.copy(app = fallback.app, detail = fallback, isLoading = false, error = null) }
                        if (_settings.value.autoTranslateEnabled) autoTranslateIfEnglish(fallback, reqId)
                        loadDetailAlternatives(fallback.app)
                        return@launch
                    }
                }
                _detail.update { it.copy(isLoading = false, error = err.message ?: "加载应用详情失败") }
            }
        }
    }

    fun popAppDetail() {
        detailRequestId++
        detailJob?.cancel()
        alternativesJob?.cancel()
        commentsJob?.cancel()
        historyJob?.cancel()
        translateJob?.cancel()
        val prev = detailHistoryStack.removeLastOrNull()
        if (prev != null) {
            _detail.value = prev
        }
    }

    fun loadDetailAlternatives(app: MarketAppInfo) {
        if (app.packageName.isBlank()) return
        alternativesJob?.cancel()
        alternativesJob = viewModelScope.launch {
            _detail.update { it.copy(isLoadingAlternatives = true) }
            val probeSources = listOf(
                AppSource.XIAOMI,
                AppSource.WANDOUJIA,
                AppSource.COOLAPK,
                AppSource.TAPTAP,
                AppSource.FDROID,
                AppSource.GOOGLE,
            ).filter { it != app.source && !channelHealthRepo.statusOf(it).isCircuitOpen() }

            val found = mutableListOf<MarketAppInfo>()
            coroutineScope {
                probeSources.forEach { src ->
                    launch {
                        val hit = runCatching {
                            marketSource.search(src, app.packageName, 0).items
                                .firstOrNull { it.packageName.equals(app.packageName, ignoreCase = true) }
                        }.getOrNull()
                        if (hit != null) {
                            synchronized(found) {
                                found.add(hit)
                                _detail.update { it.copy(alternatives = found.toList()) }
                            }
                        }
                    }
                }
            }
            _detail.update { it.copy(isLoadingAlternatives = false) }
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

    private fun isLikelyEnglish(text: String): Boolean {
        val trimmed = text.trim()
        if (trimmed.length < 16) return false
        var latin = 0
        var cjk = 0
        for (ch in trimmed) {
            when {
                ch in 'A'..'Z' || ch in 'a'..'z' -> latin++
                ch in '\u4E00'..'\u9FFF' -> cjk++
            }
        }
        return latin >= 12 && cjk * 4 < latin
    }

    private fun autoTranslateIfEnglish(detail: AppDetail, reqId: Long = detailRequestId) {
        val intro = detail.introduction.ifBlank { detail.brief }
        val log = detail.changeLog
        val needIntro = isLikelyEnglish(intro)
        val needLog = isLikelyEnglish(log)
        if (!needIntro && !needLog) return

        translateJob?.cancel()
        translateJob = viewModelScope.launch {
            if (reqId != detailRequestId) return@launch
            _detail.update { it.copy(isTranslating = true) }
            val settings = runCatching { translationRepo.settings.first() }.getOrDefault(TranslationSettings())
            val tIntro = if (needIntro) runCatching { translationRepo.translate(intro, "zh-CN", settings) }.getOrNull() else null
            val tLog = if (needLog) runCatching { translationRepo.translate(log, "zh-CN", settings) }.getOrNull() else null
            if (reqId != detailRequestId) return@launch
            _detail.update {
                it.copy(
                    translatedIntro = tIntro ?: it.translatedIntro,
                    translatedChangeLog = tLog ?: it.translatedChangeLog,
                    showOriginalText = false,
                    isTranslating = false,
                )
            }
        }
    }

    fun toggleShowOriginalText() {
        _detail.update { it.copy(showOriginalText = !it.showOriginalText) }
    }

    fun translateIntroduction() {
        val intro = _detail.value.detail?.introduction?.takeIf { it.isNotBlank() } ?: return
        val reqId = detailRequestId
        translateJob?.cancel()
        translateJob = viewModelScope.launch {
            _detail.update { it.copy(isTranslating = true) }
            runCatching {
                val settings = runCatching { translationRepo.settings.first() }.getOrDefault(TranslationSettings())
                translationRepo.translate(intro, "zh-CN", settings)
            }.onSuccess { translated ->
                if (reqId != detailRequestId) return@onSuccess
                _detail.update { it.copy(translatedIntro = translated, showOriginalText = false, isTranslating = false) }
            }.onFailure { err ->
                if (err is CancellationException) throw err
                if (reqId != detailRequestId) return@onFailure
                _detail.update { it.copy(isTranslating = false) }
                showToast("翻译失败：${err.message ?: "请检查网络"}")
            }
        }
    }

    fun loadHistoricalVersions(source: AppSource? = null) {
        val app = _detail.value.app ?: return
        val reqId = detailRequestId
        val preferred = source ?: if (app.source.capabilities.supportsHistoricalVersions) app.source else AppSource.WANDOUJIA
        historyJob?.cancel()
        historyJob = viewModelScope.launch {
            _detail.update {
                it.copy(
                    historySource = preferred,
                    isLoadingHistory = true,
                    historyError = null,
                    githubReleases = emptyList(),
                )
            }

            // GitHub repos use GithubRepository.releases() for full historical releases!
            if (preferred == AppSource.GITHUB || (source == null && app.source == AppSource.GITHUB)) {
                runCatching { githubRepo.releases(app, page = 0) }
                    .onSuccess { page ->
                        if (reqId != detailRequestId) return@onSuccess
                        _detail.update {
                            it.copy(
                                historySource = AppSource.GITHUB,
                                githubReleases = page.releases,
                                isLoadingHistory = false,
                                historyError = if (page.releases.isEmpty()) "该 GitHub 仓库暂无历史 Release" else null,
                            )
                        }
                    }
                    .onFailure { err ->
                        if (err is CancellationException) throw err
                        if (reqId != detailRequestId) return@onFailure
                        _detail.update {
                            it.copy(
                                historySource = AppSource.GITHUB,
                                isLoadingHistory = false,
                                historyError = err.message ?: "拉取 GitHub 历史 Release 失败",
                            )
                        }
                    }
                return@launch
            }

            suspend fun querySource(target: AppSource): List<HistoricalVersion> {
                val resolvedAppId = if (target == app.source) app.appId else 0L
                return marketSource.historicalVersions(target, resolvedAppId, app.packageName, offset = 0).items
            }

            if (source != null) {
                runCatching { querySource(source) }
                    .onSuccess { list ->
                        if (reqId != detailRequestId) return@onSuccess
                        _detail.update {
                            it.copy(
                                historySource = source,
                                historicalVersions = list,
                                isLoadingHistory = false,
                                historyError = if (list.isEmpty()) "该来源暂未收录历史版本" else null,
                            )
                        }
                    }
                    .onFailure { err ->
                        if (err is CancellationException) throw err
                        if (reqId != detailRequestId) return@onFailure
                        _detail.update {
                            it.copy(
                                historySource = source,
                                historicalVersions = emptyList(),
                                isLoadingHistory = false,
                                historyError = err.message ?: "该来源暂未收录历史版本",
                            )
                        }
                    }
            } else {
                val candidates = listOf(preferred, AppSource.WANDOUJIA, AppSource.HAIS, AppSource.APPCHINA).distinct()
                var foundSource = preferred
                var foundList = emptyList<HistoricalVersion>()
                for (candidate in candidates) {
                    val items = runCatching { querySource(candidate) }.getOrDefault(emptyList())
                    if (items.isNotEmpty()) {
                        foundSource = candidate
                        foundList = items
                        break
                    }
                }
                if (reqId != detailRequestId) return@launch
                _detail.update {
                    it.copy(
                        historySource = foundSource,
                        historicalVersions = foundList,
                        isLoadingHistory = false,
                        historyError = if (foundList.isEmpty()) "主流历史库暂未收录该应用旧版，可切换上方来源尝试" else null,
                    )
                }
            }
        }
    }

    fun downloadGithubRelease(release: GithubRelease, assetName: String? = null) {
        val app = _detail.value.app ?: return
        viewModelScope.launch {
            if (!verifyCurrentInstallerReady()) return@launch
            runCatching {
                githubRepo.downloadMeta(app, release, assetName)
            }.onSuccess { meta ->
                downloads.start(meta, installAfterDownload = true)
                showToast("开始下载 ${release.tagName}")
            }.onFailure { err ->
                if (err is CancellationException) throw err
                showToast("获取 Release APK 失败：${err.message ?: "无匹配 APK"}")
            }
        }
    }

    fun loadComments(source: AppSource? = null) {
        val app = _detail.value.app ?: return
        val reqId = detailRequestId
        val targetSource = source ?: if (app.source.capabilities.supportsComments) app.source else AppSource.XIAOMI
        commentsJob?.cancel()
        commentsJob = viewModelScope.launch {
            _detail.update { it.copy(isLoadingComments = true) }
            runCatching { marketSource.appComments(targetSource, app) }
                .onSuccess { res ->
                    if (reqId != detailRequestId) return@onSuccess
                    _detail.update { it.copy(comments = res.items, isLoadingComments = false) }
                }
                .onFailure { err ->
                    if (err is CancellationException) throw err
                    if (reqId != detailRequestId) return@onFailure
                    _detail.update { it.copy(isLoadingComments = false) }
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

    // ─── INSTALLER PERMISSION CHECKS + DOWNLOAD ────────────────────────────────

    private suspend fun verifyCurrentInstallerReady(): Boolean {
        val mode = _settings.value.installerMode
        return when (val check = InstallerPermissionChecker.check(context, mode)) {
            InstallerCheckResult.Ready -> true
            InstallerCheckResult.NeedsUnknownSources -> {
                _installerAlert.value = InstallerAlertState(
                    title = "需要授予「安装未知应用」权限",
                    message = "当前使用系统标准安装，请先在系统设置中允许 LC Store 安装未知应用，授权后即可继续下载安装。",
                    actionType = "unknown_sources",
                )
                false
            }
            InstallerCheckResult.NeedsShizukuGrant -> {
                InstallerPermissionChecker.requestShizukuPermission()
                _installerAlert.value = InstallerAlertState(
                    title = "请授予 Shizuku 权限",
                    message = "已向 Shizuku 发起授权请求，请在弹窗中点击「始终允许」后重试。",
                    actionType = "shizuku",
                )
                false
            }
            is InstallerCheckResult.Unavailable -> {
                _installerAlert.value = InstallerAlertState(
                    title = check.title,
                    message = check.reason,
                    actionType = "none",
                )
                false
            }
        }
    }

    fun startDownload(app: MarketAppInfo, isUpdate: Boolean = false) {
        if (_settings.value.confirmInstallerOnInstall) {
            pendingAfterInstallerConfirm = { startDownloadInternal(app, isUpdate) }
            _showInstallerConfirmDialog.value = true
            return
        }
        startDownloadInternal(app, isUpdate)
    }

    private fun sourcePrimaryScore(app: MarketAppInfo): Int {
        var score = 0
        if (app.downloadBlockReason.isNotBlank()) score -= 10_000
        if (app.isReservation()) score -= 5_000
        score += when (app.source) {
            AppSource.XIAOMI, AppSource.HUAWEI, AppSource.HONOR, AppSource.OPPO, AppSource.VIVO,
            AppSource.FDROID, AppSource.FDROID_TUNA, AppSource.IZZYONDROID, AppSource.GITHUB -> 40
            AppSource.WANDOUJIA, AppSource.COOLAPK, AppSource.SAMSUNG, AppSource.LSPOSED,
            AppSource.GITLAB, AppSource.CODEBERG, AppSource.GITEE -> 25
            AppSource.APPCHINA, AppSource.TAPTAP, AppSource.UPTODOWN, AppSource.APKPURE,
            AppSource.APTOIDE, AppSource.TENCENT -> 10
            else -> 0
        }
        if (app.icon.isNotBlank()) score += 10
        if (app.apkSize > 0L) score += 5
        if (app.versionName.isNotBlank()) score += 3
        return score
    }

    private fun startDownloadInternal(app: MarketAppInfo, isUpdate: Boolean) {
        showToast("正在解析 ${app.displayName} 下载地址…")
        viewModelScope.launch {
            if (!verifyCurrentInstallerReady()) return@launch
            // 聚合搜索卡片直接点击“获取”时，若主源受限或解析失败，自动按可靠度回退到同包名其他可用渠道
            val candidates = buildList {
                add(app)
                if (!isUpdate && app.packageName.isNotBlank()) {
                    _search.value.results
                        .firstOrNull { it.primary.packageName.equals(app.packageName, ignoreCase = true) }
                        ?.variants
                        ?.filter { it.source != app.source && it.downloadBlockReason.isBlank() }
                        ?.forEach { add(it) }
                }
            }
            var lastError: Throwable? = null
            for ((index, candidate) in candidates.withIndex()) {
                val meta = runCatching {
                    if (isUpdate) marketSource.downloadUpdateMeta(candidate.source, candidate)
                    else marketSource.downloadMeta(candidate.source, candidate)
                }.onFailure { err ->
                    if (err is CancellationException) throw err
                    lastError = err
                }.getOrNull()
                if (meta != null) {
                    if (index > 0) {
                        val switchedName = SourceCatalog.metaOf(candidate.source).shortTitle
                        showToast("原渠道不可用，已自动切换至「$switchedName」下载")
                    }
                    downloads.start(meta, installAfterDownload = true)
                    return@launch
                }
            }
            showToast("获取下载链接失败：${lastError?.message ?: "请尝试手动切换其他渠道"}")
        }
    }

    fun downloadHistoricalVersion(source: AppSource, version: HistoricalVersion) {
        viewModelScope.launch {
            if (!verifyCurrentInstallerReady()) return@launch
            runCatching { marketSource.historicalDownloadMeta(source, version) }
                .onSuccess { meta ->
                    downloads.start(meta, installAfterDownload = true)
                    showToast("开始下载历史版本 v${version.versionName}")
                }
                .onFailure { err ->
                    if (err is CancellationException) throw err
                    showToast("获取历史版本链接失败：${err.message ?: "暂不可用"}")
                }
        }
    }

    fun installDownloaded(packageName: String) {
        viewModelScope.launch {
            if (!verifyCurrentInstallerReady()) return@launch
            downloads.install(packageName)
        }
    }

    fun cancelDownload(packageName: String) = downloads.cancel(packageName)
    fun clearDownload(packageName: String) = downloads.clear(packageName)

    fun launchInstalledApp(packageName: String) {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName)
        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(intent) }
        } else {
            showToast("未找到可启动的主入口")
        }
    }

    // ─── SETTINGS (WITH REAL PERMISSION CHECKS ON INSTALLER SWITCH!) ───────────

    private fun loadSettings() {
        viewModelScope.launch {
            val mode = runCatching { installerPrefs.mode() }.getOrDefault(InstallerMode.STANDARD)
            val thirdPkg = runCatching { installerPrefs.thirdPartyInstallerPackage() }.getOrDefault("")
            val save = runCatching { installerPrefs.saveToDownloads() }.getOrDefault(false)
            val deleteAfter = runCatching { installerPrefs.deleteAfterUpdate() }.getOrDefault(true)
            val delta = runCatching { installerPrefs.deltaUpdateEnabled() }.getOrDefault(true)
            val concurrency = uiPrefs.getInt("download_concurrency", 2).coerceIn(1, 3)
            runCatching { installerPrefs.setDownloadConcurrency(concurrency) }
            // 解除 v3.0.0 旧版“仅 Wi-Fi 自动更新”误写全局仅 Wi-Fi 下载导致的移动网手动下载暂停问题
            runCatching { featurePrefs.setOnlyUnmeteredDownloads(false) }
            _settings.update {
                it.copy(
                    installerMode = mode,
                    thirdPartyInstallerPackage = thirdPkg,
                    saveToDownloads = save,
                    deleteAfterInstall = deleteAfter,
                    deltaUpdateEnabled = delta,
                    downloadConcurrency = concurrency,
                )
            }
        }
    }

    fun setDeleteAfterInstall(enabled: Boolean) {
        viewModelScope.launch {
            runCatching { installerPrefs.setDeleteAfterUpdate(enabled) }
            _settings.update { it.copy(deleteAfterInstall = enabled) }
            showToast(if (enabled) "已开启：安装完成后自动删除安装包" else "已关闭：安装完成后保留安装包")
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        uiPrefs.edit().putString("theme_mode", mode.name).apply()
        _settings.update { it.copy(themeMode = mode) }
    }

    fun setAmoledBlack(enabled: Boolean) {
        uiPrefs.edit().putBoolean("amoled_black", enabled).apply()
        _settings.update { it.copy(amoledBlack = enabled) }
    }

    fun setAutoTranslateEnabled(enabled: Boolean) {
        uiPrefs.edit().putBoolean("auto_translate", enabled).apply()
        _settings.update { it.copy(autoTranslateEnabled = enabled) }
    }

    fun setInstallerMode(mode: InstallerMode) {
        viewModelScope.launch {
            when (val check = InstallerPermissionChecker.check(context, mode)) {
                InstallerCheckResult.Ready -> {
                    runCatching { installerPrefs.setMode(mode) }
                    _settings.update { it.copy(installerMode = mode) }
                    showToast("已切换并验证安装器：${mode.name}")
                }
                InstallerCheckResult.NeedsUnknownSources -> {
                    _installerAlert.value = InstallerAlertState(
                        title = "请先授予「安装未知应用」权限",
                        message = "系统标准安装需要允许 LC Store 安装未知应用。前往系统设置开启后再切换。",
                        actionType = "unknown_sources",
                    )
                }
                InstallerCheckResult.NeedsShizukuGrant -> {
                    InstallerPermissionChecker.requestShizukuPermission()
                    _installerAlert.value = InstallerAlertState(
                        title = "等待 Shizuku 授权",
                        message = "检测到 Shizuku 服务正在运行，但尚未对 LC Store 授权。请在弹出的 Shizuku 窗口中点击「始终允许」，然后再次点击切换。",
                        actionType = "shizuku",
                    )
                }
                is InstallerCheckResult.Unavailable -> {
                    _installerAlert.value = InstallerAlertState(
                        title = check.title,
                        message = check.reason,
                        actionType = "none",
                    )
                }
            }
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
