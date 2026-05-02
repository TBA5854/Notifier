package com.tba5854.notifier.models.job

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "training_jobs")
data class TrainingJobEntity(
    @PrimaryKey val jobId: String,
    val experimentId: String,
    val name: String,
    val priority: String,
    val tagsJson: String,
    val timestamp: Long,
    val status: String,
    val type: String,
    val pollTime: Int,
    val notifJson: String?,
    val dataJson: String
)
