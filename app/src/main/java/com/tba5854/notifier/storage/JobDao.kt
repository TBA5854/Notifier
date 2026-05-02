package com.tba5854.notifier.storage

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.tba5854.notifier.models.job.TrainingJobEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface JobDao {
    @Query("SELECT * FROM training_jobs ORDER BY timestamp DESC")
    fun getAllJobs(): Flow<List<TrainingJobEntity>>

    @Query("SELECT * FROM training_jobs WHERE status IN ('running','queued','paused') ORDER BY timestamp DESC")
    fun getOngoingJobs(): Flow<List<TrainingJobEntity>>

    @Query("SELECT * FROM training_jobs WHERE status IN ('done','failed','cancelled') ORDER BY timestamp DESC")
    fun getHistoryJobs(): Flow<List<TrainingJobEntity>>

    @Query("SELECT * FROM training_jobs WHERE jobId = :jobId")
    suspend fun getById(jobId: String): TrainingJobEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(job: TrainingJobEntity)

    @Query("DELETE FROM training_jobs WHERE jobId = :jobId")
    suspend fun delete(jobId: String)
}
