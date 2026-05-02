# ml:jobs Schema

Redis key: `ml:jobs`
Value: JSON array of job objects. Full array is overwritten on every update.

---

## Job Object

```json
{
  "job_id":        "run_042",
  "experiment_id": "exp_resnet_ablation",
  "name":          "ResNet50 CIFAR10",
  "priority":      "high",
  "tags":          ["resnet", "cifar10"],
  "timestamp":     1714123456,
  "status":        "running",
  "type":          "progress",
  "poll_time":     5,
  "notif": { ... },
  "data":  [ ... ]
}
```

| Field | Type | Description |
|---|---|---|
| `job_id` | string | Unique job identifier. Auto-generated (uuid4) if not supplied. |
| `experiment_id` | string | Experiment / run-group identifier. |
| `name` | string | Human-readable job name shown in the UI. |
| `priority` | string | Job priority — see [JobPriority](#enums). |
| `tags` | string[] | Free-form string tags. |
| `timestamp` | int | Unix epoch (seconds) set automatically on every push. |
| `status` | string | Current job state — see [JobStatus](#enums). |
| `type` | string | Update type — see [JobType](#enums). |
| `poll_time` | int | How often (seconds) the client should re-fetch. `0` = no hint. |
| `notif` | object | Notification payload — see [Notification](#notification). |
| `data` | object[] | SDUI components — see [Components](#components). |

---

## Type × Status mapping

| `type` | `status` | when |
|---|---|---|
| `progress` | `running` | periodic metric update during training |
| `error` | `failed` | exception / crash |
| `finished` | `done` | training completed |

---

## Enums

### JobStatus
| Value | Meaning |
|---|---|
| `running` | actively training |
| `done` | completed successfully |
| `failed` | crashed or errored |
| `queued` | waiting to start |
| `paused` | manually paused |
| `cancelled` | manually cancelled |

### JobType
| Value | When to use |
|---|---|
| `progress` | periodic epoch update |
| `error` | exception / crash |
| `finished` | training completed |

### NotifPriority
| Value |
|---|
| `low` |
| `default` |
| `high` |
| `max` |

### ComponentStyle
| Value |
|---|
| `default` |
| `highlight` |
| `muted` |
| `danger` |

---

## Notification

```json
{
  "title": "ResNet50 — Epoch 12/50",
  "body":  "loss: 0.21 · f1: 0.83",
  "style": {
    "priority": "low",
    "ongoing":  true,
    "silent":   true,
    "color":    "#2196F3",
    "icon":     "ic_sync"
  }
}
```

| Field | Type | Default | Description |
|---|---|---|---|
| `title` | string | — | Notification title. |
| `body` | string | — | Notification body text. |
| `style.priority` | string | `"default"` | NotifPriority enum. |
| `style.ongoing` | bool | `false` | Non-dismissable notification. |
| `style.silent` | bool | `false` | Suppress sound / vibration. |
| `style.color` | string | `"#2196F3"` | Accent colour (hex). |
| `style.icon` | string | `"ic_sync"` | Android drawable resource name. |

---

## Components

Each component in `data` shares a common envelope:

```json
{
  "type":                 "kv",
  "title":                "Progress",
  "style":                "default",
  "collapsible":          false,
  "collapsed_by_default": false,
  "data":                 { ... }
}
```

| Field | Type | Description |
|---|---|---|
| `type` | string | `kv` / `table` / `markdown` / `plot` |
| `title` | string | Section heading. |
| `style` | string | ComponentStyle enum. |
| `collapsible` | bool | Whether the section can be collapsed. |
| `collapsed_by_default` | bool | Whether to start collapsed. |
| `data` | any | Type-specific payload (see below). |

### kv

`data` is a flat `{ key: value }` dict of any metric names.

```json
{ "epoch": 12, "total_epochs": 50, "loss": 0.21, "f1_macro": 0.83 }
```

### table

`data` is an array of row objects (any consistent keys).

```json
[
  { "class": "cat", "f1": 0.88 },
  { "class": "dog", "f1": 0.91 }
]
```

Defaults: `collapsible=true`, `collapsed_by_default=true`.

### markdown

`data` is a markdown string.

```json
"## Summary\n- converged early"
```

Defaults: `style="muted"`, `collapsible=true`, `collapsed_by_default=false`.

### plot

`data` contains a URL and optional caption.

```json
{ "url": "s3://bucket/cm.png", "caption": "Val set" }
```

Defaults: `collapsible=false`, `collapsed_by_default=false`.

---

## Full example

```json
{
  "job_id": "run_042",
  "experiment_id": "exp_resnet_ablation",
  "name": "ResNet50 CIFAR10",
  "priority": "high",
  "tags": ["resnet", "cifar10"],
  "timestamp": 1714123456,
  "status": "running",
  "type": "progress",
  "poll_time": 5,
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
  },
  "data": [
    {
      "type": "kv",
      "title": "Progress",
      "style": "default",
      "collapsible": false,
      "collapsed_by_default": false,
      "data": { "epoch": 12, "total_epochs": 50, "loss": 0.21 }
    },
    {
      "type": "table",
      "title": "Per-class F1",
      "style": "default",
      "collapsible": true,
      "collapsed_by_default": true,
      "data": [
        { "class": "cat", "f1": 0.88 },
        { "class": "dog", "f1": 0.91 }
      ]
    },
    {
      "type": "markdown",
      "title": "Notes",
      "style": "muted",
      "collapsible": true,
      "collapsed_by_default": false,
      "data": "## Summary\n- converged early"
    },
    {
      "type": "plot",
      "title": "Confusion Matrix",
      "style": "default",
      "collapsible": false,
      "collapsed_by_default": false,
      "data": { "url": "s3://bucket/cm.png", "caption": "Val set" }
    }
  ]
}
```
