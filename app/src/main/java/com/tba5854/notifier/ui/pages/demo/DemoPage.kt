package com.tba5854.notifier.ui.pages.demo

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tba5854.notifier.models.sdui.*
import com.tba5854.notifier.ui.components.SduiRenderer
import kotlinx.serialization.json.JsonPrimitive

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DemoPage() {
    val components: List<SduiComponent> = listOf(
        KvComponent(
            title = "Progress",
            style = ComponentStyle.DEFAULT,
            collapsible = true,
            collapsedByDefault = false,
            data = mapOf(
                "epoch"        to JsonPrimitive(12),
                "total_epochs" to JsonPrimitive(50),
                "loss"         to JsonPrimitive(0.21),
                "f1_macro"     to JsonPrimitive(0.83),
                "eta"          to JsonPrimitive("14m 32s"),
            )
        ),
        KvComponent(
            title = "Highlight Card",
            style = ComponentStyle.HIGHLIGHT,
            collapsible = false,
            collapsedByDefault = false,
            data = mapOf(
                "best_val_loss" to JsonPrimitive(0.17),
                "lr"            to JsonPrimitive("1e-4"),
            )
        ),
        KvComponent(
            title = "Danger Card",
            style = ComponentStyle.DANGER,
            collapsible = false,
            collapsedByDefault = false,
            data = mapOf(
                "gpu_temp"    to JsonPrimitive("91°C"),
                "memory_used" to JsonPrimitive("23.4 GB"),
            )
        ),
        TableComponent(
            title = "Per-class F1",
            style = ComponentStyle.DEFAULT,
            collapsible = true,
            collapsedByDefault = true,
            data = listOf(
                mapOf("class" to JsonPrimitive("cat"),  "precision" to JsonPrimitive(0.92), "recall" to JsonPrimitive(0.88), "f1" to JsonPrimitive(0.90)),
                mapOf("class" to JsonPrimitive("dog"),  "precision" to JsonPrimitive(0.89), "recall" to JsonPrimitive(0.94), "f1" to JsonPrimitive(0.91)),
                mapOf("class" to JsonPrimitive("bird"), "precision" to JsonPrimitive(0.76), "recall" to JsonPrimitive(0.81), "f1" to JsonPrimitive(0.78)),
            )
        ),
        MarkdownComponent(
            title = "Notes",
            style = ComponentStyle.MUTED,
            collapsible = true,
            collapsedByDefault = false,
            data = "## Summary\n- Converged at epoch 38\n- No overfitting observed\n\n**Next:** try `lr=1e-4`\n\n> val loss stable after epoch 30\n\n---\n\nModel looks solid."
        ),
        PlotComponent(
            title = "Confusion Matrix",
            style = ComponentStyle.DEFAULT,
            collapsible = false,
            collapsedByDefault = false,
            data = PlotData(
                url = "https://media.geeksforgeeks.org/wp-content/uploads/20240617232508/normalized-confusion-matrix.png",
                caption = "Validation set — epoch 38"
            )
        ),
    )

    Scaffold(
        topBar = {
            LargeTopAppBar(
                title = { Text("SDUI Demo") },
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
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
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item { SduiRenderer(components) }
        }
    }
}
