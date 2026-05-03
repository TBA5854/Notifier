package com.tba5854.notifier.utils

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore(name = "redis_prefs")

val KEY_REDIS_URL = stringPreferencesKey("redis_url")

@Singleton
class RedisPrefs @Inject constructor(
    @ApplicationContext private val context: Context
) {
    val redisUrl: Flow<String?> = context.dataStore.data.map { it[KEY_REDIS_URL] }

    suspend fun setRedisUrl(url: String) {
        context.dataStore.edit { it[KEY_REDIS_URL] = url }
    }

    suspend fun clearRedisUrl() {
        context.dataStore.edit { it.remove(KEY_REDIS_URL) }
    }
}
