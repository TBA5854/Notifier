package com.tba5854.notifier.models.notif

import kotlinx.serialization.Serializable

@Serializable
data class NotifDto(
    val title: String,
    val body: String,
    val style: NotifStyleDto
)

@Serializable
data class NotifStyleDto(
    val priority: String,
    val ongoing: Boolean,
    val silent: Boolean,
    val color: String,
    val icon: String
)
