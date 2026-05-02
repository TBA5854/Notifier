"""
components.py — SDUI component builder functions.

Each function returns a ``dict`` matching the component shape expected
by the Redis ``ml:jobs`` schema.
"""

from __future__ import annotations

from typing import Any

from .enums import ComponentStyle, ComponentType

__all__ = ["kv", "table", "markdown", "plot"]


def kv(
    title: str,
    data: dict[str, Any],
    style: str = ComponentStyle.DEFAULT,
    collapsible: bool = False,
    collapsed_by_default: bool = False,
) -> dict:
    """Build a key-value component."""
    ComponentStyle.validate(style)
    return {
        "type": ComponentType.KV,
        "title": title,
        "style": style,
        "collapsible": collapsible,
        "collapsed_by_default": collapsed_by_default,
        "data": data,
    }


def table(
    title: str,
    data: list[dict],
    style: str = ComponentStyle.DEFAULT,
    collapsible: bool = True,
    collapsed_by_default: bool = True,
) -> dict:
    """Build a table component."""
    ComponentStyle.validate(style)
    return {
        "type": ComponentType.TABLE,
        "title": title,
        "style": style,
        "collapsible": collapsible,
        "collapsed_by_default": collapsed_by_default,
        "data": data,
    }


def markdown(
    title: str,
    data: str,
    style: str = ComponentStyle.MUTED,
    collapsible: bool = True,
    collapsed_by_default: bool = False,
) -> dict:
    """Build a markdown component."""
    ComponentStyle.validate(style)
    return {
        "type": ComponentType.MARKDOWN,
        "title": title,
        "style": style,
        "collapsible": collapsible,
        "collapsed_by_default": collapsed_by_default,
        "data": data,
    }


def plot(
    title: str,
    url: str,
    caption: str = "",
    style: str = ComponentStyle.DEFAULT,
    collapsible: bool = False,
    collapsed_by_default: bool = False,
) -> dict:
    """Build a plot component."""
    ComponentStyle.validate(style)
    return {
        "type": ComponentType.PLOT,
        "title": title,
        "style": style,
        "collapsible": collapsible,
        "collapsed_by_default": collapsed_by_default,
        "data": {"url": url, "caption": caption},
    }
