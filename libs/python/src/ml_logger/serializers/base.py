"""
serializers/base.py — Abstract serializer strategy.

Implement ``BaseSerializer`` to add new wire formats (MessagePack,
CBOR, etc.) without modifying any backend.
"""

from __future__ import annotations

from abc import ABC, abstractmethod

__all__ = ["BaseSerializer"]


class BaseSerializer(ABC):
    """Strategy interface for encoding/decoding the jobs list."""

    @abstractmethod
    def encode(self, jobs: list[dict]) -> str:
        """Serialize a job list to a wire-format string."""

    @abstractmethod
    def decode(self, raw: str | bytes) -> list[dict]:
        """Deserialize a wire-format string back to a job list."""
