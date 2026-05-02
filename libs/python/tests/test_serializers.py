import json

import pytest

from ml_logger.serializers import JsonSerializer


SAMPLE = [{"job_id": "run_1", "status": "running"}]


def test_encode_produces_valid_json():
    s = JsonSerializer()
    encoded = s.encode(SAMPLE)
    assert isinstance(encoded, str)
    assert json.loads(encoded) == SAMPLE


def test_round_trip():
    s = JsonSerializer()
    assert s.decode(s.encode(SAMPLE)) == SAMPLE


def test_decode_bytes():
    s = JsonSerializer()
    raw = json.dumps(SAMPLE).encode()
    assert s.decode(raw) == SAMPLE


def test_decode_bad_json_raises():
    s = JsonSerializer()
    with pytest.raises(Exception):
        s.decode("not json {{{")


def test_encode_empty_list():
    s = JsonSerializer()
    assert s.decode(s.encode([])) == []
