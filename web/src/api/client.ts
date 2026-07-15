import type {
  CreateSessionRequest,
  Intervention,
  Session,
  SessionFeatures,
} from "./types";

export const API_BASE = (
  import.meta.env.VITE_API_BASE ?? "http://localhost:8080"
).replace(/\/+$/, "");

/** Raised after all retries are exhausted (or on a non-retryable client error). */
export class ApiError extends Error {
  constructor(
    message: string,
    readonly status?: number,
    readonly retryable = false,
  ) {
    super(message);
    this.name = "ApiError";
  }
}

export interface RetryInfo {
  attempt: number; // 1-based index of the attempt that just failed
  maxAttempts: number;
  error: unknown;
  nextDelayMs: number;
}

interface RequestOptions {
  method?: string;
  body?: unknown;
  timeoutMs?: number;
  maxAttempts?: number;
  /** Called each time a request fails and a retry is scheduled (cold-start signal). */
  onRetry?: (info: RetryInfo) => void;
  signal?: AbortSignal;
}

const sleep = (ms: number) => new Promise((r) => setTimeout(r, ms));

/** Exponential backoff with jitter, capped. */
function backoffDelay(attempt: number): number {
  const base = 700;
  const cap = 8000;
  const exp = Math.min(cap, base * 2 ** (attempt - 1));
  return Math.round(exp / 2 + Math.random() * (exp / 2));
}

function isRetryableStatus(status: number): boolean {
  // 502/503/504 are the classic "free host still waking up" responses.
  return status === 408 || status === 425 || status === 429 || status >= 500;
}

async function request<T>(path: string, opts: RequestOptions = {}): Promise<T> {
  const {
    method = "GET",
    body,
    // Generous per-attempt timeout so a single request can ride through a free-tier cold
    // start (the API in turn waits up to ~30s on a waking ML host).
    timeoutMs = 25000,
    maxAttempts = 5,
    onRetry,
    signal,
  } = opts;

  let lastError: unknown;
  for (let attempt = 1; attempt <= maxAttempts; attempt++) {
    const ctrl = new AbortController();
    const onAbort = () => ctrl.abort();
    if (signal) {
      if (signal.aborted) ctrl.abort();
      else signal.addEventListener("abort", onAbort, { once: true });
    }
    const timer = setTimeout(() => ctrl.abort(), timeoutMs);
    try {
      const res = await fetch(`${API_BASE}${path}`, {
        method,
        headers: body ? { "Content-Type": "application/json" } : undefined,
        body: body ? JSON.stringify(body) : undefined,
        signal: ctrl.signal,
      });

      if (!res.ok) {
        const retryable = isRetryableStatus(res.status);
        const err = new ApiError(
          `Request failed (${res.status})`,
          res.status,
          retryable,
        );
        if (!retryable) throw err;
        lastError = err;
      } else {
        // 204 or empty body safe-guard.
        const text = await res.text();
        return (text ? JSON.parse(text) : undefined) as T;
      }
    } catch (e) {
      // User-initiated abort: stop immediately.
      if (signal?.aborted) throw new ApiError("Request aborted", undefined, false);
      if (e instanceof ApiError && !e.retryable) throw e;
      lastError = e;
    } finally {
      clearTimeout(timer);
      if (signal) signal.removeEventListener("abort", onAbort);
    }

    if (attempt < maxAttempts) {
      const nextDelayMs = backoffDelay(attempt);
      onRetry?.({ attempt, maxAttempts, error: lastError, nextDelayMs });
      await sleep(nextDelayMs);
    }
  }

  throw new ApiError(
    "The service is unavailable after several attempts.",
    undefined,
    true,
  );
}

// --- Typed endpoints --------------------------------------------------------
export function listSessions(opts?: RequestOptions): Promise<Session[]> {
  return request<Session[]>("/api/sessions", opts);
}

export function listInterventions(opts?: RequestOptions): Promise<Intervention[]> {
  return request<Intervention[]>("/api/interventions", opts);
}

export function createSession(
  req: CreateSessionRequest,
  opts?: RequestOptions,
): Promise<Session> {
  return request<Session>("/api/sessions", { ...opts, method: "POST", body: req });
}

export function scoreSession(id: number, opts?: RequestOptions): Promise<Session> {
  return request<Session>(`/api/sessions/${id}/score`, { ...opts, method: "POST" });
}

/** Convenience: create a session and immediately score it. */
export async function createAndScore(
  features: SessionFeatures,
  playerId: string,
  opts?: RequestOptions,
): Promise<Session> {
  const created = await createSession({ playerId, features }, opts);
  return scoreSession(created.id, opts);
}
