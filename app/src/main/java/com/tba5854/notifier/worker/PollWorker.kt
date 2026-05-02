package com.tba5854.notifier.worker

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.hilt.work.HiltWorker
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.tba5854.notifier.models.job.JobDto
import com.tba5854.notifier.models.job.JobStatus
import com.tba5854.notifier.models.job.JobType
import com.tba5854.notifier.models.job.TrainingJobEntity
import com.tba5854.notifier.models.notif.NotifPriority
import com.tba5854.notifier.models.notif.NotifPayload
import com.tba5854.notifier.models.notif.NotifStyle
import com.tba5854.notifier.network.JobRepository
import com.tba5854.notifier.notification.JobNotificationManager
import com.tba5854.notifier.storage.JobDao
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.concurrent.TimeUnit

val KEY_LAST_POLL_INTERVAL  = intPreferencesKey("last_poll_interval")
val KEY_LAST_POLL_TIMESTAMP = longPreferencesKey("last_poll_timestamp")

private val ACTIVE_STATUSES   = setOf("running", "queued", "paused")
private val TERMINAL_STATUSES = setOf("done", "failed", "cancelled")
private const val WORK_NAME   = "poll_jobs"
private const val MIN_INTERVAL_SECONDS = 15 * 60L

@HiltWorker
class PollWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val repository: JobRepository,
    private val jobDao: JobDao,
    private val notifManager: JobNotificationManager,
    private val dataStore: DataStore<Preferences>
) : CoroutineWorker(context, params) {

    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun doWork(): Result {
        return try {
            val remote = repository.fetchAll()
            val local = jobDao.getAllJobs().first()

            processJobs(remote, local)
            repository.deleteCompleted()

            dataStore.updateData { prefs ->
                prefs.toMutablePreferences().apply {
                    set(KEY_LAST_POLL_TIMESTAMP, System.currentTimeMillis())
                }
            }

            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    private suspend fun processJobs(
        remote: List<JobDto>,
        local: List<TrainingJobEntity>
    ) {
        val localMap = local.associateBy { it.jobId }

        remote.forEach { dto ->
            val cached = localMap[dto.jobId]
            val isNew = cached == null
            val isUpdated = cached != null && dto.timestamp > cached.timestamp
            val statusChanged = cached?.status != dto.status

            if (isNew || isUpdated) {
                jobDao.upsert(dto.toEntity())

                val job = dto.toDomainForNotif()
                if (job.notif != null) {
                    if (isNew || statusChanged || dto.type == "error") {
                        if (statusChanged) notifManager.cancel(dto.jobId)
                        notifManager.fire(job)
                    } else if (dto.type == "progress") {
                        notifManager.fire(job)
                    }
                }
            }
        }
    }

    private fun JobDto.toEntity() = TrainingJobEntity(
        jobId = jobId,
        experimentId = experimentId,
        name = name,
        priority = priority,
        tagsJson = tags.joinToString(","),
        timestamp = timestamp,
        status = status,
        type = type,
        pollTime = pollTime,
        notifJson = notif?.let { json.encodeToString(it) },
        dataJson = json.encodeToString(data)
    )

    private fun JobDto.toDomainForNotif() = com.tba5854.notifier.models.job.TrainingJob(
        jobId = jobId,
        experimentId = experimentId,
        name = name,
        priority = runCatching { com.tba5854.notifier.models.job.JobPriority.valueOf(priority) }
            .getOrDefault(com.tba5854.notifier.models.job.JobPriority.default),
        tags = tags,
        timestamp = timestamp,
        status = runCatching { JobStatus.valueOf(status) }.getOrDefault(JobStatus.queued),
        type = runCatching { JobType.valueOf(type) }.getOrDefault(JobType.progress),
        pollTime = pollTime,
        notif = notif?.let { n ->
            NotifPayload(
                title = n.title,
                body = n.body,
                style = NotifStyle(
                    priority = runCatching { NotifPriority.valueOf(n.style.priority) }
                        .getOrDefault(NotifPriority.default),
                    ongoing = n.style.ongoing,
                    silent = n.style.silent,
                    color = n.style.color,
                    icon = n.style.icon
                )
            )
        },
        data = emptyList()
    )

    companion object {
        fun reschedule(context: Context, intervalSeconds: Long) {
            val request = PeriodicWorkRequestBuilder<PollWorker>(
                intervalSeconds, TimeUnit.SECONDS
            ).setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            ).build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.REPLACE,
                request
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }
}
