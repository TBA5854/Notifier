package com.tba5854.notifier.models.job

import com.tba5854.notifier.models.notif.NotifDto
import com.tba5854.notifier.models.sdui.SduiComponentDto
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class JobDto(
    @SerialName("job_id")        val jobId: String,
    @SerialName("experiment_id") val experimentId: String,
    val name: String,
    val priority: String,
    val tags: List<String>,
    val timestamp: Long,
    val status: String,
    val type: String,
    @SerialName("poll_time")     val pollTime: Int = 0,
    val notif: NotifDto? = null,
    val data: List<SduiComponentDto> = emptyList()
)
