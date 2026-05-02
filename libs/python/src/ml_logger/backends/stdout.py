"""
backends/stdout.py — In-memory + stdout backend.

Useful during local development: no Redis required, all writes are
pretty-printed to stdout so you can see exactly what would be stored.
"""

from __future__ import annotations

import json
import sys

from .base import BaseBackend

__all__ = ["StdoutBackend"]


class StdoutBackend(BaseBackend):
    """Stores jobs in memory and pretty-prints the full array on every write."""

    def __init__(self) -> None:
        self._jobs: list[dict] = []

    def get_jobs(self) -> list[dict]:
        return list(self._jobs)

    def set_jobs(self, jobs: list[dict]) -> bool:
        self._jobs = list(jobs)
        print(json.dumps(jobs, indent=2), file=sys.stdout)
        return True
