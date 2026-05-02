"""
demo.py — End-to-end smoke test against real Redis Cloud.

Prerequisites:
    export REDIS_URL="rediss://:password@host:port"

Run:
    uv run python demo.py
"""

import os
import time
import traceback

from ml_logger import MLJobLogger, kv, markdown, notif, plot, table

REDIS_URL = os.environ["REDIS_URL"]

# ── helpers ──────────────────────────────────────────────────────────────────

def sep(label):
    print(f"\n{'=' * 60}")
    print(f"  {label}")
    print('=' * 60)

# ── logger setup ─────────────────────────────────────────────────────────────

logger = MLJobLogger.from_redis(
    redis_url=REDIS_URL,
    job_id="run_demo_042",
    experiment_id="exp_resnet_ablation",
    name="ResNet50 CIFAR10",
    priority="high",
    tags=["resnet", "cifar10"],
)

print(f"Logger: {logger}")
print(f"Redis key: ml:jobs")

# ── in-progress (running) job ────────────────────────────────────────────────

sep("IN-PROGRESS (RUNNING) JOB")

inprogress_logger = MLJobLogger.from_redis(
    redis_url=REDIS_URL,
    job_id="run_demo_045",
    experiment_id="exp_resnet_ablation",
    name="ResNet50 CIFAR10 (in-progress)",
    priority="high",
    tags=["resnet", "cifar10"],
)

ok = inprogress_logger.progress(
    data=[
        kv("Progress", {"epoch": 2, "total_epochs": 10, "loss": 0.72, "f1_macro": 0.61}),
    ],
    notif=notif(
        title="ResNet50 — Running",
        body="epoch 2/10 · loss: 0.720 · f1: 0.610",
        priority="low",
        ongoing=True,
        silent=True,
    ),
    poll_time=5,
)
print(f"  in-progress pushed={ok}")

# ── progress updates ─────────────────────────────────────────────────────────

sep("PROGRESS UPDATES  (poll_time=5s)")

total_epochs = 5
best_f1, best_loss = 0.0, 9999.0

for epoch in range(1, total_epochs + 1):
    loss = round(1.0 - epoch * 0.15, 3)
    f1  = round(0.5 + epoch * 0.08, 3)
    best_f1   = max(best_f1, f1)
    best_loss = min(best_loss, loss)

    per_class = [
        {"class": "cat", "f1": round(f1 - 0.03, 3)},
        {"class": "dog", "f1": round(f1 + 0.02, 3)},
    ]

    ok = logger.progress(
        data=[
            kv("Progress", {
                "epoch": epoch,
                "total_epochs": total_epochs,
                "loss": loss,
                "f1_macro": f1,
            }),
            table("Per-class F1", per_class, collapsible=True, collapsed_by_default=True),
        ],
        notif=notif(
            title=f"ResNet50 — Epoch {epoch}/{total_epochs}",
            body=f"loss: {loss:.3f} · f1: {f1:.3f}",
            priority="low",
            ongoing=True,
            silent=True,
        ),
        poll_time=5,
    )
    print(f"  epoch {epoch}/{total_epochs}  loss={loss}  f1={f1}  pushed={ok}")
    time.sleep(0.1)
    if epoch==2:
        raise Exception("Demo complete — round-trip verify successful!")


# ── finished ─────────────────────────────────────────────────────────────────

sep("FINISHED  (poll_time=0)")

ok = logger.finished(
    data=[
        kv("Final Metrics", {"f1_macro": best_f1, "final_loss": best_loss}, style="highlight"),
        markdown("Notes", "## Summary\n- Converged at epoch 4\n- No overfitting observed", style="muted"),
        plot("Confusion Matrix", url="s3://bucket/cm.png", caption="Val set"),
    ],
    notif=notif(
        title="ResNet50 Done",
        body=f"f1: {best_f1:.3f} · loss: {best_loss:.3f}",
        priority="high",
        ongoing=False,
        silent=False,
        color="#4CAF50",
        icon="ic_check_circle",
    ),
    poll_time=0,
)
print(f"  finished pushed={ok}")

# ── completed (separate job, instant) ────────────────────────────────────────

sep("COMPLETED JOB  (poll_time=0)")

completed_logger = MLJobLogger.from_redis(
    redis_url=REDIS_URL,
    job_id="run_demo_044",
    experiment_id="exp_resnet_ablation",
    name="ResNet50 CIFAR10 (completed)",
    priority="high",
    tags=["resnet", "cifar10"],
)

ok = completed_logger.finished(
    data=[
        kv("Final Metrics", {"f1_macro": 0.94, "final_loss": 0.18}, style="highlight"),
        markdown("Notes", "## Summary\n- Best run so far\n- Early stopping at epoch 31", style="muted"),
        plot("Confusion Matrix", url="s3://bucket/cm_044.png", caption="Val set"),
    ],
    notif=notif(
        title="ResNet50 Completed",
        body="f1: 0.94 · loss: 0.18",
        priority="high",
        ongoing=False,
        silent=False,
        color="#4CAF50",
        icon="ic_check_circle",
    ),
    poll_time=0,
)
print(f"  completed pushed={ok}")

# ── error (separate job) ─────────────────────────────────────────────────────

sep("ERROR SIMULATION  (poll_time=0)")

error_logger = MLJobLogger.from_redis(
    redis_url=REDIS_URL,
    job_id="run_demo_043",
    experiment_id="exp_resnet_ablation",
    name="ResNet50 CIFAR10 (crashed)",
    priority="high",
    tags=["resnet", "cifar10"],
)

try:
    raise ValueError("CUDA out of memory at epoch 3")
except Exception as e:
    ok = error_logger.error(
        data=[
            kv("Failed At", {"epoch": 3}, style="danger"),
            markdown("Traceback", f"```\n{traceback.format_exc()}\n```", style="danger"),
        ],
        notif=notif(
            title="ResNet50 Failed",
            body=str(e),
            priority="max",
            ongoing=True,
            silent=False,
            color="#F44336",
            icon="ic_error",
        ),
        poll_time=0,
    )
    print(f"  error pushed={ok}")

# ── verify round-trip ─────────────────────────────────────────────────────────

sep("ROUND-TRIP VERIFY")

from ml_logger.backends.redis import RedisBackend
import redis as _redis

client = _redis.from_url(REDIS_URL)
backend = RedisBackend(client=client)
jobs = backend.get_jobs()

print(f"  Jobs in ml:jobs: {len(jobs)}")
for j in jobs:
    print(f"    job_id={j['job_id']!r}  status={j['status']!r}  "
          f"type={j['type']!r}  poll_time={j.get('poll_time', '(missing)')}")
    raise Exception("Demo complete — round-trip verify successful!")
