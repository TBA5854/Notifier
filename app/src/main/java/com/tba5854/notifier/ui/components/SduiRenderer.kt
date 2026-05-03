package com.tba5854.notifier.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.*
import androidx.compose.animation.*
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.ui.unit.dp
import com.tba5854.notifier.models.sdui.*
import kotlinx.coroutines.delay

@Composable
fun SduiRenderer(components: List<SduiComponent>) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        components.forEachIndexed { index, component ->
            var visible by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                delay(index * 80L)
                visible = true
            }
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn() + slideInVertically(
                    initialOffsetY = { it / 4 },
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                )
            ) {
                when (component) {
                    is KvComponent       -> KVCard(component)
                    is TableComponent    -> DataTable(component)
                    is MarkdownComponent -> MarkdownBlock(component)
                    is PlotComponent     -> PlotViewer(component)
                }
            }
        }
    }
}
