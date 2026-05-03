"""
driver_menu.py — Simple interactive driver for local demo scripts.

Prerequisites:
    export REDIS_URL="rediss://:password@host:port"

Run:
    uv run python driver_menu.py
"""

from __future__ import annotations

import os
import runpy
import sys

import redis as _redis

REDIS_URL = os.environ["REDIS_URL"]
CLIENT_TEST_EXPERIMENT_ID = "exp_client_test"
REDIS_KEY = "ml:jobs"


def _client() -> _redis.Redis:
    return _redis.from_url(REDIS_URL)


def _run_script(path: str) -> None:
    print(f"\nRunning `{path}`...\n")
    runpy.run_path(path, run_name="__main__")
    print(f"\nFinished `{path}`.\n")


def _clear_jobs(*, client_test_only: bool) -> None:
    if client_test_only:
        from ml_logger.backends.redis import RedisBackend

        backend = RedisBackend(client=_client(), key=REDIS_KEY)
        jobs = backend.get_jobs()
        kept_jobs = [
            job for job in jobs
            if job.get("experiment_id") != CLIENT_TEST_EXPERIMENT_ID
        ]
        cleared = len(jobs) - len(kept_jobs)
        ok = backend.set_jobs(kept_jobs)
        scope = "client-test jobs"
    else:
        cleared = _client().delete(REDIS_KEY)
        ok = True
        scope = "Redis key entries from ml:jobs"

    status = "OK" if ok else "FAIL"
    print(f"\n{status}  cleared {cleared} {scope}.\n")


def main() -> int:
    actions = {
        "1": ("Run BERT fine-tune demo", lambda: _run_script("job_bert_finetune.py")),
        "2": ("Seed client-test jobs", lambda: _run_script("seed_client_test.py")),
        "3": ("Clear client-test jobs", lambda: _clear_jobs(client_test_only=True)),
        "4": ("Clear all jobs", lambda: _clear_jobs(client_test_only=False)),
        "q": ("Quit", None),
    }

    while True:
        print("=== Notifier Driver Menu ===")
        for key, (label, _) in actions.items():
            print(f"{key}. {label}")

        choice = input("\nSelect an option: ").strip().lower()
        action = actions.get(choice)

        if action is None:
            print("\nInvalid choice. Try again.\n")
            continue

        label, handler = action
        if handler is None:
            print("\nExiting.")
            return 0

        print(f"\nSelected: {label}")
        try:
            handler()
        except KeyboardInterrupt:
            print("\nAction cancelled.\n")
        except Exception as exc:  # noqa: BLE001
            print(f"\nAction failed: {exc}\n")


if __name__ == "__main__":
    sys.exit(main())
