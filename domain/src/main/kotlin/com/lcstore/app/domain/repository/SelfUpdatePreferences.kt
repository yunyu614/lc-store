package com.lcstore.app.domain.repository

import kotlinx.coroutines.flow.Flow

/** LCStore 自身更新的偏好。 */
interface SelfUpdatePreferences {
    /** 启动应用时静默检查 GitHub Releases，发现新版本才提示。 */
    val checkOnLaunch: Flow<Boolean>
    suspend fun setCheckOnLaunch(enabled: Boolean)
}
