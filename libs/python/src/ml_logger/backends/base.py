"""
backends/base.py — Abstract backend interface.

Implement ``BaseBackend`` to add new transports (HTTP, gRPC, file,
in-memory for testing, etc.) without touching any logger logic.

Example::

    class FileBackend(BaseBackend):
        def get_jobs(self) -> list[dict]:
            with open(self._path) as f:
                return json.load(f)

        def set_jobs(self, jobs: list[dict]) -> bool:
            with open(self._path, "w") as f:
                json.dump(jobs, f)
            return True
"""

from __future__ import annotations

from abc import ABC, abstractmethod

__all__ = ["BaseBackend"]


class BaseBackend(ABC):
    """Abstract transport backend for the ``ml:jobs`` store.

    All backends must implement two atomic operations:

    * :meth:`get_jobs` — read the current job list.
    * :meth:`set_jobs` — overwrite the full job list atomically.

    The :class:`~ml_logger.logger.MLJobLogger` handles the upsert
    logic on top of these two primitives, so backends stay simple.
    """

    @abstractmethod
    def get_jobs(self) -> list[dict]:
        """Return the current list of job objects.

        Must return an empty list (not raise) when the key does not
        exist or when a transient error occurs — logging the warning
        internally if appropriate.
        """

    @abstractmethod
    def set_jobs(self, jobs: list[dict]) -> bool:
        """Overwrite the full job list atomically.

        Returns
        -------
        bool
            ``True`` if the write succeeded, ``False`` otherwise.
            Must not raise — log warnings internally.
        """
