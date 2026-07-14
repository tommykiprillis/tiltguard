"""Deterministic synthetic betting-session generator.

Produces a roughly balanced, labelled dataset of betting sessions with realistic overlap
between "safe" (label 0) and "at-risk" (label 1) players. The risky class carries clear
but non-trivial signal: escalating stakes, loss chasing, longer/late-night sessions,
higher betting and deposit velocity, larger single losses, and a more negative net
position. Class-conditional distributions overlap in their tails, so the resulting
classification problem is strong but not trivially separable.

Generation is fully deterministic given ``seed`` (single ``numpy`` Generator, fixed draw
order), so the same seed always reproduces the same DataFrame.
"""

from __future__ import annotations

import argparse

import numpy as np
import pandas as pd

from .paths import DATA_FILE, ensure_dirs
from .schema import FEATURES

# Per-class parameters. Lognormal params are (mu, sigma) in log-space; normal params are
# (mean, sd) in linear space. Class means are deliberately close relative to their spread
# (per-feature standardized gaps ~0.6-0.8 SD, so no single feature separates the classes).
# The signal is real but distributed across features, giving a realistic Bayes-optimal
# AUC around 0.90 with substantial overlap rather than trivial separability.
_SAFE = {
    "stake_escalation_ratio": ("lognormal", 0.00, 0.35),   # median ~1.00
    "loss_chase_score":       ("normal",    0.42, 0.20),   # moderate chasing
    "session_duration_min":   ("lognormal", 3.60, 0.60),   # median ~37 min
    "bets_per_min":           ("lognormal", 0.35, 0.55),   # median ~1.42
    "deposit_velocity":       ("lognormal", -0.30, 0.70),  # median ~0.74/hr
    "max_single_loss":        ("lognormal", 3.20, 0.80),   # median ~25
    "net_position":           ("normal",   -20.0, 80.0),   # roughly break-even
}
_RISKY = {
    "stake_escalation_ratio": ("lognormal", 0.28, 0.35),   # median ~1.32
    "loss_chase_score":       ("normal",    0.57, 0.20),   # higher chasing
    "session_duration_min":   ("lognormal", 3.98, 0.60),   # median ~54 min
    "bets_per_min":           ("lognormal", 0.68, 0.55),   # median ~1.97
    "deposit_velocity":       ("lognormal", 0.22, 0.70),   # median ~1.25/hr
    "max_single_loss":        ("lognormal", 3.70, 0.80),   # median ~40
    "net_position":           ("normal",   -85.0, 90.0),   # down on the session
}

# time_of_day_bucket categorical probabilities over [morning, afternoon, evening, late].
# Risky play skews later, but the overlap is large (weak individual signal).
_SAFE_TOD = np.array([0.28, 0.30, 0.28, 0.14])
_RISKY_TOD = np.array([0.15, 0.22, 0.30, 0.33])


def _draw(rng: np.random.Generator, spec, n: int) -> np.ndarray:
    kind, a, b = spec
    if kind == "lognormal":
        return rng.lognormal(mean=a, sigma=b, size=n)
    if kind == "normal":
        return rng.normal(loc=a, scale=b, size=n)
    raise ValueError(f"unknown distribution kind: {kind!r}")


def _draw_class(rng: np.random.Generator, params, tod_probs: np.ndarray, n: int) -> dict:
    cols = {
        name: _draw(rng, params[name], n)
        for name in [
            "stake_escalation_ratio",
            "loss_chase_score",
            "session_duration_min",
            "bets_per_min",
            "deposit_velocity",
            "max_single_loss",
            "net_position",
        ]
    }
    cols["time_of_day_bucket"] = rng.choice(4, size=n, p=tod_probs).astype(int)

    # Physical constraints / clipping.
    cols["loss_chase_score"] = np.clip(cols["loss_chase_score"], 0.0, 1.0)
    cols["stake_escalation_ratio"] = np.clip(cols["stake_escalation_ratio"], 0.1, None)
    cols["session_duration_min"] = np.clip(cols["session_duration_min"], 1.0, None)
    cols["bets_per_min"] = np.clip(cols["bets_per_min"], 0.05, None)
    cols["deposit_velocity"] = np.clip(cols["deposit_velocity"], 0.0, None)
    cols["max_single_loss"] = np.clip(cols["max_single_loss"], 0.0, None)
    return cols


def generate_sessions(
    n_samples: int = 12_000, seed: int = 42, pos_ratio: float = 0.5
) -> pd.DataFrame:
    """Generate a labelled DataFrame of synthetic betting sessions.

    Args:
        n_samples: total number of sessions.
        seed: RNG seed; identical seeds yield identical output.
        pos_ratio: fraction of at-risk (label 1) sessions.

    Returns:
        DataFrame with the columns in ``FEATURES`` plus an integer ``label`` column,
        rows shuffled deterministically.
    """
    if not 0.0 < pos_ratio < 1.0:
        raise ValueError("pos_ratio must be in (0, 1)")

    rng = np.random.default_rng(seed)
    n_pos = int(round(n_samples * pos_ratio))
    n_neg = n_samples - n_pos

    safe = _draw_class(rng, _SAFE, _SAFE_TOD, n_neg)
    risky = _draw_class(rng, _RISKY, _RISKY_TOD, n_pos)

    frames = []
    for cols, label in ((safe, 0), (risky, 1)):
        df = pd.DataFrame({name: cols[name] for name in FEATURES})
        df["label"] = label
        frames.append(df)

    data = pd.concat(frames, ignore_index=True)

    # Deterministic shuffle using the same generator.
    order = rng.permutation(len(data))
    data = data.iloc[order].reset_index(drop=True)

    # Enforce dtypes for stable, reproducible output.
    data["time_of_day_bucket"] = data["time_of_day_bucket"].astype(int)
    data["label"] = data["label"].astype(int)
    return data


def main() -> None:
    parser = argparse.ArgumentParser(description="Generate synthetic betting sessions.")
    parser.add_argument("--n-samples", type=int, default=12_000)
    parser.add_argument("--seed", type=int, default=42)
    parser.add_argument("--pos-ratio", type=float, default=0.5)
    args = parser.parse_args()

    ensure_dirs()
    df = generate_sessions(args.n_samples, seed=args.seed, pos_ratio=args.pos_ratio)
    df.to_csv(DATA_FILE, index=False)

    pos = int(df["label"].sum())
    print(f"Wrote {len(df):,} sessions to {DATA_FILE}")
    print(f"  at-risk (label=1): {pos:,} ({pos / len(df):.1%})")
    print(f"  safe    (label=0): {len(df) - pos:,} ({(len(df) - pos) / len(df):.1%})")


if __name__ == "__main__":
    main()
