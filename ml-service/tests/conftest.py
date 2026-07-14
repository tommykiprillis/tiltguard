"""Shared pytest fixtures.

Ensures model artifacts exist before the API tests run. If a full training run has
already produced artifacts they are reused; otherwise a small, fast model is trained on
freshly generated synthetic data so the test suite is self-contained regardless of run
order.
"""

from __future__ import annotations

import pytest

from app.generate_data import generate_sessions
from app.scoring import artifacts_exist, reset_bundle
from app.train import train_model


@pytest.fixture(scope="session", autouse=True)
def ensure_model() -> None:
    if not artifacts_exist():
        df = generate_sessions(n_samples=2_000, seed=7)
        train_model(df, seed=7, quick=True)
        reset_bundle()
