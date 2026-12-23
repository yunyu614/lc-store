package com.lcstore.app.domain.repository

import com.lcstore.app.domain.model.market.AppSource
import com.lcstore.app.domain.model.today.TodayFeedPage

interface DiscoveryRepository {
    suspend fun feed(source: AppSource, page: Int): TodayFeedPage
}
