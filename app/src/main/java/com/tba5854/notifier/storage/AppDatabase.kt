package com.tba5854.notifier.storage

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.tba5854.notifier.models.job.TrainingJobEntity

@Database(entities = [TrainingJobEntity::class], version = 1, exportSchema = false)
@TypeConverters(JobConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract val jobDao: JobDao
}
