package com.tba5854.notifier.models.sdui

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class SduiComponentDto(
    val type: String,
    val title: String,
    val style: String = "default",
    val collapsible: Boolean = false,
    @SerialName("collapsed_by_default") val collapsedByDefault: Boolean = false,
    val data: JsonElement
)
