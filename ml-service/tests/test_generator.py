"""Synthetic data generator: determinism, shape, balance, value ranges."""

from __future__ import annotations

import pandas as pd
import pandas.testing as pdt

from app.generate_data import generate_sessions
from app.schema import FEATURES


def test_generation_is_deterministic_for_same_seed():
    a = generate_sessions(n_samples=1_500, seed=123)
    b = generate_sessions(n_samples=1_500, seed=123)
    pdt.assert_frame_equal(a, b)


def test_different_seeds_produce_different_data():
    a = generate_sessions(n_samples=1_500, seed=1)
    b = generate_sessions(n_samples=1_500, seed=2)
    # Overwhelmingly likely to differ; assert they are not identical.
    assert not a.equals(b)


def test_shape_and_columns():
    df = generate_sessions(n_samples=2_000, seed=42)
    assert len(df) == 2_000
    assert list(df.columns) == FEATURES + ["label"]
    assert df["label"].isin([0, 1]).all()


def test_classes_are_roughly_balanced():
    df = generate_sessions(n_samples=12_000, seed=42, pos_ratio=0.5)
    positive_rate = df["label"].mean()
    assert 0.45 <= positive_rate <= 0.55


def test_feature_value_ranges_are_physical():
    df = generate_sessions(n_samples=3_000, seed=9)
    assert df["loss_chase_score"].between(0.0, 1.0).all()
    assert df["time_of_day_bucket"].isin([0, 1, 2, 3]).all()
    assert (df["session_duration_min"] > 0).all()
    assert (df["bets_per_min"] > 0).all()
    assert (df["stake_escalation_ratio"] > 0).all()
    assert (df["max_single_loss"] >= 0).all()
    assert (df["deposit_velocity"] >= 0).all()


def test_risky_class_carries_signal():
    df = generate_sessions(n_samples=6_000, seed=5)
    risky = df[df["label"] == 1]
    safe = df[df["label"] == 0]
    # Directional sanity: at-risk sessions escalate more and chase losses harder.
    assert risky["loss_chase_score"].mean() > safe["loss_chase_score"].mean()
    assert risky["stake_escalation_ratio"].mean() > safe["stake_escalation_ratio"].mean()
    assert risky["net_position"].mean() < safe["net_position"].mean()
