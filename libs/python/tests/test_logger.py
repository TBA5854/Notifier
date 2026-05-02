from ml_logger import MLJobLogger
from ml_logger.backends.base import BaseBackend
from ml_logger.enums import JobStatus, JobType


class FakeBackend(BaseBackend):
    def __init__(self, initial=None, fail=False):
        self.jobs = list(initial or [])
        self.fail = fail

    def get_jobs(self):
        return list(self.jobs)

    def set_jobs(self, jobs):
        if self.fail:
            return False
        self.jobs = list(jobs)
        return True


def make_logger(backend=None, job_id="run_1"):
    return MLJobLogger(
        backend=backend or FakeBackend(),
        experiment_id="exp_1",
        name="Test Job",
        job_id=job_id,
        priority="high",
        tags=["test"],
    )


def _notif():
    return {"title": "T", "body": "B", "style": {"priority": "low", "ongoing": False,
            "silent": False, "color": "#fff", "icon": "ic_sync"}}


def test_progress_sets_status_and_type():
    backend = FakeBackend()
    logger = make_logger(backend)
    logger.progress([], _notif())
    job = backend.jobs[0]
    assert job["status"] == JobStatus.RUNNING
    assert job["type"] == JobType.PROGRESS


def test_error_sets_status_and_type():
    backend = FakeBackend()
    logger = make_logger(backend)
    logger.error([], _notif())
    job = backend.jobs[0]
    assert job["status"] == JobStatus.FAILED
    assert job["type"] == JobType.ERROR


def test_finished_sets_status_and_type():
    backend = FakeBackend()
    logger = make_logger(backend)
    logger.finished([], _notif())
    job = backend.jobs[0]
    assert job["status"] == JobStatus.DONE
    assert job["type"] == JobType.FINISHED


def test_upsert_replaces_existing_job():
    backend = FakeBackend()
    logger = make_logger(backend, job_id="run_1")
    logger.progress([], _notif())
    logger.progress([], _notif())
    assert len(backend.jobs) == 1
    assert backend.jobs[0]["job_id"] == "run_1"


def test_append_new_job():
    backend = FakeBackend()
    l1 = make_logger(backend, job_id="run_1")
    l2 = make_logger(backend, job_id="run_2")
    l1.progress([], _notif())
    l2.progress([], _notif())
    assert len(backend.jobs) == 2
    ids = {j["job_id"] for j in backend.jobs}
    assert ids == {"run_1", "run_2"}


def test_backend_failure_returns_false_without_raising():
    backend = FakeBackend(fail=True)
    logger = make_logger(backend)
    result = logger.progress([], _notif())
    assert result is False


def test_job_id_auto_generated():
    logger = MLJobLogger(
        backend=FakeBackend(),
        experiment_id="e",
        name="n",
    )
    assert len(logger.job_id) == 36  # uuid4


def test_job_contains_metadata():
    backend = FakeBackend()
    logger = make_logger(backend, job_id="run_meta")
    data = [{"type": "kv", "title": "x", "data": {}}]
    logger.progress(data, _notif())
    job = backend.jobs[0]
    assert job["experiment_id"] == "exp_1"
    assert job["name"] == "Test Job"
    assert job["priority"] == "high"
    assert job["tags"] == ["test"]
    assert job["data"] == data
    assert isinstance(job["timestamp"], int)
