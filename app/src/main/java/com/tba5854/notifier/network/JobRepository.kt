package com.tba5854.notifier.network

import com.tba5854.notifier.models.job.JobDto

interface JobRepository {
    suspend fun fetchAll(): List<JobDto>
    suspend fun deleteCompleted(): String
}
