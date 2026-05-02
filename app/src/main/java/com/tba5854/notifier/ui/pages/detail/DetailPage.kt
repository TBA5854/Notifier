package com.tba5854.notifier.ui.pages.detail

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tba5854.notifier.ui.components.SduiRenderer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailPage(jobId: String, viewModel: DetailViewModel, onBack: () -> Unit) {
    val state by viewModel.getJobDetail(jobId).collectAsState(initial = DetailUiState(isLoading = true))

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(state.job?.name ?: "Job Details") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        state.job?.let { job ->
            LazyColumn(
                contentPadding = padding,
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                item {
                    SduiRenderer(components = job.data)
                }
            }
        } ?: run {
            if (state.isLoading) {
                Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        }
    }
}
