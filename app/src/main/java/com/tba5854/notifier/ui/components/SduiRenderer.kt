package com.tba5854.notifier.ui.components

import androidx.compose.runtime.Composable
import com.tba5854.notifier.models.sdui.KvComponent
import com.tba5854.notifier.models.sdui.MarkdownComponent
import com.tba5854.notifier.models.sdui.PlotComponent
import com.tba5854.notifier.models.sdui.SduiComponent
import com.tba5854.notifier.models.sdui.TableComponent

@Composable
fun SduiRenderer(components: List<SduiComponent>) {
    components.forEach { component ->
        when (component) {
            is KvComponent       -> KVCard(component)
            is TableComponent    -> DataTable(component)
            is MarkdownComponent -> { /* TODO: markdown renderer */ }
            is PlotComponent     -> { /* TODO: image loader */ }
        }
    }
}
