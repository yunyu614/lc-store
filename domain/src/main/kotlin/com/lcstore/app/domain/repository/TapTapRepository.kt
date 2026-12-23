package com.lcstore.app.domain.repository

import com.lcstore.app.domain.model.download.DownloadMeta
import com.lcstore.app.domain.model.market.AppComments
import com.lcstore.app.domain.model.market.AppDetail
import com.lcstore.app.domain.model.market.MarketAppInfo
import com.lcstore.app.domain.model.market.SearchPage
import com.lcstore.app.domain.model.today.TodayArticle
import com.lcstore.app.domain.model.today.TodayFeedPage
import com.lcstore.app.domain.model.update.ManualUpdateRequest
import com.lcstore.app.domain.model.update.ManualUpdateResult

enum class TapTapRanking { HOT, NEW, SELL }

/** TapTap anonymous source used for search, rankings, application details, downloads and updates. */
interface TapTapRepository {
    suspend fun search(keyword: String, page: Int = 0): SearchPage
    suspend fun ranking(type: TapTapRanking, page: Int = 0, pageSize: Int = 20): SearchPage
    suspend fun appDetail(appId: Long, packageName: String): AppDetail
    suspend fun appComments(app: MarketAppInfo): AppComments
    suspend fun todayFeed(page: Int = 0, pageSize: Int = 9): TodayFeedPage
    suspend fun todayArticle(rId: String): TodayArticle
    suspend fun downloadMeta(app: MarketAppInfo): DownloadMeta
    suspend fun downloadUpdateMeta(app: MarketAppInfo): DownloadMeta
    suspend fun checkUpdates(): List<MarketAppInfo>
    suspend fun checkManualUpdate(request: ManualUpdateRequest): ManualUpdateResult
}
