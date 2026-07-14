"""Risk-band threshold logic."""

from __future__ import annotations

import pytest

from app.schema import DEFAULT_THRESHOLDS, band_for_score

AMBER = DEFAULT_THRESHOLDS["amber"]
RED = DEFAULT_THRESHOLDS["red"]


@pytest.mark.parametrize(
    "score,expected",
    [
        (0.0, "green"),
        (AMBER - 1e-9, "green"),
        (AMBER, "amber"),          # lower boundary is inclusive -> amber
        ((AMBER + RED) / 2, "amber"),
        (RED - 1e-9, "amber"),
        (RED, "red"),              # lower boundary is inclusive -> red
        (0.95, "red"),
        (1.0, "red"),
    ],
)
def test_band_for_score_boundaries(score, expected):
    assert band_for_score(score) == expected


def test_band_is_monotonic_non_decreasing():
    order = {"green": 0, "amber": 1, "red": 2}
    prev = -1
    s = 0.0
    while s <= 1.0:
        rank = order[band_for_score(s)]
        assert rank >= prev
        prev = rank
        s += 0.01


def test_custom_thresholds_override_defaults():
    thresholds = {"amber": 0.2, "red": 0.5}
    assert band_for_score(0.1, thresholds) == "green"
    assert band_for_score(0.3, thresholds) == "amber"
    assert band_for_score(0.6, thresholds) == "red"
