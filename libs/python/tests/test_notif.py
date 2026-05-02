import pytest

from ml_logger import notif
from ml_logger.enums import NotifPriority


def test_notif_shape():
    n = notif("Title", "Body")
    assert n["title"] == "Title"
    assert n["body"] == "Body"
    assert "style" in n


def test_notif_defaults():
    n = notif("T", "B")
    s = n["style"]
    assert s["priority"] == NotifPriority.DEFAULT
    assert s["ongoing"] is False
    assert s["silent"] is False
    assert s["color"] == "#2196F3"
    assert s["icon"] == "ic_sync"


def test_notif_custom_values():
    n = notif(
        "T", "B",
        priority="high",
        ongoing=True,
        silent=True,
        color="#F44336",
        icon="ic_error",
    )
    s = n["style"]
    assert s["priority"] == "high"
    assert s["ongoing"] is True
    assert s["silent"] is True
    assert s["color"] == "#F44336"
    assert s["icon"] == "ic_error"


def test_notif_bad_priority():
    with pytest.raises(ValueError):
        notif("T", "B", priority="urgent")
