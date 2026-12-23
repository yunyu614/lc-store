package com.lcstore.app.data.store

import com.lcstore.app.data.local.BooleanPreferenceKey
import com.lcstore.app.data.local.PreferencesDataSource
import com.lcstore.app.domain.repository.SelfUpdatePreferences
import kotlinx.coroutines.flow.Flow

internal class SelfUpdatePreferencesRepositoryImpl(private val preferences: PreferencesDataSource) : SelfUpdatePreferences {
    private val key = BooleanPreferenceKey("features", "self_update_on_launch")

    override val checkOnLaunch: Flow<Boolean> = preferences.observe(key)

    override suspend fun setCheckOnLaunch(enabled: Boolean) = preferences.put(key, enabled)
}
