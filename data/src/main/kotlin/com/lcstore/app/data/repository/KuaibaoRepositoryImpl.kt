package com.lcstore.app.data.repository

import com.lcstore.app.data.remote.kuaibao.KuaibaoApi
import com.lcstore.app.domain.model.download.DownloadMeta
import com.lcstore.app.domain.model.market.AppComments
import com.lcstore.app.domain.model.market.AppDetail
import com.lcstore.app.domain.model.market.MarketAppInfo
import com.lcstore.app.domain.model.market.SearchPage
import com.lcstore.app.domain.repository.KuaibaoRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal class KuaibaoRepositoryImpl(
    private val api: KuaibaoApi,
) : KuaibaoRepository {
    override suspend fun search(keyword: String, page: Int): SearchPage = withContext(Dispatchers.Default) {
        api.search(keyword, page)
    }

    override suspend fun appDetail(appId: Long): AppDetail = withContext(Dispatchers.Default) {
        api.appDetail(appId)
    }

    override suspend fun appComments(app: MarketAppInfo): AppComments = withContext(Dispatchers.Default) {
        api.appComments(app)
    }

    override suspend fun downloadMeta(app: MarketAppInfo): DownloadMeta = withContext(Dispatchers.Default) {
        api.downloadMeta(app)
    }
}
