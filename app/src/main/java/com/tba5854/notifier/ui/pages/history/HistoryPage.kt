package com.tba5854.notifier.ui.pages.history

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tba5854.notifier.models.job.JobStatus
import com.tba5854.notifier.models.job.TrainingJob
import com.tba5854.notifier.models.sdui.KvComponent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryPage(viewModel: HistoryViewModel, onJobClick: (String) -> Unit = {}) {
    val state by viewModel.state.collectAsState()
    var showNoDataDialog by remember { mutableStateOf(false) }

    if (showNoDataDialog) {
        AlertDialog(
            onDismissRequest = { showNoDataDialog = false },
            title = { Text("No data") },
            text = { Text("This job has no stored components.") },
            confirmButton = {
                TextButton(onClick = { showNoDataDialog = false }) { Text("OK") }
            }
        )
    }

    Scaffold(
        topBar = {
            LargeTopAppBar(
                title = { Text("History") },
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            )
        }
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp,
                top = padding.calculateTopPadding(),
                bottom = padding.calculateBottomPadding() + 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(state.jobs) { job ->
                HistoryJobCard(
                    job = job,
                    onClick = {
                        if (job.data.isEmpty()) showNoDataDialog = true
                        else onJobClick(job.jobId)
                    }
                )
            }
        }
    }
}

@Composable
private fun HistoryJobCard(job: TrainingJob, onClick: () -> Unit) {
    val kvComponents = job.data.filterIsInstance<KvComponent>()
    var accuracy: String? = null
    var f1: String? = null
    
    kvComponents.forEach { kv ->
        if (accuracy == null) accuracy = kv.data["Accuracy"]?.content ?: kv.data["accuracy"]?.content ?: kv.data["val_accuracy"]?.content ?: kv.data["acc"]?.content
        if (f1 == null) f1 = kv.data["F1"]?.content ?: kv.data["f1"]?.content ?: kv.data["f1_macro"]?.content ?: kv.data["F1 Score"]?.content
    }

    val (labelColor, statusLabel) = when (job.status) {
        JobStatus.done      -> Pair(MaterialTheme.colorScheme.tertiary, "Done")
        JobStatus.failed    -> Pair(MaterialTheme.colorScheme.error, "Failed")
        JobStatus.cancelled -> Pair(MaterialTheme.colorScheme.onSurfaceVariant, "Cancelled")
        else                -> Pair(MaterialTheme.colorScheme.primary, job.status.name)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(job.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(2.dp))
                    Text(job.experimentId, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = labelColor.copy(alpha = 0.15f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, labelColor.copy(alpha = 0.3f))
                ) {
                    Text(
                        text = statusLabel.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = labelColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (job.tags.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    job.tags.forEach { tag ->
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ) {
                            Text(
                                text = tag.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left: Accuracy
                Column(horizontalAlignment = Alignment.Start) {
                    if (accuracy != null) {
                        Text(accuracy!!, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Text("Accuracy", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                // Center: Date
                Text(
                    SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()).format(Date(job.timestamp * 1000)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Right: F1 Score
                Column(horizontalAlignment = Alignment.End) {
                    if (f1 != null) {
                        Text(f1!!, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Text("F1 Score", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
