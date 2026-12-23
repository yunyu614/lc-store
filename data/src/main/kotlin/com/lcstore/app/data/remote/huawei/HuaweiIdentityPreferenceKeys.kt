package com.lcstore.app.data.remote.huawei

import com.lcstore.app.data.local.StringPreferenceKey

/** Huawei identities are isolated from Xiaomi and the shared editable device profile. */
internal object HuaweiIdentityPreferenceKeys {
    val InstallId = StringPreferenceKey("huawei_identity", "install_id")
}
