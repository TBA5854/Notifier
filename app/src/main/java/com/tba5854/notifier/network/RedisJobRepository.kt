package com.tba5854.notifier.network

import android.util.Log
import com.tba5854.notifier.models.job.JobDto
import com.tba5854.notifier.utils.RedisPrefs
import eu.vendeli.rethis.ReThis
import eu.vendeli.rethis.command.serde.get
import eu.vendeli.rethis.command.serde.set
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

private val TERMINAL_STATUSES = setOf("done", "failed", "cancelled")

sealed class RedisResult<out T> {
    data class Success<T>(val data: T) : RedisResult<T>()
    data class Error(val message: String) : RedisResult<Nothing>()
}

@Singleton
class RedisJobRepository @Inject constructor(
    private val prefs: RedisPrefs
) : JobRepository {

    private var redis: ReThis? = null
    private var lastUrl: String? = null

    private suspend fun client(): ReThis {
        val url = prefs.redisUrl.first()
            ?: error("No Redis URL configured")
        if (redis == null || url != lastUrl) {
            Log.d("RedisRepo", "Creating ReThis for $url")
            redis = ReThis(url)
            lastUrl = url
        }
        return redis!!
    }

    suspend fun testConnection(url: String): RedisResult<Unit> = withContext(Dispatchers.IO) {
        try {
            Log.d("RedisRepo", "testConnection($url)")
            val r = ReThis(url)
            r.get<String>("ml:jobs")
            Log.d("RedisRepo", "testConnection OK")
            RedisResult.Success(Unit)
        } catch (e: Exception) {
            Log.e("RedisRepo", "testConnection failed: ${e.message}", e)
            RedisResult.Error(e.message ?: "Connection failed")
        }
    }

    override suspend fun fetchAll(): List<JobDto> = withContext(Dispatchers.IO) {
        Log.d("RedisRepo", "fetchAll()")
        val result = client().get<List<JobDto>>("ml:jobs") ?: emptyList()
        Log.d("RedisRepo", "fetchAll() got ${result.size} jobs")
        result.forEachIndexed { i, job ->
            Log.d("RedisRepo", "  [$i] id=${job.jobId} name=${job.name} status=${job.status}")
        }
        result
    }

    override suspend fun deleteCompleted(): String = withContext(Dispatchers.IO) {
        val active = fetchAll().filter { it.status !in TERMINAL_STATUSES }
        Log.d("RedisRepo", "deleteCompleted() keeping ${active.size} active jobs")
        client().set<List<JobDto>>("ml:jobs", active).toString()
    }
}
