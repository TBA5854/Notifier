"""
backends/redis.py — Redis backend using redis-py.

Authentication: pass credentials in the URL
(``rediss://:password@host:port``) or as extra kwargs to
:meth:`RedisBackend.from_url` (e.g. ``password="..."``, ``ssl=True``).
"""

from __future__ import annotations

import logging

import redis as _redis

from ..serializers import BaseSerializer, JsonSerializer
from .base import BaseBackend

__all__ = ["RedisBackend"]

log = logging.getLogger(__name__)


class RedisBackend(BaseBackend):
    """Redis backend backed by redis-py.

    Parameters
    ----------
    client:
        A configured ``redis.Redis`` instance.
    key:
        Redis key that stores the jobs array (default ``"ml:jobs"``).
    serializer:
        Encoding/decoding strategy (default ``JsonSerializer()``).
    """

    def __init__(
        self,
        client: _redis.Redis,
        key: str = "ml:jobs",
        serializer: BaseSerializer | None = None,
    ) -> None:
        self._client = client
        self._key = key
        self._serializer = serializer or JsonSerializer()

    @classmethod
    def from_url(
        cls,
        url: str,
        key: str = "ml:jobs",
        serializer: BaseSerializer | None = None,
        **redis_kwargs,
    ) -> "RedisBackend":
        """Construct a backend from a ``redis://`` or ``rediss://`` URL.

        Extra kwargs are forwarded to :func:`redis.from_url`
        (e.g. ``decode_responses=False``, ``socket_timeout=5``).
        """
        client = _redis.from_url(url, **redis_kwargs)
        return cls(client=client, key=key, serializer=serializer)

    # ------------------------------------------------------------------
    # BaseBackend implementation
    # ------------------------------------------------------------------

    def get_jobs(self) -> list[dict]:
        """Fetch the jobs array from Redis.  Returns ``[]`` on miss / error."""
        try:
            raw = self._client.get(self._key)
            if raw is None:
                return []
            return self._serializer.decode(raw)
        except Exception as exc:  # noqa: BLE001
            log.warning("RedisBackend: GET %s failed: %s", self._key, exc)
            return []

    def set_jobs(self, jobs: list[dict]) -> bool:
        """Overwrite the jobs array in Redis.  Returns ``True`` on success."""
        try:
            self._client.set(self._key, self._serializer.encode(jobs))
            return True
        except Exception as exc:  # noqa: BLE001
            log.warning("RedisBackend: SET %s failed: %s", self._key, exc)
            return False
