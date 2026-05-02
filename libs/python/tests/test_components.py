import pytest

from ml_logger import kv, table, markdown, plot
from ml_logger.enums import ComponentType, ComponentStyle


def test_kv_shape():
    c = kv("Metrics", {"loss": 0.1})
    assert c["type"] == ComponentType.KV
    assert c["title"] == "Metrics"
    assert c["data"] == {"loss": 0.1}
    assert c["style"] == ComponentStyle.DEFAULT
    assert c["collapsible"] is False
    assert c["collapsed_by_default"] is False


def test_kv_custom_style():
    c = kv("x", {}, style="highlight", collapsible=True, collapsed_by_default=True)
    assert c["style"] == "highlight"
    assert c["collapsible"] is True
    assert c["collapsed_by_default"] is True


def test_kv_bad_style():
    with pytest.raises(ValueError):
        kv("x", {}, style="nope")


def test_table_defaults():
    c = table("Results", [{"a": 1}])
    assert c["type"] == ComponentType.TABLE
    assert c["collapsible"] is True
    assert c["collapsed_by_default"] is True


def test_table_bad_style():
    with pytest.raises(ValueError):
        table("x", [], style="bad")


def test_markdown_defaults():
    c = markdown("Notes", "# hi")
    assert c["type"] == ComponentType.MARKDOWN
    assert c["style"] == ComponentStyle.MUTED
    assert c["data"] == "# hi"
    assert c["collapsible"] is True
    assert c["collapsed_by_default"] is False


def test_markdown_bad_style():
    with pytest.raises(ValueError):
        markdown("x", "y", style="unknown")


def test_plot_shape():
    c = plot("CM", url="s3://bucket/cm.png", caption="Val")
    assert c["type"] == ComponentType.PLOT
    assert c["data"]["url"] == "s3://bucket/cm.png"
    assert c["data"]["caption"] == "Val"
    assert c["collapsible"] is False


def test_plot_empty_caption():
    c = plot("CM", url="s3://x")
    assert c["data"]["caption"] == ""


def test_plot_bad_style():
    with pytest.raises(ValueError):
        plot("x", url="s3://x", style="bad")
