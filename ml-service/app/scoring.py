"""Model loading and per-session scoring.

Loads the persisted base model, calibrator and feature schema (lazily, once), produces a
calibrated ``risk_score``, maps it to a ``risk_band``, and attributes the score to the
strongest contributing features (``top_factors``).

Per-instance attribution: for each feature we compute a standardised, risk-signed push
``sign * (value - mean) / std`` and weight it by the model's global feature importance,
keeping only the positive (risk-increasing) pushes. Contributions are normalised to sum
to 1 across the returned factors, giving an interpretable "what drove this score" list.
"""

from __future__ import annotations

import json
import threading
from dataclasses import dataclass
from typing import Dict, List, Optional, Tuple

import joblib

from .paths import CALIBRATOR_FILE, MODEL_FILE, SCHEMA_FILE
from .schema import FEATURES, RiskBand, band_for_score


@dataclass
class ModelBundle:
    base: object
    calibrator: object
    schema: dict


_bundle: Optional[ModelBundle] = None
_lock = threading.Lock()


def artifacts_exist() -> bool:
    return MODEL_FILE.exists() and CALIBRATOR_FILE.exists() and SCHEMA_FILE.exists()


def load_bundle() -> ModelBundle:
    """Load artifacts from disk. Raises FileNotFoundError if any are missing."""
    if not artifacts_exist():
        raise FileNotFoundError(
            "Model artifacts not found. Run `python -m app.train` first "
            f"(expected in {MODEL_FILE.parent})."
        )
    base = joblib.load(MODEL_FILE)
    calibrator = joblib.load(CALIBRATOR_FILE)
    schema = json.loads(SCHEMA_FILE.read_text(encoding="utf-8"))
    return ModelBundle(base=base, calibrator=calibrator, schema=schema)


def get_bundle() -> ModelBundle:
    """Return the cached bundle, loading it on first use (thread-safe)."""
    global _bundle
    if _bundle is None:
        with _lock:
            if _bundle is None:
                _bundle = load_bundle()
    return _bundle


def reset_bundle() -> None:
    """Drop the cached bundle (used by tests after (re)training)."""
    global _bundle
    with _lock:
        _bundle = None


def _feature_vector(features: Dict[str, float]) -> List[float]:
    return [float(features[name]) for name in FEATURES]


def top_factors(
    features: Dict[str, float], schema: dict, k: int = 3
) -> List[Dict[str, float]]:
    """Rank features by their normalised, risk-increasing contribution."""
    means = schema["means"]
    stds = schema["stds"]
    signs = schema["signs"]
    importances = schema["importances"]

    raw: Dict[str, float] = {}
    for name in FEATURES:
        value = float(features[name])
        std = stds[name] or 1.0
        z = (value - means[name]) / std
        push = signs[name] * z  # positive => pushes toward risk
        raw[name] = importances[name] * max(push, 0.0)

    total = sum(raw.values())
    if total <= 0:
        # Fully average/low-risk session: fall back to global importances.
        ranked = sorted(FEATURES, key=lambda f: importances[f], reverse=True)[:k]
        return [
            {"feature": f, "contribution": round(importances[f], 4),
             "value": float(features[f])}
            for f in ranked
        ]

    ranked = sorted(raw.items(), key=lambda kv: kv[1], reverse=True)
    factors = []
    for name, contrib in ranked:
        if contrib <= 0:
            break
        factors.append(
            {
                "feature": name,
                "contribution": round(contrib / total, 4),
                "value": float(features[name]),
            }
        )
        if len(factors) == k:
            break
    return factors


def score_session(
    features: Dict[str, float], bundle: Optional[ModelBundle] = None
) -> Tuple[float, RiskBand, List[Dict[str, float]]]:
    """Score one session -> (risk_score, risk_band, top_factors)."""
    bundle = bundle or get_bundle()
    x = _feature_vector(features)
    proba = float(bundle.calibrator.predict_proba([x])[0][1])
    band = band_for_score(proba, bundle.schema.get("thresholds"))
    factors = top_factors(features, bundle.schema)
    return proba, band, factors
