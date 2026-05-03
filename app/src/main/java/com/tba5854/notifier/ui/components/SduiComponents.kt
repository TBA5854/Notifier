package com.tba5854.notifier.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.tba5854.notifier.models.sdui.*

// ── Style helpers ──────────────────────────────────────────────────────────

@Composable
fun ComponentStyle.containerColor(): Color = when (this) {
    ComponentStyle.HIGHLIGHT -> MaterialTheme.colorScheme.primaryContainer
    ComponentStyle.MUTED     -> MaterialTheme.colorScheme.surfaceContainerLow
    ComponentStyle.DANGER    -> MaterialTheme.colorScheme.errorContainer
    ComponentStyle.DEFAULT   -> MaterialTheme.colorScheme.surfaceContainer
}

@Composable
fun ComponentStyle.contentColor(): Color = when (this) {
    ComponentStyle.HIGHLIGHT -> MaterialTheme.colorScheme.onPrimaryContainer
    ComponentStyle.MUTED     -> MaterialTheme.colorScheme.onSurfaceVariant
    ComponentStyle.DANGER    -> MaterialTheme.colorScheme.onErrorContainer
    ComponentStyle.DEFAULT   -> MaterialTheme.colorScheme.onSurface
}

// ── Collapsible wrapper ────────────────────────────────────────────────────

@Composable
fun CollapsibleCard(
    title: String,
    style: ComponentStyle,
    collapsible: Boolean,
    collapsedByDefault: Boolean,
    content: @Composable ColumnScope.() -> Unit
) {
    var expanded by remember { mutableStateOf(!collapsedByDefault) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = style.containerColor(),
            contentColor   = style.contentColor()
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                if (collapsible) {
                    val rotation by animateFloatAsState(
                        targetValue = if (expanded) 180f else 0f,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "chevron"
                    )
                    IconButton(onClick = { expanded = !expanded }) {
                        Icon(
                            Icons.Default.KeyboardArrowDown,
                            contentDescription = if (expanded) "Collapse" else "Expand",
                            modifier = Modifier.rotate(rotation)
                        )
                    }
                }
            }
            AnimatedVisibility(
                visible = expanded || !collapsible,
                enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                exit  = shrinkVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut()
            ) {
                Column { content() }
            }
        }
    }
}

// ── KV Card ────────────────────────────────────────────────────────────────

@Composable
fun KVCard(component: KvComponent) {
    CollapsibleCard(
        title = component.title,
        style = component.style,
        collapsible = component.collapsible,
        collapsedByDefault = component.collapsedByDefault
    ) {
        Spacer(Modifier.height(8.dp))
        component.data.forEach { (key, value) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    key,
                    style = MaterialTheme.typography.labelMedium,
                    color = component.style.contentColor().copy(alpha = 0.7f)
                )
                Text(
                    value.content,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            HorizontalDivider(color = component.style.contentColor().copy(alpha = 0.1f), thickness = 0.5.dp)
        }
    }
}

// ── Table ──────────────────────────────────────────────────────────────────

@Composable
fun DataTable(component: TableComponent) {
    CollapsibleCard(
        title = component.title,
        style = component.style,
        collapsible = component.collapsible,
        collapsedByDefault = component.collapsedByDefault
    ) {
        if (component.data.isEmpty()) return@CollapsibleCard
        val headers = component.data.first().keys.toList()
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth()) {
            headers.forEach { header ->
                Text(
                    header,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = component.style.contentColor().copy(alpha = 0.6f),
                    textAlign = TextAlign.Center
                )
            }
        }
        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
        component.data.forEach { row ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                headers.forEach { header ->
                    Text(
                        row[header]?.content ?: "-",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

// ── Markdown ───────────────────────────────────────────────────────────────

@Composable
fun MarkdownBlock(component: MarkdownComponent) {
    CollapsibleCard(
        title = component.title,
        style = component.style,
        collapsible = component.collapsible,
        collapsedByDefault = component.collapsedByDefault
    ) {
        Spacer(Modifier.height(8.dp))
        component.data.lines().forEach { line ->
            when {
                line.startsWith("## ")  -> Text(
                    line.removePrefix("## "),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
                line.startsWith("### ") -> Text(
                    line.removePrefix("### "),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(vertical = 2.dp)
                )
                line.startsWith("- ")   -> Row(Modifier.padding(vertical = 2.dp)) {
                    Text("•  ", style = MaterialTheme.typography.bodyMedium)
                    Text(parseInline(line.removePrefix("- ")), style = MaterialTheme.typography.bodyMedium)
                }
                line.startsWith("> ")   -> Surface(
                    color = component.style.contentColor().copy(alpha = 0.08f),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
                ) {
                    Text(
                        line.removePrefix("> "),
                        style = MaterialTheme.typography.bodySmall,
                        fontStyle = FontStyle.Italic,
                        modifier = Modifier.padding(8.dp)
                    )
                }
                line == "---"           -> HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                line.isBlank()          -> Spacer(Modifier.height(4.dp))
                else                    -> Text(
                    parseInline(line),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(vertical = 2.dp)
                )
            }
        }
    }
}

private fun parseInline(text: String): AnnotatedString = buildAnnotatedString {
    val boldRegex = Regex("""\*\*(.+?)\*\*""")
    val codeRegex = Regex("""`(.+?)`""")
    var cursor = 0
    val combined = Regex("""\*\*(.+?)\*\*|`(.+?)`""")
    combined.findAll(text).forEach { match ->
        if (match.range.first > cursor) append(text.substring(cursor, match.range.first))
        when {
            match.value.startsWith("**") -> withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                append(match.groupValues[1])
            }
            match.value.startsWith("`")  -> withStyle(SpanStyle(
                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                fontSize = 13.sp,
                background = Color.Black.copy(alpha = 0.08f)
            )) {
                append(match.groupValues[2])
            }
        }
        cursor = match.range.last + 1
    }
    if (cursor < text.length) append(text.substring(cursor))
}

// ── Plot ───────────────────────────────────────────────────────────────────

@Composable
fun PlotViewer(component: PlotComponent) {
    CollapsibleCard(
        title = component.title,
        style = component.style,
        collapsible = component.collapsible,
        collapsedByDefault = component.collapsedByDefault
    ) {
        Spacer(Modifier.height(8.dp))
        AsyncImage(
            model = component.data.url,
            contentDescription = component.data.caption,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 300.dp),
            contentScale = ContentScale.FillWidth
        )
        if (component.data.caption.isNotBlank()) {
            Text(
                component.data.caption,
                style = MaterialTheme.typography.labelSmall,
                color = component.style.contentColor().copy(alpha = 0.6f),
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}
