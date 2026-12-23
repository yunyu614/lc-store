package com.lcstore.app.data.repository

import com.lcstore.app.data.remote.kuaibao.KuaibaoApi
import com.lcstore.app.domain.model.market.AppSource
import com.lcstore.app.domain.model.today.TodayFeedPage
import com.lcstore.app.domain.repository.*

internal class DiscoveryRepositoryImpl(
    private val sources: MarketSourceRepository,
    private val kuaibao: KuaibaoApi,
) : DiscoveryRepository {
    override suspend fun feed(source: AppSource, page: Int): TodayFeedPage {
        require(source in RecommendationSources)
        return if (source == AppSource.KUAIBAO) kuaibao.recommendations(page)
        else sources.goldMiFeed(source, page)
    }
}
