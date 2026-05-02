"""
logger.py — MLJobLogger: transport-agnostic ML job logger.

The logger is completely decoupled from transport via
:class:`~ml_logger.backends.base.BaseBackend` and from wire-encoding
via :class:`~ml_logger.serializers.base.BaseSerializer`.

Convenience factory
-------------------
Use :meth:`MLJobLogger.from_redis` to build a logger wired to Redis
without importing anything extra::

    logger = MLJobLogger.from_redis(
        redis_url="rediss://:password@host:6380",
        experiment_id="exp_resnet",
        name="ResNet50 CIFAR10",
        job_id="run_042",
        tags=["resnet", "cifar10"],
    )

Custom backend
--------------
Implement :class:`~ml_logger.backends.base.BaseBackend` and pass it
directly::

    class MyBackend(BaseBackend): ...

    logger = MLJobLogger(
        backend=MyBackend(...),
        experiment_id="exp_1",
        name="My Job",
    )
"""

from __future__ import annotations

import logging
import threading
import uuid

from .backends.base import BaseBackend
from .enums import JobStatus, JobType
from .schema import build_job

__all__ = ["MLJobLogger"]

log = logging.getLogger(__name__)


class MLJobLogger:
    """Thread-safe ML job logger.

    Parameters
    ----------
    backend:
        Any object that implements :class:`~ml_logger.backends.base.BaseBackend`.
    experiment_id:
        Experiment / run-group identifier.
    name:
        Human-readable job name shown in the UI.
    job_id:
        Unique job identifier.  Auto-generated (uuid4) when omitted.
    priority:
        Job priority label (e.g. ``"high"``).
    tags:
        String tags attached to the job.
    """

    def __init__(
        self,
        backend: BaseBackend,
        experiment_id: str,
        name: str,
        job_id: str | None = None,
        priority: str = "high",
        tags: list[str] | None = None,
    ) -> None:
        self._backend = backend
        self._job_id = job_id or str(uuid.uuid4())
        self._experiment_id = experiment_id
        self._name = name
        self._priority = priority
        self._tags: list[str] = tags or []
        self._lock = threading.Lock()

    # ------------------------------------------------------------------
    # Convenience factory — Redis
    # ------------------------------------------------------------------

    @classmethod
    def from_redis(
        cls,
        redis_url: str,
        experiment_id: str,
        name: str,
        job_id: str | None = None,
        priority: str = "high",
        tags: list[str] | None = None,
        redis_key: str = "ml:jobs",
        serializer=None,
        **redis_kwargs,
    ) -> "MLJobLogger":
        """Create a logger backed by Redis Cloud via redis-py.

        Parameters
        ----------
        redis_url:
            ``redis://`` or ``rediss://`` URL (credentials embedded or
            passed via ``redis_kwargs``).
        experiment_id:
            Experiment / run-group identifier.
        name:
            Human-readable job name.
        job_id:
            Unique job identifier (auto-generated when omitted).
        priority:
            Job priority label.
        tags:
            String tags attached to the job.
        redis_key:
            Redis key that stores the jobs array (default ``"ml:jobs"``).
        serializer:
            Optional :class:`~ml_logger.serializers.base.BaseSerializer`
            instance (default ``JsonSerializer()``).
        **redis_kwargs:
            Forwarded to :func:`redis.from_url`
            (e.g. ``socket_timeout=5``, ``decode_responses=False``).
        """
        from .backends.redis import RedisBackend

        backend = RedisBackend.from_url(
            redis_url,
            key=redis_key,
            serializer=serializer,
            **redis_kwargs,
        )
        return cls(
            backend=backend,
            experiment_id=experiment_id,
            name=name,
            job_id=job_id,
            priority=priority,
            tags=tags,
        )

    # ------------------------------------------------------------------
    # Public API
    # ------------------------------------------------------------------

    def progress(self, data: list[dict], notif: dict, poll_time: int = 0) -> bool:
        """Push a periodic progress update (status=running, type=progress)."""
        return self._push(JobStatus.RUNNING, JobType.PROGRESS, data, notif, poll_time)

    def error(self, data: list[dict], notif: dict, poll_time: int = 0) -> bool:
        """Push an error report (status=failed, type=error)."""
        return self._push(JobStatus.FAILED, JobType.ERROR, data, notif, poll_time)

    def finished(self, data: list[dict], notif: dict, poll_time: int = 0) -> bool:
        """Push a completion report (status=done, type=finished)."""
        return self._push(JobStatus.DONE, JobType.FINISHED, data, notif, poll_time)

    # ------------------------------------------------------------------
    # Properties
    # ------------------------------------------------------------------

    @property
    def job_id(self) -> str:
        """The unique job identifier (auto-generated or user-supplied)."""
        return self._job_id

    @property
    def backend(self) -> BaseBackend:
        """The active transport backend."""
        return self._backend

    # ------------------------------------------------------------------
    # Internals
    # ------------------------------------------------------------------

    def _build_job(
        self,
        status: str,
        job_type: str,
        data: list[dict],
        notif: dict,
        poll_time: int = 0,
    ) -> dict:
        return build_job(
            job_id=self._job_id,
            experiment_id=self._experiment_id,
            name=self._name,
            priority=self._priority,
            tags=self._tags,
            status=status,
            job_type=job_type,
            data=data,
            notif=notif,
            poll_time=poll_time,
        )

    def _push(
        self,
        status: str,
        job_type: str,
        data: list[dict],
        notif: dict,
        poll_time: int = 0,
    ) -> bool:
        """Thread-safe read-modify-write via the backend."""
        with self._lock:
            try:
                jobs = self._backend.get_jobs()
                job = self._build_job(status, job_type, data, notif, poll_time)

                idx = next(
                    (i for i, j in enumerate(jobs) if j.get("job_id") == self._job_id),
                    None,
                )
                if idx is not None:
                    jobs[idx] = job
                else:
                    jobs.append(job)

                return self._backend.set_jobs(jobs)

            except Exception as exc:  # noqa: BLE001
                log.warning(
                    "MLJobLogger: unexpected error for job %s: %s",
                    self._job_id,
                    exc,
                )
                return False

    def __repr__(self) -> str:
        return (
            f"MLJobLogger("
            f"job_id={self._job_id!r}, "
            f"experiment_id={self._experiment_id!r}, "
            f"backend={self._backend.__class__.__name__})"
        )
