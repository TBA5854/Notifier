"""
builder.py — Fluent SDUI component builder.

Usage::

    from ml_logger import SduiBuilder

    data = (
        SduiBuilder()
        .kv("Metrics", {"epoch": 3, "loss": 0.55, "accuracy": 0.78, "f1_macro": 0.72})
        .kv("Best So Far", {"best_accuracy": 0.78, "best_f1_macro": 0.72}, style="highlight")
        .table("Per-class F1", [
            {"class": "cat", "f1": 0.69},
            {"class": "dog", "f1": 0.75},
        ])
        .markdown("Notes", "## Status\\n- Training stable")
        .build()
    )
"""

from __future__ import annotations

from . import components as _c

__all__ = ["SduiBuilder"]


class SduiBuilder:
    """Chainable builder for the ``data`` component list."""

    def __init__(self) -> None:
        self._items: list[dict] = []

    def kv(
        self,
        title: str,
        data: dict,
        *,
        style: str = "default",
        collapsible: bool = False,
        collapsed_by_default: bool = False,
    ) -> "SduiBuilder":
        self._items.append(_c.kv(title, data, style=style, collapsible=collapsible, collapsed_by_default=collapsed_by_default))
        return self

    def table(
        self,
        title: str,
        data: list[dict],
        *,
        style: str = "default",
        collapsible: bool = True,
        collapsed_by_default: bool = True,
    ) -> "SduiBuilder":
        self._items.append(_c.table(title, data, style=style, collapsible=collapsible, collapsed_by_default=collapsed_by_default))
        return self

    def markdown(
        self,
        title: str,
        data: str,
        *,
        style: str = "muted",
        collapsible: bool = True,
        collapsed_by_default: bool = False,
    ) -> "SduiBuilder":
        self._items.append(_c.markdown(title, data, style=style, collapsible=collapsible, collapsed_by_default=collapsed_by_default))
        return self

    def plot(
        self,
        title: str,
        url: str,
        caption: str = "",
        *,
        style: str = "default",
        collapsible: bool = False,
        collapsed_by_default: bool = False,
    ) -> "SduiBuilder":
        self._items.append(_c.plot(title, url, caption=caption, style=style, collapsible=collapsible, collapsed_by_default=collapsed_by_default))
        return self

    def build(self) -> list[dict]:
        """Return the assembled component list."""
        return list(self._items)
