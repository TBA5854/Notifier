package com.tba5854.notifier.network

import android.util.Log
import com.tba5854.notifier.models.job.JobDto
import eu.vendeli.rethis.ReThis
import eu.vendeli.rethis.command.serde.get
import eu.vendeli.rethis.command.serde.set
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

private val TERMINAL_STATUSES = setOf("done", "failed", "cancelled")
private const val REDIS_HOST = "redis-16764.c330.asia-south1-1.gce.cloud.redislabs.com"
private const val REDIS_PORT = 16764
private const val REDIS_USER = "default"
private const val REDIS_PASS = "7IN9L3RNSmfYR7Cq3Ud2172vDzBLrjoG"

@Singleton
class RedisJobRepository @Inject constructor() : JobRepository {

    private val redis: ReThis by lazy {
        Log.d("RedisRepo", "Creating ReThis: $REDIS_HOST:$REDIS_PORT")
        ReThis(REDIS_HOST, REDIS_PORT) {
            auth(REDIS_PASS.toCharArray(), REDIS_USER)
        }
    }

    override suspend fun fetchAll(): List<JobDto> = withContext(Dispatchers.IO) {
        Log.d("RedisRepo", "fetchAll()")
        try {
            val result = redis.get<List<JobDto>>("ml:jobs") ?: emptyList()
            Log.d("RedisRepo", "fetchAll() got ${result.size} jobs")
            result.forEachIndexed { i, job ->
                Log.d("RedisRepo", "  [$i] id=${job.jobId} name=${job.name} status=${job.status} type=${job.type}")
            }
            result
        } catch (e: Exception) {
            Log.e("RedisRepo", "fetchAll() failed: ${e::class.simpleName}: ${e.message}", e)
            emptyList()
        }
    }

    override suspend fun deleteCompleted(): String = withContext(Dispatchers.IO) {
        val active = fetchAll().filter { it.status !in TERMINAL_STATUSES }
        Log.d("RedisRepo", "deleteCompleted() keeping ${active.size} active jobs")
        redis.set<List<JobDto>>("ml:jobs", active).toString()
    }
}
