package com.tba5854.notifier.ui.pages.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tba5854.notifier.models.job.JobPriority
import com.tba5854.notifier.models.job.JobStatus
import com.tba5854.notifier.models.job.JobType
import com.tba5854.notifier.models.job.TrainingJob
import com.tba5854.notifier.models.job.TrainingJobEntity
import com.tba5854.notifier.models.notif.NotifPayload
import com.tba5854.notifier.models.sdui.SduiComponent
import com.tba5854.notifier.storage.JobDao
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromJsonElement
import javax.inject.Inject

data class HistoryUiState(
    val jobs: List<TrainingJob> = emptyList(),
    val isLoading: Boolean = false
)

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val jobDao: JobDao
) : ViewModel() {

    private val json = Json { ignoreUnknownKeys = true }

    val state: StateFlow<HistoryUiState> = jobDao.getHistoryJobs()
        .map { entities -> HistoryUiState(jobs = entities.map { it.toDomain() }) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = HistoryUiState(isLoading = true)
        )

    private fun TrainingJobEntity.toDomain() = TrainingJob(
        jobId = jobId,
        experimentId = experimentId,
        name = name,
        priority = runCatching { JobPriority.valueOf(priority) }.getOrDefault(JobPriority.default),
        tags = tagsJson.split(",").filter { it.isNotEmpty() },
        timestamp = timestamp,
        status = runCatching { JobStatus.valueOf(status) }.getOrDefault(JobStatus.done),
        type = runCatching { JobType.valueOf(type) }.getOrDefault(JobType.finished),
        pollTime = pollTime,
        notif = notifJson?.let { runCatching { json.decodeFromString<NotifPayload>(it) }.getOrNull() },
        data = runCatching {
            json.decodeFromString<List<com.tba5854.notifier.models.sdui.SduiComponentDto>>(dataJson)
                .mapNotNull { it.toSdui() }
        }.onFailure { e ->
            android.util.Log.e("HistoryViewModel", "Failed to decode SDUI components: ${e.message}\nDataJson: $dataJson", e)
        }.getOrDefault(emptyList())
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
}
