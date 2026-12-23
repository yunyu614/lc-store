package com.lcstore.app.data.repository

import com.lcstore.app.data.remote.shoudji.ShoudjiApi
import com.lcstore.app.domain.model.download.DownloadMeta
import com.lcstore.app.domain.model.market.AppDetail
import com.lcstore.app.domain.model.market.MarketAppInfo
import com.lcstore.app.domain.model.market.SearchPage
import com.lcstore.app.domain.repository.InstalledPackagesRepository
import com.lcstore.app.domain.repository.ShoudjiRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal class ShoudjiRepositoryImpl(
    private val api: ShoudjiApi,
    private val installedPackages: InstalledPackagesRepository,
) : ShoudjiRepository {

    override suspend fun search(keyword: String, page: Int): SearchPage = withContext(Dispatchers.Default) {
        api.search(keyword, page)
    }

    override suspend fun appDetail(appId: Long, packageName: String): AppDetail = withContext(Dispatchers.Default) {
        val detail = api.appDetail(appId, packageName)
        val installed = runCatching {
            installedPackages.installedPackage(detail.app.packageName)
        }.getOrNull()

        if (installed == null) {
            detail
        } else {
            detail.copy(app = detail.app.withShoudjiInstalled(installed))
        }
    }

    override suspend fun downloadMeta(app: MarketAppInfo): DownloadMeta = withContext(Dispatchers.Default) {
        api.downloadMeta(app)
    }
}

private fun MarketAppInfo.withShoudjiInstalled(
    installed: com.lcstore.app.domain.model.installed.InstalledPackage,
): MarketAppInfo = copy(
    isSystemApp = installed.isSystemApp,
    installedVersionName = installed.versionName,
    installedVersionCode = installed.versionCode,
    installedOldApkHash = installed.oldApkHash,
    installedBaseApkPath = installed.baseApkPath,
    installedSplits = installed.splits,
)
