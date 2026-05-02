import json

from ml_logger.backends.stdout import StdoutBackend


def test_get_jobs_initially_empty():
    b = StdoutBackend()
    assert b.get_jobs() == []


def test_set_jobs_stores_and_returns_true():
    b = StdoutBackend()
    jobs = [{"job_id": "run_1"}]
    result = b.set_jobs(jobs)
    assert result is True
    assert b.get_jobs() == jobs


def test_get_jobs_returns_copy():
    b = StdoutBackend()
    jobs = [{"job_id": "run_1"}]
    b.set_jobs(jobs)
    got = b.get_jobs()
    got.append({"job_id": "run_2"})
    assert len(b.get_jobs()) == 1


def test_set_jobs_prints_json(capsys):
    b = StdoutBackend()
    jobs = [{"job_id": "run_1", "status": "running"}]
    b.set_jobs(jobs)
    captured = capsys.readouterr()
    printed = json.loads(captured.out)
    assert printed == jobs


def test_overwrite_replaces_previous():
    b = StdoutBackend()
    b.set_jobs([{"job_id": "old"}])
    b.set_jobs([{"job_id": "new"}])
    assert b.get_jobs() == [{"job_id": "new"}]
