package com.tba5854.notifier.notification

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.tba5854.notifier.MainActivity
import com.tba5854.notifier.R
import com.tba5854.notifier.models.job.JobStatus
import com.tba5854.notifier.models.job.JobType
import com.tba5854.notifier.models.job.TrainingJob
import com.tba5854.notifier.models.notif.NotifPriority
import com.tba5854.notifier.models.sdui.KvComponent
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class JobNotificationManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val manager = NotificationManagerCompat.from(context)

    private fun channelId(jobId: String) = "job_$jobId"

    private fun ensureChannel(jobId: String, jobName: String, running: Boolean) {
        val importance = if (running) NotificationManager.IMPORTANCE_LOW
                         else NotificationManager.IMPORTANCE_DEFAULT
        val channel = NotificationChannel(channelId(jobId), jobName, importance).apply {
            description = "Updates for $jobName"
            enableLights(true)
            enableVibration(false)
        }
        manager.createNotificationChannel(channel)
    }

    @SuppressLint("MissingPermission")
    fun fire(job: TrainingJob) {
        val notif = job.notif ?: run {
            android.util.Log.d("Notif", "fire(${job.jobId}) skipped — no notif block")
            return
        }
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED) {
            android.util.Log.w("Notif", "fire(${job.jobId}) skipped — no POST_NOTIFICATIONS permission")
            return
        }

        val isRunning = job.status == JobStatus.running || job.status == JobStatus.queued
        android.util.Log.d("Notif", "fire(${job.jobId}) status=${job.status} isRunning=$isRunning type=${job.type} dataSize=${job.data.size}")
        ensureChannel(job.jobId, job.name, isRunning)

        val isProgress = job.type == JobType.progress
        val builder = NotificationCompat.Builder(context, channelId(job.jobId))
            .setContentTitle(notif.title)
            .setContentText(notif.body)
            .setSmallIcon(iconResFor(notif.style.icon))
            .setColor(parseColor(notif.style.color))
            .setColorized(true)
            .setPriority(priorityFor(notif.style.priority))
            .setOngoing(isRunning)
            .setSilent(notif.style.silent)
            .setAutoCancel(!isRunning)
            .setContentIntent(detailPendingIntent(job.jobId))
            .setOnlyAlertOnce(isProgress || notif.style.silent)

        val kvData = job.data.filterIsInstance<KvComponent>().firstOrNull()?.data
        val epoch = kvData?.get("epoch")?.content?.toIntOrNull()
        val total = kvData?.get("total_epochs")?.content?.toIntOrNull()

        if (job.type == JobType.progress) {
            if (epoch != null && total != null) {
                builder.setProgress(total, epoch, false)
            } else {
                builder.setProgress(0, 0, true)
            }
        } else {
            builder.setProgress(0, 0, false)
        }

        // Expanded: body + all KV pairs line by line
        val expandedLines = buildString {
            append(notif.body)
            if (!kvData.isNullOrEmpty()) {
                append("\n\n")
                kvData.entries.take(8).forEach { (k, v) ->
                    append("$k  ${v.content}\n")
                }
            }
        }.trimEnd()

        builder.setStyle(
            NotificationCompat.BigTextStyle()
                .bigText(expandedLines)
                .setBigContentTitle(notif.title)
                .setSummaryText(job.name)
        )

        manager.notify(job.jobId, job.jobId.hashCode(), builder.build())
    }

    fun cancel(jobId: String) {
        manager.cancel(jobId, jobId.hashCode())
    }

    private fun detailPendingIntent(jobId: String): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("job_id", jobId)
        }
        return PendingIntent.getActivity(
            context,
            jobId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun importanceFor(priority: NotifPriority): Int = when (priority) {
        NotifPriority.low     -> NotificationManager.IMPORTANCE_LOW
        NotifPriority.default -> NotificationManager.IMPORTANCE_DEFAULT
        NotifPriority.high    -> NotificationManager.IMPORTANCE_HIGH
        NotifPriority.max     -> NotificationManager.IMPORTANCE_MAX
    }

    private fun priorityFor(priority: NotifPriority): Int = when (priority) {
        NotifPriority.low     -> NotificationCompat.PRIORITY_LOW
        NotifPriority.default -> NotificationCompat.PRIORITY_DEFAULT
        NotifPriority.high    -> NotificationCompat.PRIORITY_HIGH
        NotifPriority.max     -> NotificationCompat.PRIORITY_MAX
    }

    private fun iconResFor(icon: String): Int = when (icon) {
        "ic_sync"         -> R.drawable.ic_sync
        "ic_check_circle" -> R.drawable.ic_check_circle
        "ic_error"        -> R.drawable.ic_error
        "ic_warning"      -> R.drawable.ic_warning
        "ic_pause"        -> R.drawable.ic_pause
        "ic_cancel"       -> R.drawable.ic_cancel
        else              -> R.drawable.ic_notifications
    }

    private fun parseColor(hex: String): Int = try {
        Color.parseColor(hex)
    } catch (e: IllegalArgumentException) {
        Color.parseColor("#2196F3")
    }
}
