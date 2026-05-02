package com.tba5854.notifier.ui.pages.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsPage() {
    var apiUrl by remember { mutableStateOf("https://your-redis-cloud-rest-api.com") }
    var apiKey by remember { mutableStateOf("pk_**********") }
    var pollInterval by remember { mutableStateOf(15f) }
    var tagsToFilter by remember { mutableStateOf("training,eval") }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Settings") })
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text("API Configuration", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(16.dp))
            
            OutlinedTextField(
                value = apiUrl,
                onValueChange = { apiUrl = it },
                label = { Text("Redis API URL") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
            
            OutlinedTextField(
                value = apiKey,
                onValueChange = { apiKey = it },
                label = { Text("API Key") },
                modifier = Modifier.fillMaxWidth()
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            Text("Filters & Polling", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(16.dp))
            
            Text("Poll Interval: ${pollInterval.toInt()} minutes")
            Slider(
                value = pollInterval,
                onValueChange = { pollInterval = it },
                valueRange = 5f..60f,
                steps = 11
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = tagsToFilter,
                onValueChange = { tagsToFilter = it },
                label = { Text("Tags to show (comma separated)") },
                modifier = Modifier.fillMaxWidth()
            )
            
            Spacer(modifier = Modifier.height(32.dp))
            Button(
                onClick = { /* TODO: Save to Preferences */ },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large
            ) {
                Text("Save Configuration")
            }
        }
    }
}
