import { useCallback, useRef, useState } from "react";
import { createAndScore } from "../api/client";
import type { RiskBand, Session } from "../api/types";
import { REPLAY_STAGES, type ReplayStage } from "../lib/scenarios";
import { randomPlayerId } from "../lib/format";

export interface ReplayState {
  running: boolean;
  done: boolean;
  error: string | null;
  stageIndex: number; // -1 before the first stage resolves
  stage: ReplayStage | null;
  session: Session | null; // latest scored session for the current stage
  bands: (RiskBand | null)[]; // resolved band per stage (for the progress track)
}

const IDLE: ReplayState = {
  running: false,
  done: false,
  error: null,
  stageIndex: -1,
  stage: null,
  session: null,
  bands: REPLAY_STAGES.map(() => null),
};

const sleep = (ms: number) => new Promise((r) => setTimeout(r, ms));

export function useReplay(onSession: (s: Session) => void) {
  const [state, setState] = useState<ReplayState>(IDLE);
  const runningRef = useRef(false);

  const run = useCallback(async () => {
    if (runningRef.current) return;
    runningRef.current = true;
    setState({ ...IDLE, running: true, bands: REPLAY_STAGES.map(() => null) });

    const playerId = randomPlayerId();
    try {
      for (let i = 0; i < REPLAY_STAGES.length; i++) {
        const stage = REPLAY_STAGES[i];
        // Show the stage as "scoring" before the result arrives.
        setState((s) => ({ ...s, stageIndex: i, stage, session: null }));
        const session = await createAndScore(stage.features, playerId, {
          maxAttempts: 7,
        });
        onSession(session);
        setState((s) => {
          const bands = s.bands.slice();
          bands[i] = session.riskBand;
          return { ...s, stageIndex: i, stage, session, bands };
        });
        // Hold on each stage so the escalation is legible.
        await sleep(i === REPLAY_STAGES.length - 1 ? 900 : 1700);
      }
      setState((s) => ({ ...s, running: false, done: true }));
    } catch (e) {
      setState((s) => ({
        ...s,
        running: false,
        error: e instanceof Error ? e.message : "Replay failed",
      }));
    } finally {
      runningRef.current = false;
    }
  }, [onSession]);

  const reset = useCallback(() => {
    if (runningRef.current) return;
    setState(IDLE);
  }, []);

  return { state, run, reset };
}
