"""
notif.py — Notification payload builder.
"""

from __future__ import annotations

from .enums import NotifPriority

__all__ = ["notif"]


def notif(
    title: str,
    body: str,
    priority: str = NotifPriority.DEFAULT,
    ongoing: bool = False,
    silent: bool = False,
    color: str = "#2196F3",
    icon: str = "ic_sync",
) -> dict:
    """Build a notification payload.

    Parameters
    ----------
    title:    Notification title shown in the app bar.
    body:     Notification body text (metrics summary, error message…).
    priority: One of ``NotifPriority.*``.
    ongoing:  Whether the notification should be non-dismissable.
    silent:   Whether to suppress the alert sound / vibration.
    color:    Accent colour (hex string).
    icon:     Android drawable resource name.
    """
    NotifPriority.validate(priority)
    return {
        "title": title,
        "body": body,
        "style": {
            "priority": priority,
            "ongoing": ongoing,
            "silent": silent,
            "color": color,
            "icon": icon,
        },
    }
