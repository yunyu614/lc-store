package com.lcstore.app.domain.repository

import com.lcstore.app.domain.model.download.DownloadMeta
import com.lcstore.app.domain.model.market.AppDetail
import com.lcstore.app.domain.model.market.MarketAppInfo
import com.lcstore.app.domain.model.market.SearchPage

/** 7723游戏盒匿名只读接入：搜索、应用详情与官方 APK 下载（排除 UP 资源）。 */
interface Box7723Repository {
    suspend fun search(keyword: String, page: Int = 0): SearchPage
    suspend fun appDetail(appId: Long): AppDetail
    suspend fun downloadMeta(app: MarketAppInfo): DownloadMeta
}
