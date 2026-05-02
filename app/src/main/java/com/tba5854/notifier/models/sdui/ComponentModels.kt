package com.tba5854.notifier.models.sdui

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonPrimitive

@Serializable
enum class ComponentStyle { DEFAULT, HIGHLIGHT, MUTED, DANGER }

@Serializable
sealed class SduiComponent {
    abstract val title: String
    abstract val style: ComponentStyle
    abstract val collapsible: Boolean
    abstract val collapsedByDefault: Boolean
}

@Serializable
@SerialName("kv")
data class KvComponent(
    override val title: String,
    override val style: ComponentStyle = ComponentStyle.DEFAULT,
    override val collapsible: Boolean = false,
    override val collapsedByDefault: Boolean = false,
    val data: Map<String, JsonPrimitive>
) : SduiComponent()

@Serializable
@SerialName("table")
data class TableComponent(
    override val title: String,
    override val style: ComponentStyle = ComponentStyle.DEFAULT,
    override val collapsible: Boolean = true,
    override val collapsedByDefault: Boolean = true,
    val data: List<Map<String, JsonPrimitive>>
) : SduiComponent()

@Serializable
@SerialName("markdown")
data class MarkdownComponent(
    override val title: String,
    override val style: ComponentStyle = ComponentStyle.MUTED,
    override val collapsible: Boolean = true,
    override val collapsedByDefault: Boolean = false,
    val data: String
) : SduiComponent()

@Serializable
@SerialName("plot")
data class PlotComponent(
    override val title: String,
    override val style: ComponentStyle = ComponentStyle.DEFAULT,
    override val collapsible: Boolean = false,
    override val collapsedByDefault: Boolean = false,
    val data: PlotData
) : SduiComponent()

@Serializable
data class PlotData(val url: String, val caption: String = "")
