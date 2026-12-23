package com.lcstore.app.domain.repository

import com.lcstore.app.domain.model.download.DownloadMeta
import com.lcstore.app.domain.model.market.AppCategory
import com.lcstore.app.domain.model.market.CategoryOption
import com.lcstore.app.domain.model.market.AppDetail
import com.lcstore.app.domain.model.market.MarketAppInfo
import com.lcstore.app.domain.model.market.SearchPage
import com.lcstore.app.domain.model.today.TodayArticle
import com.lcstore.app.domain.model.today.TodayFeedPage
import com.lcstore.app.domain.model.update.ManualUpdateRequest
import com.lcstore.app.domain.model.update.ManualUpdateResult

/** OPPO/HeyTap store operations. Kept separate so the common source gateway can provide fallbacks. */
interface OppoRepository {
    suspend fun search(keyword: String, page: Int = 0): SearchPage

    suspend fun categories(category: AppCategory): List<CategoryOption>

    suspend fun categoryApps(categoryId: String, page: Int = 0): SearchPage

    suspend fun appDetail(appId: Long, packageName: String, externalQuery: String? = null): AppDetail

    suspend fun downloadMeta(app: MarketAppInfo): DownloadMeta

    suspend fun downloadUpdateMeta(app: MarketAppInfo): DownloadMeta

    suspend fun checkUpdates(): List<MarketAppInfo>

    suspend fun checkManualUpdate(request: ManualUpdateRequest): ManualUpdateResult

    suspend fun beautyFeed(page: Int = 0, pageSize: Int = 10): TodayFeedPage

    suspend fun beautyArticle(snippetId: String): TodayArticle
}
