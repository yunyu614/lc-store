package com.lcstore.app.data.remote.xiaomi.platform

internal interface XiaomiDeviceIdentityDataSource {
    suspend fun identity(): XiaomiDeviceIdentity
}
