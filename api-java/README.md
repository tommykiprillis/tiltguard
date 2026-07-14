---
title: TiltGuard API
emoji: 🛡️
colorFrom: blue
colorTo: indigo
sdk: docker
app_port: 8080
pinned: false
license: mit
---

<!--
  The YAML front-matter above is the Hugging Face Space config. When this folder is
  pushed to a Docker Space, HF builds the Dockerfile and routes traffic to app_port 8080
  (the Spring Boot port). Set ML_SERVICE_URL and TILTGUARD_CORS_ORIGINS as Space
  variables — see the deploy guide in the repo-root README.
-->

# TiltGuard — API (BFF)

Java 17 · Spring Boot 3.3. The dashboard's single backend: owns session state, orchestrates
ML risk scoring, and runs the tiered intervention engine. See the repo-root
[`CLAUDE.md`](../CLAUDE.md) for the full system design.

## Endpoints

| Method & path                    | Purpose                                                        |
|----------------------------------|----------------------------------------------------------------|
| `POST /api/sessions`             | Ingest a session (unscored). Body: `{ playerId?, features{8} }`. |
| `GET  /api/sessions`             | List sessions with score, band, top factors and intervention.  |
| `GET  /api/sessions/{id}`        | Get one session.                                               |
| `POST /api/sessions/{id}/score`  | Call the ML `/score`, store the result, return the scored session. |
| `GET  /api/interventions`        | Derived intervention list for all scored sessions.            |
| `GET  /actuator/health`          | Liveness/readiness (used by the compose healthcheck).         |
| `GET  /swagger-ui.html`          | OpenAPI/Swagger UI.                                            |

## Tiered interventions

The `InterventionService` maps the ML `risk_band` plus behavioural **signals** (long session,
heavy loss, late-night, chasing, rising stakes, rapid deposits, fast tempo) to a supportive,
non-judgmental intervention:

| Band  | Tier                | Actions                                                         |
|-------|---------------------|----------------------------------------------------------------|
| green | `MONITOR`           | monitor only                                                   |
| amber | `SOFT_NUDGE`        | reality check + session-time & net-position reminders          |
| red   | `HARD_INTERVENTION` | reality check + deposit-limit prompt + cool-off + support links |

Band thresholds are **not** recomputed here — the band comes from the ML service (thresholds
are single-sourced in the model's `feature_schema.json`).

## Configuration

| Env var                  | Default                                        | Purpose                          |
|--------------------------|------------------------------------------------|----------------------------------|
| `ML_SERVICE_URL`         | `http://localhost:7860`                        | Base URL of the ML scoring service. |
| `TILTGUARD_CORS_ORIGINS` | `http://localhost:5173,http://localhost:3000`  | Allowed frontend origins (CSV).  |

Persistence is embedded in-memory **H2** (`create-drop`), so sessions reset on restart.

## Build & run

```bash
./mvnw test                                                   # 15 tests
ML_SERVICE_URL=http://localhost:7860 ./mvnw spring-boot:run   # http://localhost:8080

# or containerised (multi-stage build -> slim JRE, exposes 8080):
docker build -t tiltguard-api-java .
docker run -p 8080:8080 -e ML_SERVICE_URL=http://host.docker.internal:7860 tiltguard-api-java
```

## Tests

- `InterventionServiceTest` — tiered rules across green/amber/red, signal personalisation, tone.
- `SessionControllerTest` — `@WebMvcTest` slice with the ML `ScoringClient` and repository mocked.
- `BettingSessionPersistenceTest` — `@DataJpaTest` H2 round-trip (schema + `@ElementCollection`).
- `TiltGuardApiApplicationTests` — full context load.
