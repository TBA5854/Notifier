package com.tba5854.notifier.ui.pages.ongoing

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tba5854.notifier.models.job.JobStatus
import com.tba5854.notifier.models.job.TrainingJob
import com.tba5854.notifier.models.sdui.KvComponent
import com.tba5854.notifier.ui.components.SduiRenderer
import androidx.compose.material3.CircularWavyProgressIndicator

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Suppress("OPT_IN_USAGE")
@Composable
fun OngoingPage(viewModel: OngoingViewModel, onJobClick: (String) -> Unit = {}) {
    val state by viewModel.state.collectAsState()

    if (state.error != null) {
        AlertDialog(
            onDismissRequest = { viewModel.sendIntent(OngoingIntent.DismissError) },
            title = { Text("Connection error") },
            text = { Text(state.error!!) },
            confirmButton = {
                TextButton(onClick = { viewModel.sendIntent(OngoingIntent.DismissError) }) {
                    Text("Dismiss")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    viewModel.sendIntent(OngoingIntent.DismissError)
                    viewModel.sendIntent(OngoingIntent.Refresh)
                }) {
                    Text("Retry")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            LargeTopAppBar(
                title = { Text("Ongoing") },
                actions = {
                    IconButton(onClick = { viewModel.sendIntent(OngoingIntent.Refresh) }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                    }
                },
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            )
        }
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(
                top = padding.calculateTopPadding() + 12.dp,
                bottom = padding.calculateBottomPadding() + 12.dp,
                start = 16.dp,
                end = 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(state.jobs) { job ->
                OngoingJobCard(job = job, onJobClick = onJobClick)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class,
    ExperimentalMaterial3ExpressiveApi::class
)
@Suppress("OPT_IN_USAGE")
@Composable
fun OngoingJobCard(job: TrainingJob, onJobClick: (String) -> Unit = {}) {
    var expanded by remember { mutableStateOf(false) }

    val statusColor: Color = when (job.status) {
        JobStatus.running -> Color(0xFF6dd58c)
        JobStatus.queued -> Color(0xFFC1E8FF)
        JobStatus.paused -> Color(0xFFFFDF9E)
        else -> Color(0xFFCAC4D0)
    }

    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { if (job.data.isNotEmpty()) onJobClick(job.jobId) else expanded = !expanded }
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            Text(text = job.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = job.experimentId, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Status chip
                Surface(
                    color = statusColor.copy(alpha = 0.15f),
                    contentColor = statusColor,
                    shape = MaterialTheme.shapes.small,
                    border = androidx.compose.foundation.BorderStroke(1.dp, statusColor.copy(alpha = 0.3f))
                ) {
                    Text(
                        text = job.status.name.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        fontWeight = FontWeight.Bold
                    )
                }
                
                // Tags
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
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
            
            Spacer(modifier = Modifier.height(32.dp))
            
            // Progress Section
            val kvComponents = job.data.filterIsInstance<KvComponent>()
            var currentEpoch = 0
            var totalEpochs = 50 // Default for UI preview if not found
            var accuracy: String? = null
            var f1: String? = null
            
            // Try to extract from SDUI KV
            kvComponents.forEach { kv ->
                val epochStr = kv.data["Epoch"]?.content ?: kv.data["epoch"]?.content
                val maxEpochStr = kv.data["Max Epoch"]?.content ?: kv.data["max_epoch"]?.content ?: kv.data["Total Epochs"]?.content ?: kv.data["total_epochs"]?.content
                if (epochStr != null) currentEpoch = epochStr.toFloatOrNull()?.toInt() ?: currentEpoch
                if (maxEpochStr != null) totalEpochs = maxEpochStr.toFloatOrNull()?.toInt() ?: totalEpochs

                if (accuracy == null) accuracy = kv.data["Accuracy"]?.content ?: kv.data["accuracy"]?.content ?: kv.data["val_accuracy"]?.content ?: kv.data["acc"]?.content
                if (f1 == null) f1 = kv.data["F1"]?.content ?: kv.data["f1"]?.content ?: kv.data["f1_macro"]?.content ?: kv.data["F1 Score"]?.content
            }
            
            val progress = if (totalEpochs > 0) currentEpoch.toFloat() / totalEpochs else 0f
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left: Accuracy
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    if (accuracy != null) {
                        Text(accuracy!!, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Text("Accuracy", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                // Center: Wavy Bar
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(contentAlignment = Alignment.Center) {
                        CircularWavyProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.size(160.dp),
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${(progress * 100).toInt()}%",
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "epoch $currentEpoch / $totalEpochs",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Right: F1 Score
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    if (f1 != null) {
                        Text(f1!!, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Text("F1 Score", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            
            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 24.dp)) {
                    SduiRenderer(components = job.data)
                }
            }
        }
    }
}
