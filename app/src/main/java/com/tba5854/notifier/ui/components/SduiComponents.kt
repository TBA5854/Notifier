package com.tba5854.notifier.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tba5854.notifier.models.sdui.ComponentStyle
import com.tba5854.notifier.models.sdui.KvComponent
import com.tba5854.notifier.models.sdui.TableComponent

@Composable
fun KVCard(component: KvComponent) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = component.style.containerColor()),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = component.title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(12.dp))
            component.data.forEach { (key, value) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(key, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(value.content, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            }
        }
    }
}

@Composable
fun DataTable(component: TableComponent) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = component.style.containerColor())
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = component.title, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            if (component.data.isNotEmpty()) {
                val headers = component.data.first().keys.toList()
                Row(Modifier.fillMaxWidth()) {
                    headers.forEach { header ->
                        Text(header, modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                component.data.forEach { row ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        headers.forEach { header ->
                            Text(row[header]?.content ?: "-", modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ComponentStyle.containerColor(): Color = when (this) {
    ComponentStyle.HIGHLIGHT -> MaterialTheme.colorScheme.primaryContainer
    ComponentStyle.MUTED     -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
    ComponentStyle.DANGER    -> MaterialTheme.colorScheme.errorContainer
    ComponentStyle.DEFAULT   -> MaterialTheme.colorScheme.surfaceVariant
}
