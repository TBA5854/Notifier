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
                "timestamp", "status", "type", "notif", "data"):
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
