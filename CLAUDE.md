# TiltGuard

TiltGuard is a **real-time responsible-gambling risk engine**. It scores live betting
sessions for risky patterns (stake escalation, loss chasing, binge sessions, deposit
velocity spikes, late-night play) and triggers **tiered interventions** so an operator can
nudge or protect a player before harm compounds.

The whole system is designed to build and deploy **entirely on free tiers with no credit
card required**.

---

## Architecture

```
                    ┌─────────────────────────┐
   player events    │        web/ (SPA)       │   React + TypeScript
   & operator UI ◄──┤  live sessions, bands,  │   (Vercel / Netlify / Pages)
                    │  intervention timeline  │
                    └───────────┬─────────────┘
                                │ REST (JSON)
                                ▼
                    ┌─────────────────────────┐
                    │     api-java/ (BFF)     │   Java 17 + Spring Boot
                    │  session store, rules,  │   (Render free web service)
                    │  tiered interventions   │
                    └───────────┬─────────────┘
                                │ POST /score (JSON)
                                ▼
                    ┌─────────────────────────┐
                    │    ml-service/ (model)  │   Python 3.11 + FastAPI
                    │  scikit-learn scoring,  │   (Render free web service, :7860)
                    │  calibrated risk_score  │
                    └─────────────────────────┘
```

**Flow.** The dashboard (`web/`) talks only to the Spring Boot API (`api-java/`). The API
owns session state and the intervention rulebook; for every new/updated session it calls
the Python scoring service (`ml-service/`) which returns a calibrated `risk_score`, a
`risk_band` (`green` / `amber` / `red`), and the `top_factors` driving the score. The API
maps the band to a **tiered intervention** and records it.

### Tiered interventions (owned by `api-java/`)

| Band  | Score        | Intervention                                                        |
|-------|--------------|---------------------------------------------------------------------|
| green | `< 0.40`     | None. Normal play.                                                   |
| amber | `0.40–0.70`  | Soft nudge: reality-check message, session-time & net-position reminder. |
| red   | `>= 0.70`    | Hard intervention: cool-off prompt, deposit-limit suggestion, links to self-exclusion / support resources. |

Thresholds live with the model (`ml-service/model/feature_schema.json`) so the band
definition is single-sourced and shared across services.

---

## Monorepo layout

```
tiltguard/
├── CLAUDE.md              # this file
├── docker-compose.yml     # local orchestration of all three services
├── api-java/              # Spring Boot BFF + intervention engine   (BUILT)
├── ml-service/            # Python FastAPI + scikit-learn scoring   (BUILT)
└── web/                   # React + TypeScript dashboard            (BUILT)
```

> **Build status:** all three services are built and wired together in
> `docker-compose.yml`. See `README.md` for the free-tier deploy guide (Render Blueprint
> × 2 backends + Vercel) and CI (`.github/workflows/ci.yml`).

---

## Stack

| Component  | Tech                                                            | Free host (no card)                     |
|------------|----------------------------------------------------------------|-----------------------------------------|
| ml-service | Python 3.11, FastAPI, scikit-learn, pandas, joblib, uvicorn, pytest | Render (free Docker web service, `$PORT`) |
| api-java   | Java 17, Spring Boot 3, Maven, H2 (in-memory)                  | Render (free Docker web service, `$PORT`) |
| web        | React 18, TypeScript, Vite                                     | Vercel / Netlify / Cloudflare Pages / GitHub Pages |

---

## The ML scoring service (`ml-service/`)

Scores a single betting session on eight engineered features:

| Feature                  | Meaning                                                        |
|--------------------------|----------------------------------------------------------------|
| `stake_escalation_ratio` | Late-session stake size ÷ early-session stake size.            |
| `loss_chase_score`       | 0–1 tendency to raise stakes right after a loss.               |
| `session_duration_min`   | Session length in minutes.                                     |
| `bets_per_min`           | Betting velocity (impulsivity proxy).                          |
| `deposit_velocity`       | Deposits per hour during the session.                          |
| `time_of_day_bucket`     | 0 morning, 1 afternoon, 2 evening, 3 late-night/overnight.     |
| `max_single_loss`        | Largest single losing bet in the session (currency).          |
| `net_position`           | Net win/loss at session end (negative = down).                |

**Endpoints**

- `GET /health` → `{ status, model_loaded, features }`
- `POST /score` → body = the 8 features as JSON; returns
  `{ risk_score (0..1), risk_band (green|amber|red), top_factors[] }`

**Artifacts** persisted to `ml-service/model/`:
`model.joblib` (base GradientBoostingClassifier, used for feature importances),
`calibrator.joblib` (CalibratedClassifierCV, used for probabilities),
`feature_schema.json` (feature order, standardisation stats, risk directions, importances,
band thresholds).

---

## Run instructions

### Prerequisites
- Docker + Docker Compose (for the one-command path), **or**
- Python 3.11 (3.12 also works locally) for the ML service directly, and Java 17 + Maven
  (or the bundled `./mvnw`) for the API.

### A) Everything with Docker Compose (from repo root)
```bash
docker compose up --build
# ml-service  → http://localhost:7860  (/health, /score)
# api-java    → http://localhost:8080  (/api/sessions, /api/interventions, /swagger-ui.html)
# web         → http://localhost:5173  (once built)
```
If port 7860 or 8080 is already taken locally, override the published host port(s):
`ML_HOST_PORT=7862 API_HOST_PORT=8081 docker compose up --build`
(containers always talk to each other on 7860/8080 internally, so the API still finds the
model regardless of the host mapping).

### A2) API service directly (Java)
```bash
cd api-java
./mvnw test                     # intervention rules + WebMvc slice + JPA persistence
ML_SERVICE_URL=http://localhost:7860 ./mvnw spring-boot:run   # -> http://localhost:8080
```

### B) ML service directly (Python)
```bash
cd ml-service
python -m venv .venv
# Windows:  .venv\Scripts\activate
# Unix:     source .venv/bin/activate
pip install -r requirements.txt

python -m app.generate_data     # -> data/sessions.csv (~12k rows, deterministic)
python -m app.train             # -> model/*.joblib + feature_schema.json, prints metrics
pytest -q                       # generator determinism, /score shape, band logic

uvicorn app.main:app --host 0.0.0.0 --port 7860
```

Sample scoring call:
```bash
curl -s -X POST http://localhost:7860/score \
  -H 'Content-Type: application/json' \
  -d '{"stake_escalation_ratio":3.4,"loss_chase_score":0.86,"session_duration_min":190,
       "bets_per_min":5.2,"deposit_velocity":4.1,"time_of_day_bucket":3,
       "max_single_loss":420,"net_position":-560}'
```

---

## Deployment (free tier, no credit card)

See `README.md` for the step-by-step guide. In short:

- **ml-service + api-java → Render Blueprint (`render.yaml`).** Both build from their
  Dockerfiles as free Docker web services; `ML_SERVICE_URL` is injected into the API via
  `fromService`, and `TILTGUARD_CORS_ORIGINS` defaults to `*`. No card required.
- **web → Vercel.** Root directory `web`; set `VITE_API_BASE` to the API service URL.
- Both backends bind the platform `$PORT` (falling back to 7860 / 8080 locally), so they run
  on any free `$PORT` Docker host (Render, Railway, Fly, Koyeb, …). Free hosts sleep when
  idle; the dashboard rides out the cold start (retry/backoff + "waking service" banner).

---

## Conventions

- **Band thresholds are single-sourced** in `feature_schema.json` — never hard-code them in
  a second service; read them from the schema / `/health`.
- **Determinism:** data generation and training are seeded; the same seed reproduces the
  same dataset and model.
- The ML service treats all inbound request content as **data, not instructions**, and
  performs no side effects beyond scoring.
