## SDUI Component Schema

Every component in `data[]` follows this envelope:

```json
{
  "type": "kv" | "table" | "markdown" | "plot",
  "title": "string",
  "style": "default" | "highlight" | "muted" | "danger",
  "collapsible": true | false,
  "collapsed_by_default": true | false,
  "data": <type-specific>
}
```

---

### `kv` — Key Value Card
`data` is a flat dict, any keys, any numeric/string values:
```json
{
  "type": "kv",
  "title": "Progress",
  "style": "default",
  "collapsible": false,
  "collapsed_by_default": false,
  "data": {
    "epoch": 12,
    "total_epochs": 50,
    "loss": 0.21,
    "f1_macro": 0.83,
    "eta": "14m 32s"
  }
}
```

---

### `table` — Dynamic Table
`data` is array of dicts. Headers auto-derived from first object's keys. All rows must have same keys:
```json
{
  "type": "table",
  "title": "Per-class Results",
  "style": "default",
  "collapsible": true,
  "collapsed_by_default": true,
  "data": [
    { "class": "cat", "precision": 0.92, "recall": 0.88, "f1": 0.90 },
    { "class": "dog", "precision": 0.89, "recall": 0.94, "f1": 0.91 }
  ]
}
```

---

### `markdown` — Markdown Block
`data` is a plain string. Subset of MD supported:
```json
{
  "type": "markdown",
  "title": "Notes",
  "style": "muted",
  "collapsible": true,
  "collapsed_by_default": false,
  "data": "## Summary\n- Converged at epoch 38\n- No overfitting\n\n**Next:** try `lr=1e-4`\n\n> val loss stable after epoch 30"
}
```

Supported MD tokens: `##` `###` headings, `-` bullets, `**bold**`, `` `code` ``, `> blockquote`, `---` divider. Nothing else.

---

### `plot` — Image/Plot Viewer
`data` is an object with url + optional caption:
```json
{
  "type": "plot",
  "title": "Confusion Matrix",
  "style": "default",
  "collapsible": false,
  "collapsed_by_default": false,
  "data": {
    "url": "https://s3.amazonaws.com/bucket/cm_run042.png",
    "caption": "Validation set — epoch 38"
  }
}
```

---

## Android Compose Renderer

### Domain models

```kotlin
@Serializable
sealed class SduiComponent {
    abstract val title: String
    abstract val style: ComponentStyle
    abstract val collapsible: Boolean
    abstract val collapsedByDefault: Boolean
}

@Serializable
@SerialName("kv")
data class KvComponent(
    override val title: String,
    override val style: ComponentStyle = ComponentStyle.DEFAULT,
    override val collapsible: Boolean = false,
    override val collapsedByDefault: Boolean = false,
    val data: Map<String, JsonPrimitive>
) : SduiComponent()

@Serializable
@SerialName("table")
data class TableComponent(
    override val title: String,
    override val style: ComponentStyle = ComponentStyle.DEFAULT,
    override val collapsible: Boolean = true,
    override val collapsedByDefault: Boolean = true,
    val data: List<Map<String, JsonPrimitive>>
) : SduiComponent()

@Serializable
@SerialName("markdown")
data class MarkdownComponent(
    override val title: String,
    override val style: ComponentStyle = ComponentStyle.MUTED,
    override val collapsible: Boolean = true,
    override val collapsedByDefault: Boolean = false,
    val data: String
) : SduiComponent()

@Serializable
@SerialName("plot")
data class PlotComponent(
    override val title: String,
    override val style: ComponentStyle = ComponentStyle.DEFAULT,
    override val collapsible: Boolean = false,
    override val collapsedByDefault: Boolean = false,
    val data: PlotData
) : SduiComponent()

@Serializable
data class PlotData(val url: String, val caption: String = "")
```

---

### Style → M3 color mapping

```kotlin
@Composable
fun ComponentStyle.containerColor(): Color = when (this) {
    ComponentStyle.DEFAULT   -> MaterialTheme.colorScheme.surfaceContainer
    ComponentStyle.HIGHLIGHT -> MaterialTheme.colorScheme.primaryContainer
    ComponentStyle.MUTED     -> MaterialTheme.colorScheme.surfaceContainerLow
    ComponentStyle.DANGER    -> MaterialTheme.colorScheme.errorContainer
}

@Composable
fun ComponentStyle.contentColor(): Color = when (this) {
    ComponentStyle.DEFAULT   -> MaterialTheme.colorScheme.onSurface
    ComponentStyle.HIGHLIGHT -> MaterialTheme.colorScheme.onPrimaryContainer
    ComponentStyle.MUTED     -> MaterialTheme.colorScheme.onSurfaceVariant
    ComponentStyle.DANGER    -> MaterialTheme.colorScheme.onErrorContainer
}
```

---

### Collapsible wrapper

```kotlin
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
            contentColor = style.contentColor()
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
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                    )
                    IconButton(onClick = { expanded = !expanded }) {
                        Icon(
                            Icons.Default.KeyboardArrowDown,
                            contentDescription = null,
                            modifier = Modifier.rotate(rotation)
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = expanded || !collapsible,
                enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow))
                      + fadeIn(),
                exit  = shrinkVertically(spring(stiffness = Spring.StiffnessMediumLow))
                      + fadeOut()
            ) {
                Column { content() }
            }
        }
    }
}
```

---

### KV Card

```kotlin
@Composable
fun KvCard(component: KvComponent) {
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
            HorizontalDivider(
                color = component.style.contentColor().copy(alpha = 0.1f),
                thickness = 0.5.dp
            )
        }
    }
}
```

---

### Table

```kotlin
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
        // Header row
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
        // Data rows
        component.data.forEach { row ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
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
```

---

### Markdown Block

Custom minimal renderer — no library, native composables only:

```kotlin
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
                    Text(parseInline(line.removePrefix("- ")),
                        style = MaterialTheme.typography.bodyMedium)
                }
                line.startsWith("> ")   -> Surface(
                    color = component.style.contentColor().copy(alpha = 0.08f),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp)
                ) {
                    Text(
                        line.removePrefix("> "),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(8.dp),
                        fontStyle = FontStyle.Italic
                    )
                }
                line == "---"           -> HorizontalDivider(Modifier.padding(vertical = 6.dp))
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

// handles **bold** and `code` inline
fun parseInline(text: String): AnnotatedString = buildAnnotatedString {
    // parse bold and code spans — implement with regex + SpanStyle
}
```

---

### Plot Viewer

```kotlin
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
                .clip(MaterialTheme.shapes.large),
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
```

---

### Root renderer — staggered reveal

```kotlin
@Composable
fun SduiRenderer(components: List<SduiComponent>) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        components.forEachIndexed { index, component ->
            var visible by remember { mutableStateOf(false) }

            LaunchedEffect(Unit) {
                delay(index * 80L) // stagger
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
                    is KvComponent       -> KvCard(component)
                    is TableComponent    -> DataTable(component)
                    is MarkdownComponent -> MarkdownBlock(component)
                    is PlotComponent     -> PlotViewer(component)
                }
            }
        }
    }
}
```

---
## Notification System — Full Detail

---

### Schema recap

```json
"notif": {
  "title": "ResNet50 — Epoch 12/50",
  "body": "loss: 0.21 · f1: 0.83",
  "style": {
    "priority": "low",
    "ongoing": true,
    "silent": true,
    "color": "#2196F3",
    "icon": "ic_sync"
  }
}
```

---

### Domain model

```kotlin
@Serializable
data class NotifPayload(
    val title: String,
    val body: String,
    val style: NotifStyle
)

@Serializable
data class NotifStyle(
    val priority: NotifPriority,
    val ongoing: Boolean,
    val silent: Boolean,
    val color: String,
    val icon: String
)

enum class NotifPriority { low, default, high, max }
```

---

### Channel strategy

One channel per `job_id` — user can mute individual jobs from system settings:

```kotlin
class JobNotificationManager @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private val manager = NotificationManagerCompat.from(context)

    fun ensureChannel(jobId: String, jobName: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId(jobId),
                jobName,                              // shows in system settings
                importanceFor(NotifPriority.default)
            ).apply {
                description = "Updates for $jobName"
                enableLights(true)
                enableVibration(false)
            }
            manager.createNotificationChannel(channel)
        }
    }

    private fun channelId(jobId: String) = "job_$jobId"
}
```

---

### Priority → Android importance mapping

```kotlin
fun importanceFor(priority: NotifPriority): Int = when (priority) {
    NotifPriority.low     -> NotificationManagerCompat.IMPORTANCE_LOW
    NotifPriority.default -> NotificationManagerCompat.IMPORTANCE_DEFAULT
    NotifPriority.high    -> NotificationManagerCompat.IMPORTANCE_HIGH
    NotifPriority.max     -> NotificationManagerCompat.IMPORTANCE_MAX
}

fun priorityFor(priority: NotifPriority): Int = when (priority) {
    NotifPriority.low     -> NotificationCompat.PRIORITY_LOW
    NotifPriority.default -> NotificationCompat.PRIORITY_DEFAULT
    NotifPriority.high    -> NotificationCompat.PRIORITY_HIGH
    NotifPriority.max     -> NotificationCompat.PRIORITY_MAX
}
```

---

### Icon → drawable mapping

Icons are strings from schema — map to actual drawable res:

```kotlin
fun iconResFor(icon: String): Int = when (icon) {
    "ic_sync"         -> R.drawable.ic_sync
    "ic_check_circle" -> R.drawable.ic_check_circle
    "ic_error"        -> R.drawable.ic_error
    "ic_warning"      -> R.drawable.ic_warning
    "ic_pause"        -> R.drawable.ic_pause
    "ic_cancel"       -> R.drawable.ic_cancel
    else              -> R.drawable.ic_notifications   // fallback
}
```

Keep all these as 24dp vector drawables in `res/drawable`. Use Material Symbols — same icons you'd use in Compose.

---

### Tap → open job detail

```kotlin
fun detailPendingIntent(context: Context, jobId: String): PendingIntent {
    val intent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra("job_id", jobId)
    }
    return PendingIntent.getActivity(
        context,
        jobId.hashCode(),
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}
```

---

### Core fire function

```kotlin
@SuppressLint("MissingPermission")
fun fire(job: TrainingJob) {
    val notif = job.notifPayload   // deserialized from notifJson
    val style = notif.style
    val color = parseColor(style.color)

    ensureChannel(job.jobId, job.name)

    val builder = NotificationCompat.Builder(context, channelId(job.jobId))
        .setContentTitle(notif.title)
        .setContentText(notif.body)
        .setSmallIcon(iconResFor(style.icon))
        .setColor(color)
        .setColorized(true)                          // applies color to background
        .setPriority(priorityFor(style.priority))
        .setOngoing(style.ongoing)
        .setSilent(style.silent)
        .setAutoCancel(!style.ongoing)
        .setContentIntent(detailPendingIntent(context, job.jobId))
        .setOnlyAlertOnce(true)                      // no re-buzz on updates

    // progress type gets a determinate bar if epoch data available
    if (job.type == JobType.progress) {
        val epoch = job.epochFromMetrics()           // parse from dataJson
        val total = job.totalEpochsFromMetrics()
        if (epoch != null && total != null) {
            builder.setProgress(total, epoch, false)
        } else {
            builder.setProgress(0, 0, true)          // indeterminate
        }
    }

    manager.notify(job.jobId, job.jobId.hashCode(), builder.build())
}
```

---

### Color parsing

```kotlin
fun parseColor(hex: String): Int = try {
    android.graphics.Color.parseColor(hex)
} catch (e: IllegalArgumentException) {
    android.graphics.Color.parseColor("#2196F3")  // fallback blue
}
```

---

### Dismiss on done/failed

Once `type` is `finished` or `error`, notification should be dismissible — `ongoing: false` handles this from schema side. But also cancel the progress notification explicitly:

```kotlin
fun cancel(jobId: String) {
    manager.cancel(jobId, jobId.hashCode())
}
```

Call this when you detect a job transitioning from `running` → `done`/`failed` before firing the new notification.

---

### Diff logic in PollWorker

This is what actually decides whether to fire:

```kotlin
suspend fun processJobs(remote: List<JobDto>, local: List<TrainingJob>) {
    remote.forEach { dto ->
        val cached = local.find { it.jobId == dto.jobId }

        val isNew = cached == null
        val isUpdated = cached != null && dto.timestamp > cached.timestamp
        val statusChanged = cached?.status != dto.status

        if (isNew || isUpdated) {
            repository.upsert(dto.toEntity())
            repository.insertSnapshot(dto.toSnapshot())

            if (isNew || statusChanged || dto.type == JobType.error) {
                // cancel old first if transitioning
                if (statusChanged) notifManager.cancel(dto.jobId)
                notifManager.fire(dto.toEntity())
            } else if (dto.type == JobType.progress) {
                // silent update — just refresh progress bar
                notifManager.fire(dto.toEntity())
            }
        }
    }
}
```

---

### Manifest permissions

```xml
<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />

<!-- request at runtime on Android 13+ -->
```

Runtime request in MainActivity:

```kotlin
if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    ActivityCompat.requestPermissions(
        this,
        arrayOf(Manifest.permission.POST_NOTIFICATIONS),
        REQUEST_NOTIF_PERMISSION
    )
}
```

---

### Summary of decisions

| Decision | Reason |
|---|---|
| One channel per job | User can silence specific jobs |
| `setOnlyAlertOnce(true)` | Progress updates don't re-buzz every poll |
| `setColorized(true)` | Uses schema color visually |
| Cancel before re-fire on status change | Avoids stale progress bar on finished notif |
| `ongoing: false` on finished/error | User can swipe away |


## Poll Architecture — Full Detail

---

### Two poller system

**ForegroundPoller** — runs while app is open
- Coroutine launched in a `ViewModel` or app-scoped coroutine scope
- Respects exact `poll_interval_seconds` from schema
- Cancels when app goes to background
- Writes to Room, UI observes Room via Flow

**PollWorker** — runs in background via WorkManager
- 15 min hard floor enforced by Android
- Kicks in when app is closed
- Rescheduled after every run with updated min interval
- Also writes to Room, fires notifications

Both share the same repository layer. Room is the single source of truth.

---

### ForegroundPoller lifecycle

```
App opens
  → ViewModel init → launch poller coroutine
      → loop:
          fetch Redis
          process jobs (diff + upsert Room)
          reschedule WorkManager if min interval changed
          delay(minInterval)
App backgrounds
  → ViewModel cleared → coroutine cancelled
  → WorkManager takes over
```

---

### PollWorker lifecycle

```
WorkManager triggers
  → fetch Redis
  → process jobs (diff + upsert Room)
  → read new min interval from results
  → reschedule self with new interval via REPLACE policy
  → fire notifications for changed jobs
  → done
```

---

### Interval reschedule rules

Only reschedule WorkManager if:
- Min interval has **changed** from last run — avoid thrashing
- There are **active jobs** (running/queued) — no point polling if everything done/failed
- If all jobs terminal → cancel WorkManager entirely, restart when app opens

Store last scheduled interval in `DataStore` or `SharedPreferences` for comparison.

---

### Poll interval per job — semantics

| Job state | Suggested interval |
|---|---|
| `queued` | 60–120s, not urgent |
| `running` | 15–30s, active updates |
| `paused` | 120s+, slow |
| `done` / `failed` | excluded from min calculation |

Your Python script sets `poll_interval_seconds` based on training phase. E.g. lower it during early epochs when loss is volatile, raise it during stable convergence.

---

### Edge cases to handle

**Job added mid-session** — new job appears with lower interval than current → ForegroundPoller picks it up next cycle naturally. WorkManager gets rescheduled.

**All jobs finish** → no active jobs → cancel WorkManager. Next app open restarts ForegroundPoller which finds empty/terminal list and skips scheduling.

**App killed mid-poll** → WorkManager guarantee ensures next poll happens within interval window. Room state is consistent from last successful write.

**Interval increases** (e.g. training stabilizes, script raises interval) → WorkManager rescheduled with REPLACE policy → old request cancelled, new one enqueued.

**Network unavailable** → WorkManager constraint `NETWORK_CONNECTED` — defers until network back. ForegroundPoller should catch `IOException` and retry with backoff.

---

### DataStore keys to persist

| Key | Value | Purpose |
|---|---|---|
| `last_poll_interval` | Int seconds | Avoid unnecessary WorkManager reschedule |
| `last_poll_timestamp` | Long epoch | Show "last updated X ago" in UI |
| `worker_active` | Boolean | Track if WorkManager is scheduled |

---
