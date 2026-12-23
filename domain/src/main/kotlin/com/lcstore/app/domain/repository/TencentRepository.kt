package com.lcstore.app.domain.repository

import com.lcstore.app.domain.model.download.DownloadMeta
import com.lcstore.app.domain.model.market.AppComments
import com.lcstore.app.domain.model.market.AppDetail
import com.lcstore.app.domain.model.market.MarketAppInfo
import com.lcstore.app.domain.model.market.SearchPage
import com.lcstore.app.domain.model.update.ManualUpdateRequest
import com.lcstore.app.domain.model.update.ManualUpdateResult

/** 应用宝官网搜索及腾讯原生应用元数据接口。 */
interface TencentRepository {
    suspend fun search(keyword: String, page: Int = 0): SearchPage
    suspend fun appDetail(packageName: String): AppDetail
    suspend fun appComments(app: MarketAppInfo): AppComments
    suspend fun downloadMeta(app: MarketAppInfo): DownloadMeta
    suspend fun checkUpdates(): List<MarketAppInfo>
    suspend fun checkManualUpdate(request: ManualUpdateRequest): ManualUpdateResult
}
