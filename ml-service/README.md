---
title: TiltGuard ML Service
emoji: 🎲
colorFrom: indigo
colorTo: purple
sdk: docker
app_port: 7860
pinned: false
license: mit
---

<!--
  The YAML front-matter above is the Hugging Face Space config. When this folder is
  pushed to a Docker Space, HF builds the Dockerfile and routes traffic to app_port 7860.
  Locally the front-matter is ignored; the README renders from the heading below.
-->

# TiltGuard — ML Scoring Service

Python 3.11 · FastAPI · scikit-learn. Scores a single live betting session and returns a
calibrated risk score, a risk band, and the strongest contributing factors.

See the repo-root [`CLAUDE.md`](../CLAUDE.md) for the full system design.

## Layout

```
ml-service/
├── app/
│   ├── schema.py          # feature contract, band thresholds, API models
│   ├── paths.py           # data/model locations (env-overridable)
│   ├── generate_data.py   # deterministic synthetic session generator
│   ├── train.py           # train + calibrate + evaluate + persist artifacts
│   ├── scoring.py         # load model, score, attribute top_factors
│   └── main.py            # FastAPI app: GET /health, POST /score
├── tests/                 # generator determinism, /score shape, band logic
├── data/                  # sessions.csv (generated, git-ignored)
├── model/                 # model.joblib, calibrator.joblib, feature_schema.json
├── requirements.txt
└── Dockerfile             # serves uvicorn on 0.0.0.0:7860
```

## Quickstart (local)

```bash
python -m venv .venv
# Windows: .venv\Scripts\activate    |  Unix: source .venv/bin/activate
pip install -r requirements.txt

python -m app.generate_data   # -> data/sessions.csv (~12k rows, deterministic)
python -m app.train           # -> model/*, prints ROC-AUC and precision@FPR
pytest -q                     # all tests
uvicorn app.main:app --host 0.0.0.0 --port 7860
```

## API

### `GET /health`
```json
{ "status": "ok", "model_loaded": true, "features": ["stake_escalation_ratio", "..."] }
```

### `POST /score`
Request body — the 8 session features:
```json
{
  "stake_escalation_ratio": 3.4,
  "loss_chase_score": 0.86,
  "session_duration_min": 190,
  "bets_per_min": 5.2,
  "deposit_velocity": 4.1,
  "time_of_day_bucket": 3,
  "max_single_loss": 420,
  "net_position": -560
}
```
Response:
```json
{
  "risk_score": 0.91,
  "risk_band": "red",
  "top_factors": [
    { "feature": "loss_chase_score", "contribution": 0.34, "value": 0.86 },
    { "feature": "net_position", "contribution": 0.27, "value": -560 },
    { "feature": "stake_escalation_ratio", "contribution": 0.18, "value": 3.4 }
  ]
}
```

Bands (thresholds single-sourced in `model/feature_schema.json`):
`green < 0.40 ≤ amber < 0.70 ≤ red`.

## Docker

```bash
docker build -t tiltguard-ml-service .
docker run -p 7860:7860 tiltguard-ml-service
```

The image trains the model at build time, so `/score` works immediately on boot. Deploy
as a Docker **Hugging Face Space** (free, no credit card) — port 7860 is the Space default.
