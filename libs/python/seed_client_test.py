"""
seed_client_test.py — Seed Redis with one job per client-testable scenario.

Covers every JobStatus, JobType, NotifPriority, ComponentType, and
ComponentStyle so the client can render and test all UI states.

Prerequisites:
    export REDIS_URL="rediss://:password@host:port"

Run:
    uv run python seed_client_test.py
"""

import os
import traceback as _tb

import redis as _redis

from ml_logger import MLJobLogger, SduiBuilder, notif
from ml_logger.backends.redis import RedisBackend
from ml_logger.schema import build_job

REDIS_URL = os.environ["REDIS_URL"]

_client = _redis.from_url(REDIS_URL)
_backend = RedisBackend(client=_client)


def make(job_id, name, tags=None):
    return MLJobLogger.from_redis(
        redis_url=REDIS_URL,
        job_id=job_id,
        experiment_id="exp_client_test",
        name=name,
        priority="default",
        tags=tags or [],
    )


def push(label, ok):
    print(f"  {'OK' if ok else 'FAIL'}  {label}")


def push_raw(job):
    jobs = _backend.get_jobs()
    idx = next((i for i, j in enumerate(jobs) if j.get("job_id") == job["job_id"]), None)
    if idx is not None:
        jobs[idx] = job
    else:
        jobs.append(job)
    return _backend.set_jobs(jobs)


# ── 1. running / in-progress ──────────────────────────────────────────────────

push("running — minimal", make("ct_running_minimal", "Running · Minimal").progress(
    data=SduiBuilder()
        .kv("Info", {"epoch": 23, "loss": 0.9})
        .build(),
    notif=notif("Job Running", "epoch 1", priority="low", ongoing=True, silent=True),
    poll_time=2,
))

push("running — all components", make("ct_running_full", "Running · All Components", tags=["full"]).progress(
    data=SduiBuilder()
        .kv("Metrics", {"epoch": 3, "loss": 0.55, "accuracy": 0.78, "f1_macro": 0.72})
        .kv("Best So Far", {"best_accuracy": 0.78, "best_f1_macro": 0.72, "best_loss": 0.55}, style="highlight")
        .table("Per-class F1", [
            {"class": "cat", "f1": 0.69},
            {"class": "dog", "f1": 0.75},
            {"class": "bird", "f1": 0.71},
        ], collapsed_by_default=False)
        .markdown("Notes", "## Status\n- Training stable\n- No overfitting yet")
        .plot("Loss Curve", "s3://bucket/loss_curve.png", caption="Train vs val")
        .build(),
    notif=notif("Job Running", "epoch 3 · loss 0.550 · acc 0.780 · f1 0.720", priority="default", ongoing=True, silent=False, color="#2196F3", icon="ic_sync"),
    poll_time=2,
))

# ── 2. queued ─────────────────────────────────────────────────────────────────

push("queued", push_raw(build_job(
    job_id="ct_queued",
    experiment_id="exp_client_test",
    name="Queued Job",
    priority="default",
    tags=["queued"],
    status="queued",
    job_type="progress",
    data=SduiBuilder()
        .kv("Info", {"position_in_queue": 3})
        .build(),
    notif=notif("Job Queued", "waiting · position 3", priority="low", ongoing=False, silent=True),
    poll_time=215,
)))

# ── 3. paused ─────────────────────────────────────────────────────────────────

push("paused", push_raw(build_job(
    job_id="ct_paused",
    experiment_id="exp_client_test",
    name="Paused Job",
    priority="default",
    tags=["paused"],
    status="paused",
    job_type="progress",
    data=SduiBuilder()
        .kv("Paused At", {"epoch": 5, "loss": 0.44}, style="muted")
        .markdown("Reason", "Paused by user at epoch 5.")
        .build(),
    notif=notif("Job Paused", "epoch 5 · loss 0.440", priority="low", ongoing=False, silent=True),
    poll_time=20,
)))

# ── 4. cancelled ──────────────────────────────────────────────────────────────

push("cancelled", push_raw(build_job(
    job_id="ct_cancelled",
    experiment_id="exp_client_test",
    name="Cancelled Job",
    priority="default",
    tags=["cancelled"],
    status="cancelled",
    job_type="progress",
    data=SduiBuilder()
        .kv("Cancelled At", {"epoch": 2}, style="muted")
        .build(),
    notif=notif("Job Cancelled", "cancelled at epoch 2", priority="default", ongoing=False, silent=False, color="#9E9E9E", icon="ic_cancel"),
    poll_time=20,
)))

# ── 5. done / finished ────────────────────────────────────────────────────────

push("done — highlight style", make("ct_done", "Finished Job", tags=["done"]).finished(
    data=SduiBuilder()
        .kv("Final Metrics", {"accuracy": 0.96, "f1_macro": 0.94, "final_loss": 0.18}, style="highlight")
        .table("Per-class F1", [
            {"class": "cat", "f1": 0.92},
            {"class": "dog", "f1": 0.96},
            {"class": "bird", "f1": 0.93},
        ])
        .markdown("Summary", "## Done\n- Converged at epoch 12\n- Best run so far")
        .plot("Confusion Matrix", "s3://bucket/cm.png", caption="Val set")
        .build(),
    notif=notif("Job Done", "acc: 0.96 · f1: 0.94 · loss: 0.18", priority="high", ongoing=False, silent=False, color="#4CAF50", icon="ic_check_circle"),
))

# ── 6. failed / error ─────────────────────────────────────────────────────────

try:
    raise RuntimeError("CUDA out of memory at epoch 7")
except Exception as e:
    push("failed — error with traceback", make("ct_failed", "Failed Job", tags=["failed"]).error(
        data=SduiBuilder()
            .kv("Failed At", {"epoch": 7, "last_loss": 0.33}, style="danger")
            .markdown("Traceback", f"```\n{_tb.format_exc()}\n```", style="danger")
            .build(),
        notif=notif("Job Failed", str(e), priority="max", ongoing=False, silent=False, color="#F44336", icon="ic_error"),
    ))

# ── 7. priority variants ──────────────────────────────────────────────────────

for prio in ("low", "default", "high", "max"):
    push(f"priority={prio}", make(f"ct_priority_{prio}", f"Priority · {prio.capitalize()}").progress(
        data=SduiBuilder()
            .kv("Config", {"priority": prio})
            .build(),
        notif=notif(f"Priority {prio}", f"notif priority={prio}", priority=prio, ongoing=False, silent=False),
    ))

# ── 8. component-style variants ───────────────────────────────────────────────

for style in ("default", "highlight", "muted", "danger"):
    push(f"kv style={style}", make(f"ct_kv_style_{style}", f"KV Style · {style.capitalize()}").progress(
        data=SduiBuilder()
            .kv(f"KV {style}", {"value": 42, "style": style}, style=style)
            .build(),
        notif=notif(f"KV {style}", f"kv component style={style}", priority="low", ongoing=False, silent=True),
    ))

# ── 9. collapsible / collapsed variants ──────────────────────────────────────

push("table collapsed by default", make("ct_table_collapsed", "Table · Collapsed").progress(
    data=SduiBuilder()
        .table("Collapsed Table", [{"a": 1, "b": 2}, {"a": 3, "b": 4}])
        .table("Expanded Table", [{"a": 1, "b": 2}, {"a": 3, "b": 4}], collapsed_by_default=False)
        .build(),
    notif=notif("Collapsible Test", "table collapse variants", priority="low", ongoing=False, silent=True),
))

push("markdown collapsed by default", make("ct_md_collapsed", "Markdown · Collapsed").progress(
    data=SduiBuilder()
        .markdown("Collapsed MD", "This is **hidden** by default.", collapsed_by_default=True)
        .markdown("Expanded MD", "This is **visible** by default.")
        .build(),
    notif=notif("Collapsible Test", "markdown collapse variants", priority="low", ongoing=False, silent=True),
))

# ── 10. no data / no poll_time ────────────────────────────────────────────────

push("empty data list", make("ct_empty_data", "Empty Data").progress(
    data=SduiBuilder().build(),
    notif=notif("Empty Data", "no components", priority="low", ongoing=False, silent=True),
))

push("poll_time=20 (no hint)", make("ct_no_poll", "No Poll Hint").finished(
    data=SduiBuilder()
        .kv("Result", {"score": 0.88})
        .build(),
    notif=notif("Done · No Poll", "poll_time=20", priority="default", ongoing=False, silent=False),
    poll_time=20,
))

# ── summary ───────────────────────────────────────────────────────────────────

print()
jobs = _backend.get_jobs()
ct_jobs = [j for j in jobs if j.get("experiment_id") == "exp_client_test"]
print(f"Total client-test jobs in Redis: {len(ct_jobs)}")
for j in ct_jobs:
    print(f"  {j['job_id']:<35} status={j['status']:<12} type={j['type']}")
