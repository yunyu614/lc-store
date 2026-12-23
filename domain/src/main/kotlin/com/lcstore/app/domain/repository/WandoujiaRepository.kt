package com.lcstore.app.domain.repository

import com.lcstore.app.domain.model.download.DownloadMeta
import com.lcstore.app.domain.model.market.AppDetail
import com.lcstore.app.domain.model.market.HistoricalVersion
import com.lcstore.app.domain.model.market.HistoricalVersionPage
import com.lcstore.app.domain.model.market.MarketAppInfo
import com.lcstore.app.domain.model.market.SearchPage
import com.lcstore.app.domain.model.update.ManualUpdateRequest
import com.lcstore.app.domain.model.update.ManualUpdateResult

/** 豌豆荚匿名只读接入：搜索、详情、当前版本与历史版本下载。 */
interface WandoujiaRepository {
    suspend fun search(keyword: String, page: Int = 0): SearchPage
    suspend fun appDetail(appId: Long): AppDetail
    suspend fun downloadMeta(app: MarketAppInfo): DownloadMeta
    suspend fun checkUpdates(): List<MarketAppInfo>
    suspend fun checkManualUpdate(request: ManualUpdateRequest): ManualUpdateResult
    suspend fun historicalVersions(appId: Long, packageName: String, offset: Int = 0): HistoricalVersionPage
    fun historicalDownloadMeta(version: HistoricalVersion): DownloadMeta
}
