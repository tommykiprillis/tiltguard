"""Feature contract, band thresholds, and API request/response models.

This module is the single source of truth for:
  * the canonical feature ordering (`FEATURES`),
  * the risk-band thresholds (`DEFAULT_THRESHOLDS`) and band logic (`band_for_score`),
  * the Pydantic models used by the FastAPI service.

Band thresholds are also persisted into `feature_schema.json` at train time so every
consumer (this service, and the Java API) reads one definition.
"""

from __future__ import annotations

from typing import Dict, List, Literal

from pydantic import BaseModel, Field

# Canonical feature order. Model input vectors and the schema stats follow this order.
FEATURES: List[str] = [
    "stake_escalation_ratio",
    "loss_chase_score",
    "session_duration_min",
    "bets_per_min",
    "deposit_velocity",
    "time_of_day_bucket",
    "max_single_loss",
    "net_position",
]

RiskBand = Literal["green", "amber", "red"]

# green:  score < amber
# amber:  amber <= score < red
# red:    score >= red
DEFAULT_THRESHOLDS: Dict[str, float] = {"amber": 0.40, "red": 0.70}


def band_for_score(score: float, thresholds: Dict[str, float] | None = None) -> RiskBand:
    """Map a calibrated risk score in [0, 1] to a risk band."""
    thr = thresholds or DEFAULT_THRESHOLDS
    if score >= thr["red"]:
        return "red"
    if score >= thr["amber"]:
        return "amber"
    return "green"


# --------------------------------------------------------------------------- #
# API models
# --------------------------------------------------------------------------- #
class SessionFeatures(BaseModel):
    """Features for a single live betting session."""

    stake_escalation_ratio: float = Field(
        ..., ge=0, description="Late-session stake size / early-session stake size."
    )
    loss_chase_score: float = Field(
        ..., ge=0, le=1, description="0-1 tendency to raise stakes right after a loss."
    )
    session_duration_min: float = Field(
        ..., ge=0, description="Session length in minutes."
    )
    bets_per_min: float = Field(..., ge=0, description="Betting velocity.")
    deposit_velocity: float = Field(
        ..., ge=0, description="Deposits per hour during the session."
    )
    time_of_day_bucket: int = Field(
        ...,
        ge=0,
        le=3,
        description="0 morning, 1 afternoon, 2 evening, 3 late-night/overnight.",
    )
    max_single_loss: float = Field(
        ..., ge=0, description="Largest single losing bet (currency)."
    )
    net_position: float = Field(
        ..., description="Net win/loss at session end (negative = down)."
    )

    model_config = {
        "json_schema_extra": {
            "example": {
                "stake_escalation_ratio": 3.4,
                "loss_chase_score": 0.86,
                "session_duration_min": 190,
                "bets_per_min": 5.2,
                "deposit_velocity": 4.1,
                "time_of_day_bucket": 3,
                "max_single_loss": 420,
                "net_position": -560,
            }
        }
    }


class TopFactor(BaseModel):
    """A single feature's contribution to the risk score."""

    feature: str
    contribution: float = Field(
        ..., description="Share (0-1) of the upward risk push attributed to this feature."
    )
    value: float = Field(..., description="The feature value that was scored.")


class ScoreResponse(BaseModel):
    risk_score: float = Field(..., ge=0, le=1)
    risk_band: RiskBand
    top_factors: List[TopFactor]


class HealthResponse(BaseModel):
    status: str
    model_loaded: bool
    features: List[str]
