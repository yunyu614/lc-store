package com.lcstore.app.di

import android.content.Context
import com.lcstore.app.data.local.BackupPreferencesDataSource
import com.lcstore.app.data.remote.fdroid.CustomFdroidApiFactory
import com.lcstore.app.data.remote.fdroid.JvmCustomFdroidApiFactory
import com.lcstore.app.data.download.PlatformDownloadDataSource
import com.lcstore.app.data.remote.fdroid.FdroidIndexCache
import com.lcstore.app.data.remote.fdroid.JvmFdroidIndexCache
import com.lcstore.app.data.install.AndroidInstallRepositoryImpl
import com.lcstore.app.data.install.DeltaFallbackBus
import com.lcstore.app.data.install.PackageStagingDownloader
import com.lcstore.app.data.install.RemotePackageDownloader
import com.lcstore.app.data.install.ThirdPartyInstallEngine
import com.lcstore.app.data.install.backend.DhizukuInstallerBackend
import com.lcstore.app.data.install.backend.InstallerBackendSelector
import com.lcstore.app.data.install.backend.PrivilegedPackageInstallerFactory
import com.lcstore.app.data.install.backend.RootInstallerBackend
import com.lcstore.app.data.install.backend.ShizukuInstallerBackend
import com.lcstore.app.data.install.backend.StandardInstallerBackend
import com.lcstore.app.data.install.backend.root.RootBinderBridge
import com.lcstore.app.data.install.network.ArtifactSourceReader
import com.lcstore.app.data.install.network.InstallHttpClient
import com.lcstore.app.data.install.network.SystemPackageDownloader
import com.lcstore.app.data.install.platform.InstallResultHandler
import com.lcstore.app.data.install.platform.InstallTaskProcessor
import com.lcstore.app.data.install.platform.PackageChangeHandler
import com.lcstore.app.data.install.platform.SavedPackageInstallLauncher
import com.lcstore.app.data.install.storage.ArtifactStagingStore
import com.lcstore.app.data.install.storage.MediaStorePackageStore
import com.lcstore.app.data.install.storage.SavedPackageIndex
import com.lcstore.app.data.install.task.InstallTaskStore
import com.lcstore.app.data.local.PreferencesDataSource
import com.lcstore.app.data.local.PreferencesDataSourceImpl
import com.lcstore.app.data.local.cache.JvmPageContentStore
import com.lcstore.app.data.local.cache.PageContentStore
import com.lcstore.app.data.platform.AndroidThemePlatformPreferences
import com.lcstore.app.data.platform.ThemePlatformPreferences
import com.lcstore.app.data.platform.createAndroidHttpClient
import com.lcstore.app.data.remote.xiaomi.platform.AndroidDeviceDefaultsDataSource
import com.lcstore.app.data.remote.xiaomi.platform.AndroidInstalledApkHashRepositoryImpl
import com.lcstore.app.data.remote.xiaomi.platform.AndroidInstalledPackagesRepositoryImpl
import com.lcstore.app.data.remote.xiaomi.platform.AndroidXiaomiDeviceIdentityDataSource
import com.lcstore.app.data.remote.xiaomi.platform.DeviceDefaultsDataSource
import com.lcstore.app.data.remote.xiaomi.platform.XiaomiDeviceIdentityDataSource
import com.lcstore.app.data.repository.AndroidDownloadDataSource
import com.lcstore.app.data.repository.AndroidInstallerDiscoveryRepositoryImpl
import com.lcstore.app.data.repository.InstallerPreferencesRepositoryImpl
import com.lcstore.app.data.repository.DiagnosticLogRepositoryImpl
import com.lcstore.app.domain.repository.DiagnosticLogRepository
import com.lcstore.app.data.repository.PackageRepositoryImpl
import com.lcstore.app.data.repository.SavedPackageRepositoryImpl
import com.lcstore.app.domain.repository.InstallRepository
import com.lcstore.app.domain.repository.InstalledApkHashRepository
import com.lcstore.app.domain.repository.InstalledPackagesRepository
import com.lcstore.app.domain.repository.InstallerDiscoveryRepository
import com.lcstore.app.domain.repository.InstallerPreferencesRepository
import com.lcstore.app.domain.repository.PackageRepository
import com.lcstore.app.domain.repository.SavedPackageRepository
import org.koin.core.module.Module
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module
import org.koin.core.qualifier.named
import com.lcstore.app.data.remote.fdroid.FdroidNjuMirrorApiConfig
import com.lcstore.app.data.remote.fdroid.IzzyApiConfig
import com.lcstore.app.data.remote.fdroid.TunaApiConfig
import com.lcstore.app.data.download.AndroidNetworkMetering
import com.lcstore.app.data.download.NetworkMetering
import com.lcstore.app.data.remote.releases.JvmReleaseApkInspector
import com.lcstore.app.data.remote.releases.ReleaseApkInspector
import java.io.File

internal val platformDataModule: Module = module {
    single { com.lcstore.app.data.remote.google.googlePlaySnapshot(com.aurora.gplayapi.android.NativeDeviceProperties.read(get<Context>())) }
    singleOf(::AndroidNetworkMetering) { bind<NetworkMetering>() }
    single<FdroidIndexCache>(named("tuna")) { JvmFdroidIndexCache(File(get<Context>().cacheDir, "fdroid-tuna"), get(), TunaApiConfig) }
    single<FdroidIndexCache>(named("nju")) { JvmFdroidIndexCache(File(get<Context>().cacheDir, "fdroid-nju"), get(), FdroidNjuMirrorApiConfig) }
    single<FdroidIndexCache>(named("tuna-archive")) {
        JvmFdroidIndexCache(File(get<Context>().cacheDir, "fdroid-tuna-archive"), get(), TunaApiConfig, archive = true)
    }
    single<FdroidIndexCache>(named("nju-archive")) {
        JvmFdroidIndexCache(File(get<Context>().cacheDir, "fdroid-nju-archive"), get(), FdroidNjuMirrorApiConfig, archive = true)
    }
    single<ReleaseApkInspector> { JvmReleaseApkInspector(get()) }
    single<FdroidIndexCache>(named("izzy")) { JvmFdroidIndexCache(File(get<Context>().cacheDir, "izzyondroid"), get(), IzzyApiConfig) }
    single { createAndroidHttpClient(get()) }
    single<DiagnosticLogRepository>(createdAtStart = true) {
        val context = get<Context>()
        DiagnosticLogRepositoryImpl(get()) { File(context.noBackupFilesDir, "diagnostics") }
    }
    single<CustomFdroidApiFactory> { JvmCustomFdroidApiFactory(get(), File(get<Context>().cacheDir, "fdroid-custom")) }
    single<FdroidIndexCache> { JvmFdroidIndexCache(File(get<Context>().cacheDir, "fdroid"), get(), get()) }
    singleOf(::PreferencesDataSourceImpl) {
        bind<PreferencesDataSource>()
        bind<BackupPreferencesDataSource>()
    }
    single<PageContentStore> { JvmPageContentStore(File(get<Context>().cacheDir, "page-content")) }
    singleOf(::AndroidThemePlatformPreferences) { bind<ThemePlatformPreferences>() }
    singleOf(::AndroidDeviceDefaultsDataSource) { bind<DeviceDefaultsDataSource>() }
    singleOf(::AndroidXiaomiDeviceIdentityDataSource) { bind<XiaomiDeviceIdentityDataSource>() }
    singleOf(::AndroidInstalledPackagesRepositoryImpl) { bind<InstalledPackagesRepository>() }
    singleOf(::AndroidInstalledApkHashRepositoryImpl) { bind<InstalledApkHashRepository>() }
    singleOf(::PackageRepositoryImpl) {
        bind<PackageRepository>()
        bind<PackageChangeHandler>()
    }
    singleOf(::InstallerPreferencesRepositoryImpl) { bind<InstallerPreferencesRepository>() }
    singleOf(::AndroidInstallerDiscoveryRepositoryImpl) { bind<InstallerDiscoveryRepository>() }

    singleOf(::InstallTaskStore)
    singleOf(::SavedPackageIndex)
    singleOf(::MediaStorePackageStore)
    singleOf(::ArtifactStagingStore)
    singleOf(::InstallHttpClient)
    singleOf(::SystemPackageDownloader)
    singleOf(::DeltaFallbackBus)
    singleOf(::ArtifactSourceReader)
    singleOf(::PackageStagingDownloader)
    singleOf(::PrivilegedPackageInstallerFactory)
    singleOf(::RootBinderBridge)
    singleOf(::StandardInstallerBackend)
    singleOf(::RootInstallerBackend)
    singleOf(::ShizukuInstallerBackend)
    singleOf(::DhizukuInstallerBackend)
    singleOf(::InstallerBackendSelector)
    singleOf(::ThirdPartyInstallEngine)
    singleOf(::AndroidInstallRepositoryImpl) { bind<InstallRepository>() }
    singleOf(::RemotePackageDownloader)
    singleOf(::SavedPackageRepositoryImpl) { bind<SavedPackageRepository>() }
    singleOf(::AndroidDownloadDataSource) {
        bind<PlatformDownloadDataSource>()
        bind<InstallTaskProcessor>()
        bind<InstallResultHandler>()
        bind<SavedPackageInstallLauncher>()
    }
}
