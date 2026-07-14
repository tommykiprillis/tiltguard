import { useCallback, useEffect, useState } from "react";
import { API_BASE, createAndScore } from "./api/client";
import { ColdStartBanner } from "./components/ColdStartBanner";
import { Header } from "./components/Header";
import { MetricsBar } from "./components/MetricsBar";
import { ReplaySpotlight } from "./components/ReplaySpotlight";
import { SessionList } from "./components/SessionList";
import { useReplay } from "./hooks/useReplay";
import { useSessions } from "./hooks/useSessions";
import { randomFeatures } from "./lib/scenarios";
import { randomPlayerId } from "./lib/format";

export default function App() {
  const { sessions, status, error, lastUpdated, refresh, upsert } = useSessions(4000);
  const { state: replay, run: runReplay, reset: resetReplay } = useReplay(upsert);

  const [autoOn, setAutoOn] = useState(true);
  const [addBusy, setAddBusy] = useState(false);

  const addOne = useCallback(async () => {
    setAddBusy(true);
    try {
      const s = await createAndScore(randomFeatures(), randomPlayerId(), { maxAttempts: 6 });
      upsert(s);
    } catch {
      // Failures surface through the service-status banner on the next poll.
    } finally {
      setAddBusy(false);
    }
  }, [upsert]);

  // Simulated live traffic: gently create + score a session on an interval.
  useEffect(() => {
    if (!autoOn) return;
    let cancelled = false;
    let timer: number;
    const loop = async () => {
      try {
        const s = await createAndScore(randomFeatures(), randomPlayerId(), { maxAttempts: 4 });
        if (!cancelled) upsert(s);
      } catch {
        /* ignore; status banner reflects connectivity */
      }
      if (!cancelled) timer = window.setTimeout(loop, 5500 + Math.random() * 2500);
    };
    timer = window.setTimeout(loop, 1400);
    return () => {
      cancelled = true;
      window.clearTimeout(timer);
    };
  }, [autoOn, upsert]);

  const onReplay = useCallback(() => {
    void runReplay();
  }, [runReplay]);

  return (
    <div className="flex min-h-screen flex-col">
      <Header
        status={status}
        lastUpdated={lastUpdated}
        autoOn={autoOn}
        onToggleAuto={() => setAutoOn((v) => !v)}
        onAddSession={addOne}
        addBusy={addBusy}
        onReplay={onReplay}
        replayBusy={replay.running}
      />

      <main className="mx-auto w-full max-w-7xl flex-1 space-y-5 px-4 py-6 sm:px-6">
        <ColdStartBanner status={status} error={error} onRetry={refresh} />

        <MetricsBar sessions={sessions} />

        <ReplaySpotlight state={replay} onDismiss={resetReplay} />

        <section>
          <div className="mb-3 flex items-end justify-between">
            <div>
              <h2 className="font-display text-base font-semibold text-slate-100">Live sessions</h2>
              <p className="text-xs text-slate-500">
                Scored in real time by the ML service · newest first
              </p>
            </div>
            {sessions.length > 24 && (
              <span className="text-xs text-slate-600">
                showing 24 of {sessions.length}
              </span>
            )}
          </div>
          <SessionList sessions={sessions} status={status} />
        </section>
      </main>

      <footer className="border-t border-white/5 px-4 py-5 text-center sm:px-6">
        <p className="text-xs text-slate-600">
          TiltGuard · synthetic data, for demonstration ·{" "}
          <a
            href={`${API_BASE}/swagger-ui.html`}
            target="_blank"
            rel="noreferrer"
            className="text-slate-500 underline decoration-white/20 underline-offset-2 hover:text-slate-300"
          >
            API docs
          </a>
        </p>
      </footer>
    </div>
  );
}
