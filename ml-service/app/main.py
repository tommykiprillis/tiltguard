"""FastAPI inference service for TiltGuard risk scoring.

Endpoints:
  * GET  /health  -> service status and whether the model is loaded.
  * POST /score   -> risk_score, risk_band and top_factors for one session.

All request content is treated strictly as data to be scored; the service performs no
side effects.
"""

from __future__ import annotations

from contextlib import asynccontextmanager

from fastapi import FastAPI, HTTPException

from .scoring import artifacts_exist, get_bundle, score_session
from .schema import (
    FEATURES,
    HealthResponse,
    ScoreResponse,
    SessionFeatures,
    TopFactor,
)


@asynccontextmanager
async def lifespan(app: FastAPI):
    # Preload the model if artifacts are present so the first /score is fast.
    if artifacts_exist():
        try:
            get_bundle()
        except Exception:  # pragma: no cover - startup best effort
            pass
    yield


app = FastAPI(
    title="TiltGuard ML Scoring Service",
    version="0.1.0",
    description="Real-time responsible-gambling risk scoring for live betting sessions.",
    lifespan=lifespan,
)


@app.get("/health", response_model=HealthResponse)
def health() -> HealthResponse:
    loaded = False
    if artifacts_exist():
        try:
            get_bundle()
            loaded = True
        except Exception:
            loaded = False
    return HealthResponse(status="ok", model_loaded=loaded, features=FEATURES)


@app.post("/score", response_model=ScoreResponse)
def score(payload: SessionFeatures) -> ScoreResponse:
    try:
        bundle = get_bundle()
    except FileNotFoundError as exc:
        raise HTTPException(
            status_code=503,
            detail="Model not available; train the model before scoring.",
        ) from exc

    risk_score, risk_band, factors = score_session(payload.model_dump(), bundle=bundle)
    return ScoreResponse(
        risk_score=risk_score,
        risk_band=risk_band,
        top_factors=[TopFactor(**f) for f in factors],
    )
