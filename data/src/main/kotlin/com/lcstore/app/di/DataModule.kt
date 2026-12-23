package com.lcstore.app.di

import com.lcstore.app.data.download.RecordingDownloadRepositoryImpl
import com.lcstore.app.data.local.cache.AppDetailCache
import com.lcstore.app.data.local.cache.AppDetailProfileRepository
import com.lcstore.app.data.local.cache.AppDetailRequestScope
import com.lcstore.app.data.local.cache.PageContentStore
import kotlinx.coroutines.currentCoroutineContext
import com.lcstore.app.data.platform.debugLog
import com.lcstore.app.data.remote.google.GooglePlayWebApi
import com.lcstore.app.data.remote.fdroid.FdroidApi
import com.lcstore.app.data.remote.appchina.AppchinaApi
import com.lcstore.app.data.remote.appchina.AppchinaApiConfig
import com.lcstore.app.data.remote.box7723.Box7723Api
import com.lcstore.app.data.remote.ccplay.CcplayApi
import com.lcstore.app.data.remote.codeberg.CodebergApi
import com.lcstore.app.data.remote.gitee.GiteeApi
import com.lcstore.app.data.remote.uptodown.UptodownApi
import com.lcstore.app.data.remote.ghzs.GhzsApi
import com.lcstore.app.data.remote.huluxia.HuluxiaApi
import com.lcstore.app.data.remote.box7723.Box7723ApiConfig
import com.lcstore.app.data.remote.game4399.Game4399Api
import com.lcstore.app.data.repository.AppchinaRepositoryImpl
import com.lcstore.app.data.repository.Box7723RepositoryImpl
import com.lcstore.app.domain.repository.AppchinaRepository
import com.lcstore.app.domain.repository.Box7723Repository
import com.lcstore.app.data.remote.tencent.TencentApi
import com.lcstore.app.data.remote.tencent.TencentApiConfig
import com.lcstore.app.data.repository.TencentRepositoryImpl
import com.lcstore.app.domain.repository.TencentRepository
import com.lcstore.app.data.remote.coolapk.CoolapkApi
import com.lcstore.app.data.remote.coolapk.CoolapkApiConfig
import com.lcstore.app.data.remote.coolapk.CoolapkSigner
import com.lcstore.app.data.repository.CoolapkRepositoryImpl
import com.lcstore.app.domain.repository.CoolapkRepository
import com.lcstore.app.data.remote.fdroid.FdroidApiConfig
import com.lcstore.app.data.remote.honor.HonorApi
import com.lcstore.app.data.remote.honor.HonorProtocol
import com.lcstore.app.data.remote.huawei.HuaweiApi
import com.lcstore.app.data.remote.huawei.HuaweiProtocol
import com.lcstore.app.data.remote.kuaibao.KuaibaoApi
import com.lcstore.app.data.remote.kuaibao.KuaibaoApiConfig
import com.lcstore.app.data.remote.oppo.OppoApi
import com.lcstore.app.data.remote.samsung.SamsungApi
import com.lcstore.app.data.remote.taptap.TapTapApi
import com.lcstore.app.data.remote.taptap.TapTapApiConfig
import com.lcstore.app.data.remote.vivo.VivoApi
import com.lcstore.app.data.remote.vivo.VivoAuroraApi
import com.lcstore.app.data.remote.vivo.VivoUpdateApi
import com.lcstore.app.data.remote.wandoujia.WandoujiaApi
import com.lcstore.app.data.remote.shoudji.ShoudjiApi
import com.lcstore.app.data.remote.shoudji.ShoudjiApiConfig
import com.lcstore.app.data.remote.x360.X360Api
import com.lcstore.app.data.remote.x360.X360ApiConfig
import com.lcstore.app.data.remote.hais.HaisApi
import com.lcstore.app.data.remote.hais.HaisApiConfig
import com.lcstore.app.data.repository.ShoudjiRepositoryImpl
import com.lcstore.app.data.repository.X360RepositoryImpl
import com.lcstore.app.data.repository.HaisRepositoryImpl
import com.lcstore.app.domain.repository.ShoudjiRepository
import com.lcstore.app.domain.repository.X360Repository
import com.lcstore.app.domain.repository.HaisRepository
import com.lcstore.app.data.remote.wandoujia.WandoujiaApiConfig
import com.lcstore.app.data.remote.xiaomi.UpdateInfoCache
import com.lcstore.app.data.remote.xiaomi.XiaomiApi
import com.lcstore.app.data.remote.xiaomi.XiaomiClient
import com.lcstore.app.data.remote.xiaomi.XiaomiHttpClient
import com.lcstore.app.data.repository.AnonymousAccountRepositoryImpl
import com.lcstore.app.data.repository.AppUpdateRepositoryImpl
import com.lcstore.app.data.repository.FdroidRepositoryImpl
import com.lcstore.app.data.repository.HonorRepositoryImpl
import com.lcstore.app.data.repository.HuaweiRepositoryImpl
import com.lcstore.app.data.repository.KuaibaoRepositoryImpl
import com.lcstore.app.data.repository.MarketRepositoryImpl
import com.lcstore.app.data.repository.MarketLinkResolverImpl
import com.lcstore.app.data.repository.MarketSourceRepositoryImpl
import com.lcstore.app.data.repository.OppoRepositoryImpl
import com.lcstore.app.data.repository.ProfileRepositoryImpl
import com.lcstore.app.data.repository.SamsungRepositoryImpl
import com.lcstore.app.data.repository.TapTapRepositoryImpl
import com.lcstore.app.data.repository.TodayRepositoryImpl
import com.lcstore.app.data.repository.VivoRepositoryImpl
import com.lcstore.app.data.repository.WandoujiaRepositoryImpl
import com.lcstore.app.data.store.AppLanguageRepositoryImpl
import com.lcstore.app.data.store.SearchHistoryRepositoryImpl
import com.lcstore.app.data.store.ThemePreferencesRepositoryImpl
import com.lcstore.app.data.store.UpdateHistoryRepositoryImpl
import com.lcstore.app.data.store.UpdatePreferencesRepositoryImpl
import com.lcstore.app.domain.repository.AccountRepository
import com.lcstore.app.domain.repository.AppLanguageRepository
import com.lcstore.app.domain.repository.AppUpdateRepository
import com.lcstore.app.domain.repository.DownloadRepository
import com.lcstore.app.domain.repository.GooglePlayRepository
import com.lcstore.app.domain.repository.InstalledPackagesRepository
import com.lcstore.app.domain.repository.FdroidRepository
import com.lcstore.app.domain.repository.HonorRepository
import com.lcstore.app.domain.repository.HuaweiRepository
import com.lcstore.app.domain.repository.KuaibaoRepository
import com.lcstore.app.domain.repository.MarketRepository
import com.lcstore.app.domain.repository.MarketLinkResolver
import com.lcstore.app.domain.repository.MarketSourceRepository
import com.lcstore.app.domain.repository.OppoRepository
import com.lcstore.app.domain.repository.ProfileRepository
import com.lcstore.app.domain.repository.SamsungRepository
import com.lcstore.app.domain.repository.TapTapRepository
import com.lcstore.app.domain.repository.SearchHistoryRepository
import com.lcstore.app.domain.repository.ThemePreferencesRepository
import com.lcstore.app.domain.repository.TodayRepository
import com.lcstore.app.domain.repository.UpdateHistoryRepository
import com.lcstore.app.domain.repository.UpdatePreferencesRepository
import com.lcstore.app.domain.repository.VivoRepository
import com.lcstore.app.domain.repository.WandoujiaRepository
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.serialization.json.Json
import org.koin.core.module.Module
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module
import org.koin.dsl.onClose
import org.koin.core.qualifier.named
import com.lcstore.app.data.repository.ReleaseSourceRepository
import com.lcstore.app.data.remote.lsposed.LsposedApi
import com.lcstore.app.data.remote.releases.ReleaseApi
import com.lcstore.app.data.remote.releases.GithubRankingCatalog
import com.lcstore.app.data.remote.releases.GithubDeviceFlow
import com.lcstore.app.data.remote.releases.GithubTokenHolder
import com.lcstore.app.data.store.ReleaseTokenRepositoryImpl
import com.lcstore.app.domain.repository.GithubRepository
import com.lcstore.app.domain.repository.ReleaseTokenRepository
import com.lcstore.app.data.repository.LsposedRepository
import com.lcstore.app.data.remote.fdroid.FdroidNjuMirrorApiConfig
import com.lcstore.app.data.remote.fdroid.FdroidTunaMirrorApiConfig
import com.lcstore.app.data.remote.fdroid.IzzyApiConfig
import com.lcstore.app.data.remote.fdroid.TunaApiConfig
import com.lcstore.app.data.local.PreferencesDataSource
import com.lcstore.app.data.store.FdroidMirrorKey
import com.lcstore.app.domain.model.preference.FdroidMirror
import com.lcstore.app.data.download.MeteredDownloadRepository
import com.lcstore.app.domain.repository.MeteredDownloadConfirmation
import com.lcstore.app.data.store.FeaturePreferencesRepositoryImpl
import com.lcstore.app.data.store.SourceProxyRepositoryImpl
import com.lcstore.app.domain.repository.SourceProxyRepository
import com.lcstore.app.domain.repository.FeaturePreferencesRepository
import com.lcstore.app.domain.repository.DiscoveryRepository
import com.lcstore.app.data.repository.DiscoveryRepositoryImpl
import com.lcstore.app.data.store.SettingsBackupRepositoryImpl
import com.lcstore.app.data.store.SelfUpdatePreferencesRepositoryImpl
import com.lcstore.app.domain.repository.SelfUpdatePreferences
import com.lcstore.app.domain.repository.SettingsBackupRepository
import com.lcstore.app.data.remote.fdroid.CustomFdroidSource
import com.lcstore.app.data.store.FavoritesRepositoryImpl
import com.lcstore.app.data.repository.ReleaseAssociationsRepository
import com.lcstore.app.domain.repository.FavoritesRepository
import com.lcstore.app.domain.repository.ReleaseAssociations
import com.lcstore.app.domain.repository.CustomFdroidRepositories

private val commonDataModule = module {
    singleOf(::FeaturePreferencesRepositoryImpl) { bind<FeaturePreferencesRepository>() }
    singleOf(::SourceProxyRepositoryImpl) { bind<SourceProxyRepository>() }
    singleOf(::DiscoveryRepositoryImpl) { bind<DiscoveryRepository>() }
    single<CoroutineScope> {
        // 数据层后台协程的最后防线：存储/IO 异常记录日志而不是崩溃整个进程
        val handler = CoroutineExceptionHandler { _, error ->
            debugLog("DataScope") { "Uncaught exception in data scope: ${error.stackTraceToString()}" }
        }
        CoroutineScope(SupervisorJob() + Dispatchers.Default + handler)
    }
    single { Json { ignoreUnknownKeys = true; isLenient = true } }

    singleOf(::UpdatePreferencesRepositoryImpl) { bind<UpdatePreferencesRepository>() }
    singleOf(::SettingsBackupRepositoryImpl) { bind<SettingsBackupRepository>() }
    singleOf(::ThemePreferencesRepositoryImpl) { bind<ThemePreferencesRepository>() }
    singleOf(::AppLanguageRepositoryImpl) { bind<AppLanguageRepository>() }
    singleOf(::SearchHistoryRepositoryImpl) { bind<SearchHistoryRepository>() }
    singleOf(::UpdateHistoryRepositoryImpl) { bind<UpdateHistoryRepository>() }

    singleOf(::AnonymousAccountRepositoryImpl) { bind<AccountRepository>() }
    single { com.lcstore.app.data.remote.releases.GithubReleaseMirror(get()) }
    single<AppUpdateRepository> { AppUpdateRepositoryImpl(get(), get(), get()) }
    singleOf(::UpdateInfoCache)
    singleOf(::XiaomiClient)
    singleOf(::XiaomiHttpClient)
    singleOf(::XiaomiApi)
    singleOf(::ProfileRepositoryImpl)
    single<ProfileRepository> { AppDetailProfileRepository(get<ProfileRepositoryImpl>()) }
    singleOf(::MarketRepositoryImpl) { bind<MarketRepository>() }
    single<MarketLinkResolver> { MarketLinkResolverImpl(get()) }
    singleOf(::TodayRepositoryImpl) { bind<TodayRepository>() }
    singleOf(::VivoApi)
    singleOf(::VivoUpdateApi)
    singleOf(::VivoAuroraApi)
    singleOf(::VivoRepositoryImpl) { bind<VivoRepository>() }
    single { WandoujiaApiConfig() }
    singleOf(::WandoujiaApi)
    singleOf(::WandoujiaRepositoryImpl) { bind<WandoujiaRepository>() }
    singleOf(::OppoApi)
    singleOf(::OppoRepositoryImpl) { bind<OppoRepository>() }
    singleOf(::SamsungApi)
    singleOf(::SamsungRepositoryImpl) { bind<SamsungRepository>() }
    singleOf(::HonorProtocol)
    singleOf(::HonorApi)
    singleOf(::HonorRepositoryImpl) { bind<HonorRepository>() }
    singleOf(::HuaweiProtocol)
    singleOf(::HuaweiApi)
    singleOf(::HuaweiRepositoryImpl) { bind<HuaweiRepository>() }
    single { TapTapApiConfig() }
    singleOf(::TapTapApi)
    singleOf(::TapTapRepositoryImpl) { bind<TapTapRepository>() }
    single { KuaibaoApiConfig() }
    singleOf(::KuaibaoApi)
    singleOf(::KuaibaoRepositoryImpl) { bind<KuaibaoRepository>() }
    single { AppchinaApiConfig() }
    singleOf(::AppchinaApi)
    singleOf(::AppchinaRepositoryImpl) { bind<AppchinaRepository>() }
    single { Box7723ApiConfig() }
    singleOf(::Box7723Api)
    singleOf(::Game4399Api)
    singleOf(::Box7723RepositoryImpl) { bind<Box7723Repository>() }
    single { FdroidApiConfig() }
    single { FdroidApi(get(), get(), get()) }
    singleOf(::CustomFdroidSource) { bind<CustomFdroidRepositories>() }
    singleOf(::FavoritesRepositoryImpl) { bind<FavoritesRepository>() }
    singleOf(::SelfUpdatePreferencesRepositoryImpl) { bind<SelfUpdatePreferences>() }
    single<ReleaseAssociations> { ReleaseAssociationsRepository(get(), get<com.lcstore.app.data.remote.xiaomi.platform.DeviceDefaultsDataSource>().current().cpuArchitecture, get()) }
    single<FdroidRepository> {
        val preferences = get<PreferencesDataSource>()
        val official = get<FdroidApi>()
        val tuna = get<FdroidApi>(named("fdroid-mirror-tuna"))
        val nju = get<FdroidApi>(named("fdroid-mirror-nju"))
        FdroidRepositoryImpl(get()) {
            // 每次操作从已提交的设置中取值，避免初始化或设置观察的延迟。
            val mirror = currentCoroutineContext()[AppDetailRequestScope]?.mirror
                ?: FdroidMirror.fromToken(preferences.read(FdroidMirrorKey))
            when (mirror) {
                FdroidMirror.OFFICIAL -> official
                FdroidMirror.TUNA -> tuna
                FdroidMirror.NJU -> nju
            }
        }
    }
    single(named("fdroid-mirror-tuna")) { FdroidApi(get(), FdroidTunaMirrorApiConfig, get(named("tuna")), get(named("tuna-archive"))) }
    single(named("fdroid-mirror-nju")) { FdroidApi(get(), FdroidNjuMirrorApiConfig, get(named("nju")), get(named("nju-archive"))) }
    single(named("izzy")) { FdroidApi(get(), IzzyApiConfig, get(named("izzy"))) }
    single<FdroidRepository>(named("izzy")) { FdroidRepositoryImpl(api = get(named("izzy")), installedPackages = get()) }
    single(named("tuna")) { FdroidApi(get(), TunaApiConfig, get(named("tuna"))) }
    single<FdroidRepository>(named("tuna")) { FdroidRepositoryImpl(api = get(named("tuna")), installedPackages = get()) }
    single { GithubTokenHolder() }
    single { ReleaseApi(get(), get()) }
    single { GithubRankingCatalog(get(), get()) } onClose { it?.close() }
    single { com.lcstore.app.data.remote.translation.TranslationRepositoryImpl(get(), get()) } onClose { it?.close() }
    single<com.lcstore.app.domain.repository.TranslationRepository> { get<com.lcstore.app.data.remote.translation.TranslationRepositoryImpl>() }
    singleOf(::ReleaseTokenRepositoryImpl) { bind<ReleaseTokenRepository>() }
    singleOf(::GithubDeviceFlow)
    single {
        ReleaseSourceRepository(
            get(), get(), get(), get(),
            get<com.lcstore.app.data.remote.xiaomi.platform.DeviceDefaultsDataSource>().current().cpuArchitecture,
            get(), pageContentStore = get<PageContentStore>(),
        )
    }
    single<GithubRepository> { get<ReleaseSourceRepository>() }
    singleOf(::LsposedApi)
    single { LsposedRepository(get(), get(), get(), get<com.lcstore.app.data.remote.xiaomi.platform.DeviceDefaultsDataSource>().current().cpuArchitecture, get()) }
    single { TencentApiConfig() }
    singleOf(::TencentApi)
    singleOf(::TencentRepositoryImpl) { bind<TencentRepository>() }
    single { CoolapkApiConfig() }
    single { CoolapkSigner() }
    single { CoolapkApi(get(), get(), get()) } onClose { it?.close() }
    singleOf(::CoolapkRepositoryImpl) { bind<CoolapkRepository>() }
    single { X360ApiConfig() }
    singleOf(::X360Api)
    singleOf(::X360RepositoryImpl) { bind<X360Repository>() }
    single { ShoudjiApiConfig() }
    singleOf(::ShoudjiApi)
    singleOf(::ShoudjiRepositoryImpl) { bind<ShoudjiRepository>() }
    singleOf(::GooglePlayWebApi)
    single { com.lcstore.app.data.remote.aptoide.AptoideApi(get()) }
    single { com.lcstore.app.data.remote.apkpure.ApkPureApi(get()) }
    singleOf(::HuluxiaApi)
    singleOf(::CcplayApi)
    singleOf(::GhzsApi)
    singleOf(::CodebergApi)
    singleOf(::GiteeApi)
    singleOf(::UptodownApi)
    single { com.lcstore.app.data.remote.google.GooglePlayHistory(get()) } onClose { it?.close() }
    single<GooglePlayRepository> { createGooglePlayRepository(get(), get(), get()) { get() } } onClose { it?.close() }
    single { HaisApiConfig() }
    singleOf(::HaisApi)
    singleOf(::HaisRepositoryImpl) { bind<HaisRepository>() }
    single<AppDetailCache> {
        val preferences = get<PreferencesDataSource>()
        AppDetailCache(
            store = get<PageContentStore>(), profiles = get<ProfileRepositoryImpl>(),
            fdroidMirror = { FdroidMirror.fromToken(preferences.read(FdroidMirrorKey)) },
            isXiaomiAnonymous = get<AccountRepository>() is AnonymousAccountRepositoryImpl,
        )
    }
    single<MarketSourceRepository> {
        MarketSourceRepositoryImpl(
            market = get(), today = get(), vivo = get(), wandoujia = get(), oppo = get(),
            samsung = get(), honor = get(), huawei = get(), tapTap = get(), kuaibao = get(), appchina = get(), box7723 = get(),
            fdroid = get(), coolapk = get(), tencent = get(), izzy = get(named("izzy")), releases = get(),
            lsposed = get(), tuna = get(named("tuna")),
            x360 = get(), shoudji = get(), hais = get(), google = get(), googleDelivery = get(), detailCache = get(),
            githubCatalog = get(), googleHistory = get(), aptoide = get(), apkPure = get(),
            customFdroid = get(), game4399 = get(), huluxia = get(), ccplay = get(), ghzs = get(),
            codeberg = get(), gitee = get(), uptodown = get(),
        )
    }

    singleOf(::RecordingDownloadRepositoryImpl)
    single { MeteredDownloadRepository(get<RecordingDownloadRepositoryImpl>(), get(), get()) }
    single<DownloadRepository> { get<MeteredDownloadRepository>() }
    single<MeteredDownloadConfirmation> { get<MeteredDownloadRepository>() }
}

/** Complete data graph loaded by an application composition root. */
val dataModules: List<Module>
    get() = listOf(commonDataModule, platformDataModule)
