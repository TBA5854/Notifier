package com.tba5854.notifier.models.notif

import kotlinx.serialization.Serializable

@Serializable
enum class NotifPriority { low, default, high, max }

@Serializable
data class NotifPayload(
    val title: String,
    val body: String,
    val style: NotifStyle
)

@Serializable
data class NotifStyle(
    val priority: NotifPriority,
    val ongoing: Boolean,
    val silent: Boolean,
    val color: String,
    val icon: String
)
