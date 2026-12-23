package com.lcstore.app.domain.repository

import com.lcstore.app.domain.model.preference.AppLanguage
import kotlinx.coroutines.flow.StateFlow

interface AppLanguageRepository {
    // 首次读到持久化设置前保持 null，避免界面以错误的语言启动。
    val language: StateFlow<AppLanguage?>

    fun setLanguage(language: AppLanguage)
}
