"""Filesystem locations for data and model artifacts.

Paths are resolved relative to the ``ml-service/`` directory so the service behaves
the same whether launched via ``uvicorn``, ``python -m app.train``, pytest, or Docker.
Every location can be overridden with an environment variable.
"""

from __future__ import annotations

import os
from pathlib import Path

# ml-service/  (this file lives in ml-service/app/paths.py)
BASE_DIR = Path(__file__).resolve().parent.parent


def _resolve(env_var: str, default: Path) -> Path:
    override = os.environ.get(env_var)
    return Path(override).resolve() if override else default


DATA_DIR: Path = _resolve("TILTGUARD_DATA_DIR", BASE_DIR / "data")
MODEL_DIR: Path = _resolve("TILTGUARD_MODEL_DIR", BASE_DIR / "model")

DATA_FILE: Path = DATA_DIR / "sessions.csv"

MODEL_FILE: Path = MODEL_DIR / "model.joblib"
CALIBRATOR_FILE: Path = MODEL_DIR / "calibrator.joblib"
SCHEMA_FILE: Path = MODEL_DIR / "feature_schema.json"


def ensure_dirs() -> None:
    """Create the data and model directories if they do not exist."""
    DATA_DIR.mkdir(parents=True, exist_ok=True)
    MODEL_DIR.mkdir(parents=True, exist_ok=True)
