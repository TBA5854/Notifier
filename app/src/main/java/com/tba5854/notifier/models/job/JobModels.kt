package com.tba5854.notifier.models.job

import com.tba5854.notifier.models.notif.NotifPayload
import com.tba5854.notifier.models.sdui.SduiComponent

enum class JobPriority { low, default, high, max }
enum class JobStatus   { running, done, failed, queued, paused, cancelled }
enum class JobType     { progress, error, finished }

data class TrainingJob(
    val jobId: String,
    val experimentId: String,
    val name: String,
    val priority: JobPriority,
    val tags: List<String>,
    val timestamp: Long,
    val status: JobStatus,
    val type: JobType,
    val pollTime: Int,
    val notif: NotifPayload?,
    val data: List<SduiComponent>
)
