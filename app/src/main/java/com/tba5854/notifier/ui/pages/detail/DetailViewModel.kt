package com.tba5854.notifier.ui.pages.detail

import androidx.lifecycle.ViewModel
import com.tba5854.notifier.models.job.JobPriority
import com.tba5854.notifier.models.job.JobStatus
import com.tba5854.notifier.models.job.JobType
import com.tba5854.notifier.models.job.TrainingJob
import com.tba5854.notifier.models.job.TrainingJobEntity
import com.tba5854.notifier.models.notif.NotifPayload
import com.tba5854.notifier.models.sdui.SduiComponent
import com.tba5854.notifier.storage.JobDao
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import javax.inject.Inject

data class DetailUiState(
    val job: TrainingJob? = null,
    val isLoading: Boolean = false
)

@HiltViewModel
class DetailViewModel @Inject constructor(
    private val jobDao: JobDao
) : ViewModel() {

    private val json = Json { ignoreUnknownKeys = true }

    fun getJobDetail(jobId: String): Flow<DetailUiState> =
        jobDao.getAllJobs().map { list ->
            DetailUiState(job = list.find { it.jobId == jobId }?.toDomain())
        }

    private fun TrainingJobEntity.toDomain() = TrainingJob(
        jobId = jobId,
        experimentId = experimentId,
        name = name,
        priority = runCatching { JobPriority.valueOf(priority) }.getOrDefault(JobPriority.default),
        tags = tagsJson.split(",").filter { it.isNotEmpty() },
        timestamp = timestamp,
        status = runCatching { JobStatus.valueOf(status) }.getOrDefault(JobStatus.queued),
        type = runCatching { JobType.valueOf(type) }.getOrDefault(JobType.progress),
        pollTime = pollTime,
        notif = notifJson?.let { runCatching { json.decodeFromString<NotifPayload>(it) }.getOrNull() },
        data = runCatching { json.decodeFromString<List<SduiComponent>>(dataJson) }.getOrDefault(emptyList())
    )
}
