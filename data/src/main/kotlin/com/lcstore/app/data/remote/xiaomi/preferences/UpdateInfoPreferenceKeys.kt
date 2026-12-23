package com.lcstore.app.data.remote.xiaomi.preferences

import com.lcstore.app.data.local.StringPreferenceKey

object UpdateInfoPreferenceKeys {
    private const val NS = "market_update_info"
    val InvalidSystemPackageHash = StringPreferenceKey(NS, "invalid_system_package_hash")
}
