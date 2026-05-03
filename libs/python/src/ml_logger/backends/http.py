"""
backends/http.py — HTTP backend using urllib (stdlib only).

The remote endpoint must implement two routes:
  GET  <url>  → 200 JSON array of job dicts
  POST <url>  → accepts JSON array of job dicts in the body, returns 2xx

Authentication: pass headers (e.g. ``{"Authorization": "Bearer <token>"}``)
or use Basic Auth via the URL (``https://user:pass@host/path``).
"""

from __future__ import annotations

import json
import logging
import urllib.request
from typing import Mapping

from ..serializers import BaseSerializer, JsonSerializer
from .base import BaseBackend

__all__ = ["HttpBackend"]

log = logging.getLogger(__name__)


class HttpBackend(BaseBackend):
    """HTTP backend that reads/writes jobs via GET and POST requests.

    Parameters
    ----------
    url:
        Full URL of the jobs endpoint.
    headers:
        Extra HTTP headers sent with every request (e.g. auth tokens).
    serializer:
        Encoding/decoding strategy (default ``JsonSerializer()``).
    timeout:
        Socket timeout in seconds for each request (default ``10``).
    """

    def __init__(
        self,
        url: str,
        headers: Mapping[str, str] | None = None,
        serializer: BaseSerializer | None = None,
        timeout: float = 10,
    ) -> None:
        self._url = url
        self._headers: dict[str, str] = {"Content-Type": "application/json", **(headers or {})}
        self._serializer = serializer or JsonSerializer()
        self._timeout = timeout

    # ------------------------------------------------------------------
    # BaseBackend implementation
    # ------------------------------------------------------------------

    def get_jobs(self) -> list[dict]:
        """Fetch the jobs array via GET.  Returns ``[]`` on error."""
        try:
            req = urllib.request.Request(self._url, headers=self._headers, method="GET")
            with urllib.request.urlopen(req, timeout=self._timeout) as resp:
                raw = resp.read()
            return self._serializer.decode(raw)
        except Exception as exc:  # noqa: BLE001
            log.warning("HttpBackend: GET %s failed: %s", self._url, exc)
            return []

    def set_jobs(self, jobs: list[dict]) -> bool:
        """Overwrite the jobs array via POST.  Returns ``True`` on success."""
        try:
            body = self._serializer.encode(jobs)
            if isinstance(body, str):
                body = body.encode()
            req = urllib.request.Request(self._url, data=body, headers=self._headers, method="POST")
            with urllib.request.urlopen(req, timeout=self._timeout) as resp:
                status = resp.status
            if status >= 300:
                log.warning("HttpBackend: POST %s returned status %d", self._url, status)
                return False
            return True
        except Exception as exc:  # noqa: BLE001
            log.warning("HttpBackend: POST %s failed: %s", self._url, exc)
            return False
