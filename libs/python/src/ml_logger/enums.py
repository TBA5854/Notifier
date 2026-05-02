"""
enums.py — String-literal enum namespaces for ml_logger.

All values are plain strings (Python 3.9+, zero extra deps).
Each class exposes a ``validate(value)`` classmethod that raises
``ValueError`` on unrecognised inputs.
"""

__all__ = [
    "JobStatus",
    "JobType",
    "NotifPriority",
    "ComponentType",
    "ComponentStyle",
]


class JobStatus:
    RUNNING = "running"
    IN_PROGRESS = "running"
    DONE = "done"
    FAILED = "failed"
    QUEUED = "queued"
    PAUSED = "paused"
    CANCELLED = "cancelled"

    _valid = frozenset({"running", "done", "failed", "queued", "paused", "cancelled"})

    @classmethod
    def validate(cls, value: str) -> str:
        if value not in cls._valid:
            raise ValueError(
                f"Invalid JobStatus {value!r}. Valid values: {sorted(cls._valid)}"
            )
        return value


class JobType:
    PROGRESS = "progress"
    ERROR = "error"
    FINISHED = "finished"

    _valid = frozenset({"progress", "error", "finished"})

    @classmethod
    def validate(cls, value: str) -> str:
        if value not in cls._valid:
            raise ValueError(
                f"Invalid JobType {value!r}. Valid values: {sorted(cls._valid)}"
            )
        return value


class NotifPriority:
    LOW = "low"
    DEFAULT = "default"
    HIGH = "high"
    MAX = "max"

    _valid = frozenset({"low", "default", "high", "max"})

    @classmethod
    def validate(cls, value: str) -> str:
        if value not in cls._valid:
            raise ValueError(
                f"Invalid NotifPriority {value!r}. Valid values: {sorted(cls._valid)}"
            )
        return value


class ComponentType:
    KV = "kv"
    TABLE = "table"
    MARKDOWN = "markdown"
    PLOT = "plot"

    _valid = frozenset({"kv", "table", "markdown", "plot"})

    @classmethod
    def validate(cls, value: str) -> str:
        if value not in cls._valid:
            raise ValueError(
                f"Invalid ComponentType {value!r}. Valid values: {sorted(cls._valid)}"
            )
        return value


class ComponentStyle:
    DEFAULT = "default"
    HIGHLIGHT = "highlight"
    MUTED = "muted"
    DANGER = "danger"

    _valid = frozenset({"default", "highlight", "muted", "danger"})

    @classmethod
    def validate(cls, value: str) -> str:
        if value not in cls._valid:
            raise ValueError(
                f"Invalid ComponentStyle {value!r}. Valid values: {sorted(cls._valid)}"
            )
        return value
