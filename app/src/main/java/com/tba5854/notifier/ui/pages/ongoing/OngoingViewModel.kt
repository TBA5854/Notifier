package com.tba5854.notifier.ui.pages.ongoing

import androidx.lifecycle.viewModelScope
import com.tba5854.notifier.models.job.JobDto
import com.tba5854.notifier.models.job.JobPriority
import com.tba5854.notifier.models.job.JobStatus
import com.tba5854.notifier.models.job.JobType
import com.tba5854.notifier.models.job.TrainingJob
import com.tba5854.notifier.models.job.TrainingJobEntity
import com.tba5854.notifier.models.notif.NotifPayload
import com.tba5854.notifier.models.sdui.SduiComponent
import com.tba5854.notifier.mvi.BaseViewModel
import com.tba5854.notifier.mvi.MviIntent
import com.tba5854.notifier.mvi.MviSideEffect
import com.tba5854.notifier.mvi.MviState
import com.tba5854.notifier.network.JobRepository
import com.tba5854.notifier.notification.JobNotificationManager
import com.tba5854.notifier.storage.JobDao
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromJsonElement
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

data class OngoingUiState(
    val jobs: List<TrainingJob> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
) : MviState

sealed class OngoingIntent : MviIntent {
    object Refresh : OngoingIntent()
    object DismissError : OngoingIntent()
}

sealed class OngoingSideEffect : MviSideEffect {
    data class ShowToast(val message: String) : OngoingSideEffect()
}

@HiltViewModel
class OngoingViewModel @Inject constructor(
    private val repository: JobRepository,
    private val jobDao: JobDao,
    private val notifManager: JobNotificationManager
) : BaseViewModel<OngoingUiState, OngoingIntent, OngoingSideEffect>(
    initialState = OngoingUiState(isLoading = true)
) {
    private val json = Json { ignoreUnknownKeys = true }
    private var pollerJob: Job? = null

    init {
        observeDb()
        launchForegroundPoller()
    }

    override fun handleIntent(intent: OngoingIntent) {
        when (intent) {
            is OngoingIntent.Refresh -> {
                pollerJob?.cancel()
                launchForegroundPoller()
            }
            is OngoingIntent.DismissError -> setState { copy(error = null) }
        }
    }

    private fun observeDb() {
        viewModelScope.launch {
            jobDao.getOngoingJobs().collectLatest { entities ->
                setState { copy(jobs = entities.map { it.toDomain() }, isLoading = false) }
            }
        }
    }

    private fun launchForegroundPoller() {
        pollerJob = viewModelScope.launch {
            while (true) {
                try {
                    val remote = repository.fetchAll()
                    val localMap = jobDao.getAllJobs().first().associateBy { it.jobId }
                    remote.forEach { dto ->
                        val cached = localMap[dto.jobId]
                        val isNew = cached == null
                        val isUpdated = cached != null && dto.timestamp > cached.timestamp
                        val statusChanged = cached?.status != dto.status
                        android.util.Log.d("Poller", "job=${dto.jobId} isNew=$isNew isUpdated=$isUpdated statusChanged=$statusChanged notif=${dto.notif != null}")
                        if (isNew || isUpdated) {
                            jobDao.upsert(dto.toEntity())
                            val job = dto.toDomain()
                            if (job.notif != null && (isNew || statusChanged || dto.type == "error")) {
                                if (statusChanged) notifManager.cancel(dto.jobId)
                                notifManager.fire(job)
                            } else if (job.notif != null && dto.type == "progress") {
                                notifManager.fire(job)
                            }
                        }
                    }
                    val minInterval = remote
                        .filter { it.status in setOf("running", "queued", "paused") }
                        .mapNotNull { it.pollTime.takeIf { t -> t > 0 } }
                        .minOrNull()
                        ?: 60
                    delay(minInterval.seconds)
                } catch (e: Exception) {
                    if (e is kotlinx.coroutines.CancellationException) throw e
                    setState { copy(error = e.message) }
                    delay(30.seconds)
                }
            }
        }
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
        data = runCatching {
            json.decodeFromString<List<com.tba5854.notifier.models.sdui.SduiComponentDto>>(dataJson)
                .mapNotNull { it.toSdui() }
        }.onFailure { e ->
            android.util.Log.e("OngoingViewModel", "Failed to decode SDUI components: ${e.message}", e)
        }.getOrDefault(emptyList())
    )

    private fun JobDto.toDomain() = TrainingJob(
        jobId = jobId,
        experimentId = experimentId,
        name = name,
        priority = runCatching { JobPriority.valueOf(priority) }.getOrDefault(JobPriority.default),
        tags = tags,
        timestamp = timestamp,
        status = runCatching { JobStatus.valueOf(status) }.getOrDefault(JobStatus.queued),
        type = runCatching { JobType.valueOf(type) }.getOrDefault(JobType.progress),
        pollTime = pollTime,
        notif = notif?.let { n ->
            com.tba5854.notifier.models.notif.NotifPayload(
                title = n.title, body = n.body,
                style = com.tba5854.notifier.models.notif.NotifStyle(
                    priority = runCatching { com.tba5854.notifier.models.notif.NotifPriority.valueOf(n.style.priority) }
                        .getOrDefault(com.tba5854.notifier.models.notif.NotifPriority.default),
                    ongoing = n.style.ongoing, silent = n.style.silent,
                    color = n.style.color, icon = n.style.icon
                )
            )
        },
        data = data.mapNotNull { it.toSdui() }
    )

    private fun com.tba5854.notifier.models.sdui.SduiComponentDto.toSdui(): SduiComponent? {
        val style = runCatching {
            com.tba5854.notifier.models.sdui.ComponentStyle.valueOf(this.style.uppercase())
        }.getOrDefault(com.tba5854.notifier.models.sdui.ComponentStyle.DEFAULT)
        return when (type) {
            "kv" -> {
                val map = runCatching {
                    json.decodeFromString<Map<String, kotlinx.serialization.json.JsonPrimitive>>(data.toString())
                }.getOrNull() ?: return null
                com.tba5854.notifier.models.sdui.KvComponent(title = title, style = style,
                    collapsible = collapsible, collapsedByDefault = collapsedByDefault, data = map)
            }
            "table" -> {
                val rows = runCatching {
                    json.decodeFromString<List<Map<String, kotlinx.serialization.json.JsonPrimitive>>>(data.toString())
                }.getOrNull() ?: return null
                com.tba5854.notifier.models.sdui.TableComponent(title = title, style = style,
                    collapsible = collapsible, collapsedByDefault = collapsedByDefault, data = rows)
            }
            "markdown" -> {
                val content = runCatching {
                    json.decodeFromString<String>(data.toString())
                }.getOrNull() ?: return null
                com.tba5854.notifier.models.sdui.MarkdownComponent(title = title, style = style,
                    collapsible = collapsible, collapsedByDefault = collapsedByDefault, data = content)
            }
            "plot" -> {
                val plotData = runCatching {
                    json.decodeFromString<com.tba5854.notifier.models.sdui.PlotData>(data.toString())
                }.getOrNull() ?: return null
                com.tba5854.notifier.models.sdui.PlotComponent(title = title, style = style,
                    collapsible = collapsible, collapsedByDefault = collapsedByDefault, data = plotData)
            }
            else -> null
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
        notifJson = notif?.let { json.encodeToString(com.tba5854.notifier.models.notif.NotifDto.serializer(), it) },
        dataJson = json.encodeToString(kotlinx.serialization.builtins.ListSerializer(com.tba5854.notifier.models.sdui.SduiComponentDto.serializer()), data)
    )
}
