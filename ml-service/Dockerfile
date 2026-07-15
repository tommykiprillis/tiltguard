# TiltGuard ML scoring service.
# Targets Python 3.11 and serves uvicorn on 0.0.0.0:7860 (Hugging Face Space default).
FROM python:3.11-slim

ENV PYTHONUNBUFFERED=1 \
    PYTHONDONTWRITEBYTECODE=1 \
    PIP_NO_CACHE_DIR=1 \
    PIP_DISABLE_PIP_VERSION_CHECK=1

WORKDIR /app

# Install dependencies first for better layer caching.
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt

# Application code.
COPY app ./app

# Bake the model into the image: generate synthetic data + train at build time so the
# Space is self-contained and /score works immediately on boot.
RUN python -m app.train

EXPOSE 7860

# Bind the platform-provided $PORT when present (Render, Railway, Fly, …); fall back to
# 7860 for local/docker-compose. Shell form so ${PORT} is expanded at runtime.
CMD uvicorn app.main:app --host 0.0.0.0 --port ${PORT:-7860}
