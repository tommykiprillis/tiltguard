"""Train and persist the TiltGuard risk model.

Pipeline:
  1. Load (or generate) the synthetic session dataset.
  2. Train a base ``GradientBoostingClassifier`` (kept for its feature importances).
  3. Fit a ``CalibratedClassifierCV`` (isotonic, internal CV) for well-calibrated
     probabilities.
  4. Evaluate ROC-AUC and precision at a low false-positive rate on a held-out test set.
  5. Persist ``model.joblib``, ``calibrator.joblib`` and ``feature_schema.json``
     (feature order, standardisation stats, risk directions, importances, band thresholds).
"""

from __future__ import annotations

import argparse
import json
from typing import Dict, Optional

import joblib
import numpy as np
import pandas as pd
from sklearn.calibration import CalibratedClassifierCV
from sklearn.ensemble import GradientBoostingClassifier
from sklearn.metrics import precision_score, roc_auc_score, roc_curve
from sklearn.model_selection import train_test_split

from .generate_data import generate_sessions
from .paths import (
    CALIBRATOR_FILE,
    DATA_FILE,
    MODEL_FILE,
    SCHEMA_FILE,
    ensure_dirs,
)
from .schema import DEFAULT_THRESHOLDS, FEATURES


def _base_estimator(seed: int, quick: bool) -> GradientBoostingClassifier:
    return GradientBoostingClassifier(
        random_state=seed,
        n_estimators=60 if quick else 200,
        learning_rate=0.1,
        max_depth=3,
        subsample=0.9,
    )


def _precision_at_fpr(
    y_true: np.ndarray, proba: np.ndarray, target_fpr: float = 0.05
) -> Dict[str, float]:
    """Precision achieved at the strictest threshold whose FPR <= target_fpr."""
    fpr, tpr, thresholds = roc_curve(y_true, proba)
    ok = np.where(fpr <= target_fpr)[0]
    idx = int(ok[-1]) if len(ok) else 0  # highest TPR still within the FPR budget
    thr = float(thresholds[idx])
    preds = (proba >= thr).astype(int)
    return {
        "target_fpr": target_fpr,
        "threshold": thr,
        "achieved_fpr": float(fpr[idx]),
        "recall": float(tpr[idx]),
        "precision": float(precision_score(y_true, preds, zero_division=0)),
    }


def _build_schema(
    X_train: pd.DataFrame, y_train: pd.Series, base: GradientBoostingClassifier
) -> dict:
    """Per-feature stats used at inference for per-instance factor attribution."""
    means, stds, signs = {}, {}, {}
    for f in FEATURES:
        col = X_train[f].to_numpy(dtype=float)
        means[f] = float(col.mean())
        stds[f] = float(col.std() or 1.0)  # guard against zero-variance features
        # Direction of risk: sign of correlation with the label.
        if col.std() == 0:
            signs[f] = 0.0
        else:
            corr = float(np.corrcoef(col, y_train.to_numpy(dtype=float))[0, 1])
            signs[f] = float(np.sign(corr)) if not np.isnan(corr) else 0.0

    importances = {
        f: float(imp) for f, imp in zip(FEATURES, base.feature_importances_)
    }
    return {
        "features": FEATURES,
        "means": means,
        "stds": stds,
        "signs": signs,
        "importances": importances,
        "thresholds": DEFAULT_THRESHOLDS,
    }


def train_model(
    df: pd.DataFrame, model_dir=None, seed: int = 42, quick: bool = False
) -> dict:
    """Train, evaluate and persist artifacts from an in-memory dataset.

    Returns a metrics dict.
    """
    ensure_dirs()
    X = df[FEATURES].copy()
    y = df["label"].astype(int)

    X_train, X_test, y_train, y_test = train_test_split(
        X, y, test_size=0.2, random_state=seed, stratify=y
    )

    # Fit on plain arrays (feature order fixed by FEATURES) so inference can pass a simple
    # list without tripping scikit-learn's "missing feature names" warning.
    X_train_arr = X_train.to_numpy()
    X_test_arr = X_test.to_numpy()

    # Base model: used for feature importances (and as the persisted "model").
    base = _base_estimator(seed, quick)
    base.fit(X_train_arr, y_train)

    # Calibrated probabilities via internal cross-validation (no prefit needed).
    calibrator = CalibratedClassifierCV(
        estimator=_base_estimator(seed, quick), method="isotonic", cv=5
    )
    calibrator.fit(X_train_arr, y_train)

    proba = calibrator.predict_proba(X_test_arr)[:, 1]
    auc = float(roc_auc_score(y_test, proba))
    p_at_fpr = _precision_at_fpr(y_test, proba, target_fpr=0.05)

    schema = _build_schema(X_train, y_train, base)

    # Persist artifacts.
    model_file = MODEL_FILE if model_dir is None else model_dir / "model.joblib"
    calib_file = CALIBRATOR_FILE if model_dir is None else model_dir / "calibrator.joblib"
    schema_file = SCHEMA_FILE if model_dir is None else model_dir / "feature_schema.json"
    if model_dir is not None:
        model_dir.mkdir(parents=True, exist_ok=True)

    joblib.dump(base, model_file)
    joblib.dump(calibrator, calib_file)
    schema_file.write_text(json.dumps(schema, indent=2), encoding="utf-8")

    return {
        "n_train": int(len(X_train)),
        "n_test": int(len(X_test)),
        "roc_auc": auc,
        "precision_at_fpr": p_at_fpr,
        "artifacts": {
            "model": str(model_file),
            "calibrator": str(calib_file),
            "schema": str(schema_file),
        },
    }


def run_training(
    data_path=None,
    n_samples: int = 12_000,
    seed: int = 42,
    quick: bool = False,
    regenerate: bool = False,
) -> dict:
    """Load data from disk (generating it if missing) and train."""
    path = data_path or DATA_FILE
    if regenerate or not path.exists():
        ensure_dirs()
        df = generate_sessions(n_samples, seed=seed)
        df.to_csv(path, index=False)
        print(f"Generated dataset -> {path} ({len(df):,} rows)")
    else:
        df = pd.read_csv(path)
        print(f"Loaded dataset <- {path} ({len(df):,} rows)")
    return train_model(df, seed=seed, quick=quick)


def _print_report(metrics: dict) -> None:
    p = metrics["precision_at_fpr"]
    print("\n=== TiltGuard model training report ===")
    print(f"  train / test sizes : {metrics['n_train']:,} / {metrics['n_test']:,}")
    print(f"  ROC-AUC (test)     : {metrics['roc_auc']:.4f}")
    print(
        f"  precision @ FPR<={p['target_fpr']:.0%} : {p['precision']:.4f} "
        f"(recall {p['recall']:.3f}, threshold {p['threshold']:.3f}, "
        f"actual FPR {p['achieved_fpr']:.3f})"
    )
    print("  artifacts:")
    for name, path in metrics["artifacts"].items():
        print(f"    - {name}: {path}")


def main() -> None:
    parser = argparse.ArgumentParser(description="Train the TiltGuard risk model.")
    parser.add_argument("--n-samples", type=int, default=12_000)
    parser.add_argument("--seed", type=int, default=42)
    parser.add_argument("--quick", action="store_true", help="Smaller/faster model.")
    parser.add_argument(
        "--regenerate", action="store_true", help="Regenerate the dataset before training."
    )
    args = parser.parse_args()

    metrics = run_training(
        n_samples=args.n_samples,
        seed=args.seed,
        quick=args.quick,
        regenerate=args.regenerate,
    )
    _print_report(metrics)


if __name__ == "__main__":
    main()
