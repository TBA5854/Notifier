"""
ml_logger — Modular, strategy-based ML job logger.

Quick start (Redis Cloud)
-------------------------
::

    from ml_logger import MLJobLogger, kv, table, markdown, plot, notif

    logger = MLJobLogger.from_redis(
        redis_url="rediss://:password@host:6380",
        experiment_id="exp_resnet",
        name="ResNet50 CIFAR10",
        job_id="run_042",
        tags=["resnet", "cifar10"],
    )

Dev / local (no Redis)
----------------------
::

    from ml_logger import MLJobLogger, StdoutBackend

    logger = MLJobLogger(
        backend=StdoutBackend(),
        experiment_id="exp_1",
        name="My Job",
    )

Custom backend
--------------
::

    from ml_logger import MLJobLogger, BaseBackend

    class MyBackend(BaseBackend):
        def get_jobs(self) -> list[dict]: ...
        def set_jobs(self, jobs: list[dict]) -> bool: ...

    logger = MLJobLogger(backend=MyBackend(), experiment_id="e", name="n")

Custom serializer
-----------------
::

    from ml_logger import MLJobLogger, BaseSerializer

    class MsgPackSerializer(BaseSerializer):
        def encode(self, jobs): return msgpack.dumps(jobs)
        def decode(self, raw):  return msgpack.loads(raw)

    logger = MLJobLogger.from_redis(..., serializer=MsgPackSerializer())
"""

from .backends.base import BaseBackend
from .backends.redis import RedisBackend
from .backends.stdout import StdoutBackend
from .builder import SduiBuilder
from .components import kv, markdown, plot, table
from .enums import ComponentStyle, ComponentType, JobStatus, JobType, NotifPriority
from .logger import MLJobLogger
from .notif import notif
from .schema import build_job
from .serializers import BaseSerializer, JsonSerializer

__all__ = [
    # driver
    "MLJobLogger",
    # fluent builder
    "SduiBuilder",
    # component builders
    "kv",
    "table",
    "markdown",
    "plot",
    # notification builder
    "notif",
    # backends
    "BaseBackend",
    "RedisBackend",
    "StdoutBackend",
    # serializers
    "BaseSerializer",
    "JsonSerializer",
    # schema
    "build_job",
    # enums
    "JobStatus",
    "JobType",
    "NotifPriority",
    "ComponentType",
    "ComponentStyle",
]

__version__ = "0.1.0"
