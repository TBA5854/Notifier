"""
schema.py — Canonical job-object builder.

Centralises the job dict shape so schema changes (new fields, renamed
keys) are a single-file edit without touching the logger or backends.
"""

from __future__ import annotations

import time

__all__ = ["build_job"]


def build_job(
    *,
    job_id: str,
    experiment_id: str,
    name: str,
    priority: str,
    tags: list[str],
    status: str,
    job_type: str,
    data: list[dict],
    notif: dict,
    poll_time: int = 0,
) -> dict:
    """Build a job object matching the ``ml:jobs`` schema.

    All parameters are keyword-only to prevent positional mix-ups.
    ``timestamp`` is set automatically to the current Unix epoch (int).

    Parameters
    ----------
    poll_time:
        How often (seconds) the client should re-fetch this job.
        ``0`` means no polling hint (client decides).
    """
    return {
        "job_id": job_id,
        "experiment_id": experiment_id,
        "name": name,
        "priority": priority,
        "tags": tags,
        "timestamp": int(time.time()),
        "status": status,
        "type": job_type,
        "poll_time": poll_time,
        "notif": notif,
        "data": data,
    }
