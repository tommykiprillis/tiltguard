# 🛡️ TiltGuard

**A real-time responsible-gambling risk engine.** TiltGuard scores live betting sessions for
risky patterns — stake escalation, loss chasing, binge play, deposit-velocity spikes,
late-night sessions — and triggers **tiered, supportive interventions** so an operator can
nudge or protect a player *before* harm compounds.

<!-- Replace OWNER/REPO after pushing to GitHub -->
[![CI](https://github.com/OWNER/REPO/actions/workflows/ci.yml/badge.svg)](https://github.com/OWNER/REPO/actions/workflows/ci.yml)
&nbsp;·&nbsp; Python · Java 17 · React 18 · **builds and deploys entirely on free tiers, no credit card**

> **Demo:** add a short screen capture at `docs/demo.gif` and it will render here.
>
> <!-- ![TiltGuard demo](docs/demo.gif) -->

---

## Why this exists

Player protection is the headline value of a modern sportsbook — it's the difference between
a durable, trusted brand and a regulatory liability. But "responsible gambling" is too often a
static footer link. TiltGuard reframes it as a **live, operational signal**: every session is
continuously scored, and the moment a player's behaviour tips from healthy into risky, the
system surfaces a proportionate, **non-judgmental** intervention:

- **green** — normal play; monitor only.
- **amber** — a soft nudge and a reality-check ("how are you feeling about your session?").
- **red** — protective prompts: a cool-off suggestion, a deposit-limit prompt, and links to
  free confidential support.

The messaging is deliberately supportive rather than punitive — the goal is to keep players in
control and in the game safely, not to shame them.

> ⚠️ TiltGuard runs on **synthetic data** and is a portfolio/demonstration project, not
> medical, clinical, or financial advice.

---

## What it does

- **Live sessions dashboard** — streaming sessions, each with a calibrated risk score, a
  colour-coded band, the top contributing factors, and the derived intervention. A metrics
  header tracks counts per band.
- **"Replay high-risk session"** — posts a scripted, escalating session and animates the band
  moving **green → amber → red** so the tiered interventions are visible in a 10-second demo.
- **Calibrated ML scoring** — a gradient-boosted model (isotonic-calibrated) over eight
  engineered features, with per-request factor attribution.
- **Tiered intervention engine** — maps the risk band plus behavioural signals to concrete,
  supportive actions.
- **Resilient to cold starts** — the UI retries with backoff and shows a "waking service"
  indicator, because free hosts sleep.

---

## Architecture

```mermaid
flowchart TD
    subgraph Browser
        W["web/ · React + TypeScript<br/>live dashboard, replay,<br/>intervention timeline"]
    end
    subgraph API["api-java/ · Spring Boot 3 (Java 17)"]
        A["session store (H2)<br/>intervention engine<br/>tiered rules"]
    end
    subgraph ML["ml-service/ · FastAPI (Python 3.11)"]
        M["scikit-learn scoring<br/>calibrated risk_score<br/>+ top_factors"]
    end

    W -->|"REST / JSON"| A
    A -->|"POST /score"| M
    M -->|"risk_score · band · factors"| A
    A -->|"sessions · interventions"| W
```

**Flow.** The dashboard talks only to the Spring Boot API. The API owns session state and the
intervention rulebook; for every session it calls the Python scoring service, which returns a
calibrated `risk_score`, a `risk_band` (`green`/`amber`/`red`), and the `top_factors` driving
the score. The API maps the band to a tiered intervention and records it. **Band thresholds are
single-sourced** in the model's `feature_schema.json` — never recomputed in a second service.

| Component    | Tech                                             | Free host (no card)                 | Port  |
|--------------|--------------------------------------------------|-------------------------------------|-------|
| `ml-service` | Python 3.11, FastAPI, scikit-learn, uvicorn      | Render (free Docker web service)    | 7860  |
| `api-java`   | Java 17, Spring Boot 3.3, H2 (in-memory)         | Render (free Docker web service)    | 8080  |
| `web`        | React 18, TypeScript, Vite, Tailwind             | Vercel                              | 5173  |

---

## Quick start (local, one command)

**Prerequisites:** Docker + Docker Compose.

```bash
docker compose up --build
```

| Service    | URL                                            |
|------------|------------------------------------------------|
| web        | http://localhost:5173                          |
| api        | http://localhost:8080 · `/swagger-ui.html`     |
| ml         | http://localhost:7860 · `/health`              |

Open **http://localhost:5173**, watch the auto-streamed sessions populate the board, then hit
**"Replay high-risk session"** to see a session escalate green → amber → red.

If a port is already taken, override the published host port(s) — the containers still talk to
each other internally, so only the browser-facing URLs change:

```bash
ML_HOST_PORT=7862 API_HOST_PORT=8081 WEB_HOST_PORT=5174 docker compose up --build
```

<details>
<summary>Run each service without Docker</summary>

```bash
# ML service (Python 3.11; 3.12 works locally)
cd ml-service && python -m venv .venv && . .venv/bin/activate
pip install -r requirements.txt
python -m app.train && uvicorn app.main:app --host 0.0.0.0 --port 7860

# API (Java 17)
cd api-java && ML_SERVICE_URL=http://localhost:7860 ./mvnw spring-boot:run

# Web (Node 20)
cd web && npm ci && VITE_API_BASE=http://localhost:8080 npm run dev
```
</details>

---

## Project structure

```
tiltguard/
├── docker-compose.yml       # full-stack local orchestration
├── render.yaml              # Render Blueprint: both backends, free tier
├── ml-service/              # Python FastAPI + scikit-learn scoring
├── api-java/                # Spring Boot BFF + intervention engine
├── web/                     # React + TypeScript dashboard  (→ Vercel)
├── .github/workflows/ci.yml # build + test all three services
└── CLAUDE.md                # design notes & conventions
```

---

## 🚀 Free deploy guide (no credit card)

Two backends on **Render** (free Docker web services, no card) + the web app on **Vercel**
(free). The repo ships a **`render.yaml` Blueprint**, so Render creates both backends in one
step and wires them together — no per-service clicking.

> The backends bind the platform's `$PORT`, so this works on any free Docker host that sets
> `$PORT` (Render, Railway, Fly, Koyeb, …). Render is the easiest no-card path.

### 1 · Push to GitHub

```bash
git remote add origin https://github.com/<you>/tiltguard.git
git push -u origin main
```

### 2 · Backends → Render Blueprint

1. Sign in at [render.com](https://render.com) (free, no card — GitHub/email signup).
2. **New → Blueprint** → connect your GitHub → pick the `tiltguard` repo. Render reads
   `render.yaml` and proposes two free web services: **`tiltguard-ml`** and **`tiltguard-api`**.
3. Click **Apply**. Render builds both from their Dockerfiles (the ML image trains the model at
   build; the API is a multi-stage Maven → JRE build). `TILTGUARD_CORS_ORIGINS` defaults to `*`.
4. When both are **Live**, note their URLs and verify:
   - `https://tiltguard-ml.onrender.com/health`
   - `https://tiltguard-api.onrender.com/actuator/health` · `…/swagger-ui.html`
5. **Wire the API to the ML service.** On the **`tiltguard-api`** service →
   **Environment** → set `ML_SERVICE_URL` to the ML service's **public URL**
   (e.g. `https://tiltguard-ml.onrender.com`) → **Save** (it redeploys). This one field is
   manual because Render's blueprint can't inject another service's public https URL.

   > First hit after idle is slow — see cold starts below.

### 3 · Web → Vercel

1. In [Vercel](https://vercel.com): **Add New → Project → import** the same GitHub repo.
2. Set **Root Directory** to `web` (Vercel auto-detects Vite; `vercel.json` is included).
3. Add an **Environment Variable**: `VITE_API_BASE` = your API URL, e.g.
   `https://tiltguard-api.onrender.com`.
4. **Deploy.** Note the URL, e.g. `https://tiltguard.vercel.app`.

### 4 · (optional) Lock down CORS

The API defaults to `TILTGUARD_CORS_ORIGINS=*`. To restrict it to your site, set that env var on
the **`tiltguard-api`** Render service to your Vercel URL and let it redeploy.

Done — three free live URLs, no card involved.

### ❄️ About cold starts

Free Render services **spin down after ~15 min idle**, so the first request after a quiet period
takes **~30–60s** while the container wakes (and the API's first `/score` also has to wake the ML
service). This is expected. The dashboard handles it gracefully: the API waits up to 30s on a
waking ML host, the browser retries with exponential backoff, and a **"waking the service…"**
banner shows until the backends respond.

---

## 🎥 Capturing the demo GIF

1. Run the stack locally (`docker compose up --build`) and open http://localhost:5173.
2. Let a few sessions stream in, then click **"Replay high-risk session"** to show the
   green → amber → red escalation and the interventions.
3. Record a ~10–15s clip:
   - **Windows:** [ScreenToGif](https://www.screentogif.com/) (free).
   - **macOS:** screen-record with `⇧⌘5`, then convert: `ffmpeg -i demo.mov -vf "fps=12,scale=960:-1" docs/demo.gif`
   - **Linux:** [Peek](https://github.com/phw/peek).
4. Save it to `docs/demo.gif` and uncomment the image line near the top of this README.

---

## Tests & CI

`.github/workflows/ci.yml` runs three jobs on every push/PR:

| Job          | What it does                                                       |
|--------------|-------------------------------------------------------------------|
| `ml-service` | `pip install` + `pytest` (generator determinism, `/score`, bands) |
| `api-java`   | `mvn test` (intervention rules, WebMvc slice, JPA persistence)    |
| `web`        | `npm ci` + `npm run build` (type-check + production bundle)        |

---

## License & disclaimer

MIT. TiltGuard is a demonstration built on **synthetic data**; it is not a clinical, medical, or
financial tool. If gambling is affecting you or someone you know, free confidential support is
available — e.g. GamCare (gamcare.org.uk) or the National Gambling Helpline on 0808 8020 133.
