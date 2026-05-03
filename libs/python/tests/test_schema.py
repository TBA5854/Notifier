import time

from ml_logger.schema import build_job


def _job(**overrides):
    defaults = dict(
        job_id="run_1",
        experiment_id="exp_1",
        name="Test Job",
        priority="high",
        tags=["a"],
        status="running",
        job_type="progress",
        data=[],
        notif={},
    )
    defaults.update(overrides)
    return build_job(**defaults)


def test_all_fields_present():
    j = _job()
    for key in ("job_id", "experiment_id", "name", "priority", "tags",
                "timestamp", "status", "type", "poll_time", "notif", "data"):
        assert key in j


def test_values_passed_through():
    j = _job(job_id="x", experiment_id="e", name="N", priority="low",
              tags=["t"], status="done", job_type="finished")
    assert j["job_id"] == "x"
    assert j["experiment_id"] == "e"
    assert j["name"] == "N"
    assert j["priority"] == "low"
    assert j["tags"] == ["t"]
    assert j["status"] == "done"
    assert j["type"] == "finished"


def test_timestamp_is_int_and_recent():
    before = int(time.time())
    j = _job()
    after = int(time.time())
    assert isinstance(j["timestamp"], int)
    assert before <= j["timestamp"] <= after


def test_data_and_notif_passed_through():
    data = [{"type": "kv", "title": "x", "data": {}}]
    n = {"title": "T", "body": "B"}
    j = _job(data=data, notif=n)
    assert j["data"] is data
    assert j["notif"] is n


def test_poll_time_default_and_override():
    assert _job()["poll_time"] == 0
    assert _job(poll_time=30)["poll_time"] == 30


def test_metrics_in_kv_component():
    """accuracy and f1_macro live inside a kv component's data dict."""
    metrics = {"accuracy": 0.91, "f1_macro": 0.88}
    component = {"type": "kv", "title": "Metrics", "data": metrics}
    j = _job(data=[component])
    assert j["data"][0]["data"]["accuracy"] == 0.91
    assert j["data"][0]["data"]["f1_macro"] == 0.88
