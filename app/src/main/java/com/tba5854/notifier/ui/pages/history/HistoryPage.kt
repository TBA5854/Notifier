package com.tba5854.notifier.ui.pages.history

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tba5854.notifier.models.sdui.ComponentStyle
import com.tba5854.notifier.models.sdui.KvComponent
import com.tba5854.notifier.ui.components.KVCard
import kotlinx.serialization.json.JsonPrimitive
import java.text.SimpleDateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryPage(viewModel: HistoryViewModel) {
    val state by viewModel.state.collectAsState()

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(title = { Text("Job History") })
        }
    ) { padding ->
        LazyColumn(
            contentPadding = padding,
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            items(state.jobs) { job ->
                KVCard(
                    component = KvComponent(
                        title = job.name,
                        style = ComponentStyle.DEFAULT,
                        data = mapOf(
                            "Status"   to JsonPrimitive(job.status.name),
                            "Finished" to JsonPrimitive(
                                SimpleDateFormat("MMM dd, HH:mm").format(Date(job.timestamp * 1000))
                            )
                        )
                    )
                )
            }
        }
    }
}
