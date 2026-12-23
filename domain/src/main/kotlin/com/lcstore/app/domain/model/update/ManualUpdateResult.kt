package com.lcstore.app.domain.model.update

import com.lcstore.app.domain.model.market.MarketAppInfo

data class ManualUpdateResult(
    val status: ManualUpdateStatus,
    val app: MarketAppInfo? = null,
)
