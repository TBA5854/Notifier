"""
job_bert_finetune.py — Realistic single-job simulation: BERT fine-tune on AG News.

Simulates 8 epochs of training with plausible loss/accuracy/f1 curves,
pushes progress each epoch, then finishes with a full summary page.

Prerequisites:
    export REDIS_URL="rediss://:password@host:port"

Run:
    uv run python job_bert_finetune.py
"""

import os
import time

from ml_logger import MLJobLogger, SduiBuilder, notif

REDIS_URL = os.environ["REDIS_URL"]

TOTAL_EPOCHS = 8
EXPERIMENT_ID = "exp_bert_agnews_v2"
JOB_ID = "bert_agnews_run_01"

_EPOCHS = [
    {"loss": 0.812, "val_loss": 0.854, "accuracy": 0.711, "f1_macro": 0.698},
    {"loss": 0.521, "val_loss": 0.563, "accuracy": 0.831, "f1_macro": 0.824},
    {"loss": 0.374, "val_loss": 0.421, "accuracy": 0.876, "f1_macro": 0.871},
    {"loss": 0.283, "val_loss": 0.367, "accuracy": 0.901, "f1_macro": 0.898},
    {"loss": 0.221, "val_loss": 0.334, "accuracy": 0.914, "f1_macro": 0.912},
    {"loss": 0.178, "val_loss": 0.318, "accuracy": 0.921, "f1_macro": 0.919},
    {"loss": 0.149, "val_loss": 0.311, "accuracy": 0.924, "f1_macro": 0.922},
    {"loss": 0.131, "val_loss": 0.309, "accuracy": 0.926, "f1_macro": 0.924},
]

_PER_CLASS_FINAL = [
    {"class": "World",    "precision": 0.931, "recall": 0.918, "f1": 0.924},
    {"class": "Sports",   "precision": 0.958, "recall": 0.961, "f1": 0.959},
    {"class": "Business", "precision": 0.901, "recall": 0.897, "f1": 0.899},
    {"class": "Sci/Tech", "precision": 0.913, "recall": 0.921, "f1": 0.917},
]

logger = MLJobLogger.from_redis(
    redis_url=REDIS_URL,
    job_id=JOB_ID,
    experiment_id=EXPERIMENT_ID,
    name="BERT-base · AG News",
    priority="high",
    tags=["bert", "text-classification", "ag-news"],
)

print(f"Starting {JOB_ID}")

best_f1 = 0.0
best_epoch = 0

for epoch, m in enumerate(_EPOCHS, start=1):
    if m["f1_macro"] > best_f1:
        best_f1 = m["f1_macro"]
        best_epoch = epoch

    per_class_snapshot = [
        {"class": "World",    "f1": round(m["f1_macro"] - 0.002, 3)},
        {"class": "Sports",   "f1": round(m["f1_macro"] + 0.033, 3)},
        {"class": "Business", "f1": round(m["f1_macro"] - 0.025, 3)},
        {"class": "Sci/Tech", "f1": round(m["f1_macro"] - 0.007, 3)},
    ]

    ok = logger.progress(
        data=SduiBuilder()
            .kv("Training", {
                "epoch": epoch,
                "total_epochs": TOTAL_EPOCHS,
                "loss": m["loss"],
                "val_loss": m["val_loss"],
                "accuracy": m["accuracy"],
                "f1_macro": m["f1_macro"],
            })
            .kv("Best So Far", {
                "best_f1_macro": best_f1,
                "best_epoch": best_epoch,
            }, style="highlight")
            .table("Per-class F1 (epoch snapshot)", per_class_snapshot,
                   collapsed_by_default=True)
            .markdown("Config", (
                "### Model\n"
                "> `bert-base-uncased` · 4-class text classification\n"
                "\n"
                "### Hyperparameters\n"
                "- lr: `2e-5` · batch: `32` · warmup: `0.1`\n"
                "- optimizer: `AdamW` · scheduler: `linear`"
            ), collapsed_by_default=True)
            .build(),
        notif=notif(
            title=f"BERT AG News — Epoch {epoch}/{TOTAL_EPOCHS}",
            body=f"loss {m['loss']:.3f} · acc {m['accuracy']:.3f} · f1 {m['f1_macro']:.3f}",
            priority="low",
            ongoing=True,
            silent=True,
            color="#2196F3",
            icon="ic_sync",
        ),
        poll_time=2,
    )
    print(f"  epoch {epoch}/{TOTAL_EPOCHS}  loss={m['loss']}  acc={m['accuracy']}  f1={m['f1_macro']}  pushed={ok}")
    time.sleep(5)

final = _EPOCHS[-1]

ok = logger.finished(
    data=SduiBuilder()
        .kv("Final Metrics", {
            "accuracy": final["accuracy"],
            "f1_macro": final["f1_macro"],
            "val_loss": final["val_loss"],
            "epochs_trained": TOTAL_EPOCHS,
        }, style="highlight")
        .table("Per-class Results", _PER_CLASS_FINAL, collapsed_by_default=False)
        .markdown("Summary", (
            "## Training Complete\n"
            f"Best **F1 {best_f1:.3f}** · acc **{final['accuracy']:.3f}** reached at epoch {best_epoch}\n"
            "\n"
            "### Observations\n"
            "- Val loss plateaued after epoch 6 — no overfitting\n"
            "- Sports class consistently highest F1 (`0.959`)\n"
            "- Business class hardest — confusion with Sci/Tech\n"
            "\n"
            "---\n"
            "\n"
            "### Artefacts\n"
            "> Checkpoint saved to `checkpoints/bert_agnews_run_01/`\n"
            "> Exported to `exports/bert_agnews_run_01.onnx`"
        ))
        .plot("Confusion Matrix", "s3://ml-artifacts/bert_agnews_run_01/cm.png",
              caption="Validation set · epoch 8")
        .build(),
    notif=notif(
        title="BERT AG News — Done",
        body=f"acc {final['accuracy']:.3f} · f1 {final['f1_macro']:.3f} · {TOTAL_EPOCHS} epochs",
        priority="high",
        ongoing=False,
        silent=False,
        color="#4CAF50",
        icon="ic_check_circle",
        
    ),
)
print(f"  finished  pushed={ok}")
