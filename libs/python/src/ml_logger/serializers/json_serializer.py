"""
serializers/json_serializer.py — Default JSON serializer.
"""

from __future__ import annotations

import json

from .base import BaseSerializer

__all__ = ["JsonSerializer"]


class JsonSerializer(BaseSerializer):
    """Encodes job lists as JSON strings using stdlib ``json``."""

    def encode(self, jobs: list[dict]) -> str:
        return json.dumps(jobs)

    def decode(self, raw: str | bytes) -> list[dict]:
        return json.loads(raw)
