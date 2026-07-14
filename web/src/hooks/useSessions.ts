import { useCallback, useEffect, useRef, useState } from "react";
import { ApiError, listSessions } from "../api/client";
import type { Session } from "../api/types";

export type ServiceStatus = "connecting" | "waking" | "online" | "error";

export interface UseSessions {
  sessions: Session[];
  status: ServiceStatus;
  error: string | null;
  lastUpdated: number | null;
  refresh: () => void;
  /** Merge a session (created optimistically) into the list by id. */
  upsert: (session: Session) => void;
}

function messageFor(e: unknown): string {
  if (e instanceof ApiError) return e.message;
  if (e instanceof Error) return e.message;
  return "Unknown error";
}

export function useSessions(pollMs = 4000): UseSessions {
  const [sessions, setSessions] = useState<Session[]>([]);
  const [status, setStatus] = useState<ServiceStatus>("connecting");
  const [error, setError] = useState<string | null>(null);
  const [lastUpdated, setLastUpdated] = useState<number | null>(null);

  const loadedOnce = useRef(false);
  const timer = useRef<number | null>(null);
  const kick = useRef<() => void>(() => {});

  const load = useCallback(async (signal: AbortSignal) => {
    try {
      const data = await listSessions({
        signal,
        maxAttempts: 6,
        onRetry: () => {
          // While retrying, surface the cold-start / reconnecting state.
          setStatus("waking");
        },
      });
      if (signal.aborted) return;
      setSessions(data);
      setLastUpdated(Date.now());
      setError(null);
      setStatus("online");
      loadedOnce.current = true;
    } catch (e) {
      if (signal.aborted) return;
      setError(messageFor(e));
      // Keep showing the last good data if we have some; otherwise it's a hard error.
      setStatus(loadedOnce.current ? "online" : "error");
    }
  }, []);

  useEffect(() => {
    let stopped = false;
    const ctrl = new AbortController();

    const tick = async () => {
      await load(ctrl.signal);
      if (stopped) return;
      timer.current = window.setTimeout(tick, pollMs);
    };
    kick.current = () => {
      if (timer.current) window.clearTimeout(timer.current);
      void tick();
    };
    void tick();

    return () => {
      stopped = true;
      ctrl.abort();
      if (timer.current) window.clearTimeout(timer.current);
    };
  }, [load, pollMs]);

  const refresh = useCallback(() => kick.current(), []);

  const upsert = useCallback((session: Session) => {
    setSessions((prev) => {
      const idx = prev.findIndex((s) => s.id === session.id);
      if (idx === -1) return [session, ...prev];
      const next = prev.slice();
      next[idx] = session;
      return next;
    });
  }, []);

  return { sessions, status, error, lastUpdated, refresh, upsert };
}
