import json

import fakeredis
import pytest

from ml_logger.backends.redis import RedisBackend
from ml_logger.serializers import JsonSerializer


def make_backend(initial=None):
    client = fakeredis.FakeRedis()
    backend = RedisBackend(client=client, key="ml:jobs")
    if initial is not None:
        client.set("ml:jobs", json.dumps(initial))
    return backend, client


def test_get_jobs_returns_empty_on_miss():
    backend, _ = make_backend()
    assert backend.get_jobs() == []


def test_get_jobs_parses_stored_value():
    jobs = [{"job_id": "run_1", "status": "running"}]
    backend, _ = make_backend(initial=jobs)
    assert backend.get_jobs() == jobs


def test_set_jobs_writes_encoded_string():
    backend, client = make_backend()
    jobs = [{"job_id": "run_1"}]
    result = backend.set_jobs(jobs)
    assert result is True
    raw = client.get("ml:jobs")
    assert json.loads(raw) == jobs


def test_round_trip():
    backend, _ = make_backend()
    jobs = [{"job_id": "a"}, {"job_id": "b"}]
    backend.set_jobs(jobs)
    assert backend.get_jobs() == jobs


def test_get_jobs_returns_empty_on_decode_error(monkeypatch):
    backend, client = make_backend()
    client.set("ml:jobs", b"not valid json {{{")
    result = backend.get_jobs()
    assert result == []


def test_set_jobs_returns_false_on_error(monkeypatch):
    backend, _ = make_backend()
    monkeypatch.setattr(backend._client, "set", lambda *a, **kw: (_ for _ in ()).throw(OSError("fail")))
    result = backend.set_jobs([{"job_id": "x"}])
    assert result is False


def test_custom_serializer_used():
    class UpperSerializer(JsonSerializer):
        def encode(self, jobs):
            return super().encode(jobs).upper()

        def decode(self, raw):
            if isinstance(raw, bytes):
                raw = raw.decode()
            return super().decode(raw.lower())

    client = fakeredis.FakeRedis()
    backend = RedisBackend(client=client, key="ml:jobs", serializer=UpperSerializer())
    jobs = [{"job_id": "run_1"}]
    backend.set_jobs(jobs)
    raw = client.get("ml:jobs").decode()
    assert raw == raw.upper()
    assert backend.get_jobs() == jobs


def test_from_url_constructs_backend():
    # fakeredis doesn't support from_url easily, so just verify the method
    # returns a RedisBackend with the right key when we pass a real-looking URL.
    # We monkeypatch redis.from_url to avoid a real network call.
    import redis as _redis
    client = fakeredis.FakeRedis()
    original = _redis.from_url
    _redis.from_url = lambda url, **kw: client
    try:
        backend = RedisBackend.from_url("redis://localhost:6379", key="custom:key")
        assert backend._key == "custom:key"
        assert backend._client is client
    finally:
        _redis.from_url = original
