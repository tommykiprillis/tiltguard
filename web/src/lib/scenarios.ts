import type { SessionFeatures } from "../api/types";

/** Clamp helper. */
const clamp = (v: number, lo: number, hi: number) => Math.min(hi, Math.max(lo, v));
const jitter = (v: number, pct: number) => v * (1 + (Math.random() * 2 - 1) * pct);

type Archetype = "safe" | "mid" | "risky";

const ARCHETYPES: Record<Archetype, SessionFeatures> = {
  safe: {
    stakeEscalationRatio: 1.05,
    lossChaseScore: 0.2,
    sessionDurationMin: 26,
    betsPerMin: 1.0,
    depositVelocity: 0.3,
    timeOfDayBucket: 1,
    maxSingleLoss: 15,
    netPosition: 8,
  },
  mid: {
    stakeEscalationRatio: 1.65,
    lossChaseScore: 0.52,
    sessionDurationMin: 68,
    betsPerMin: 1.8,
    depositVelocity: 1.3,
    timeOfDayBucket: 2,
    maxSingleLoss: 60,
    netPosition: -85,
  },
  risky: {
    stakeEscalationRatio: 3.1,
    lossChaseScore: 0.85,
    sessionDurationMin: 175,
    betsPerMin: 5.0,
    depositVelocity: 4.0,
    timeOfDayBucket: 3,
    maxSingleLoss: 380,
    netPosition: -480,
  },
};

/** Pick an archetype with a bias toward calmer sessions, then jitter it. */
export function randomFeatures(): SessionFeatures {
  const roll = Math.random();
  const arch: Archetype = roll < 0.45 ? "safe" : roll < 0.78 ? "mid" : "risky";
  const base = ARCHETYPES[arch];
  return {
    stakeEscalationRatio: round2(clamp(jitter(base.stakeEscalationRatio, 0.25), 0.6, 5)),
    lossChaseScore: round2(clamp(jitter(base.lossChaseScore, 0.25), 0, 1)),
    sessionDurationMin: Math.round(clamp(jitter(base.sessionDurationMin, 0.3), 3, 320)),
    betsPerMin: round2(clamp(jitter(base.betsPerMin, 0.3), 0.2, 9)),
    depositVelocity: round2(clamp(jitter(base.depositVelocity, 0.35), 0, 8)),
    timeOfDayBucket: clamp(
      base.timeOfDayBucket + (Math.random() < 0.3 ? Math.round(Math.random() * 2 - 1) : 0),
      0,
      3,
    ),
    maxSingleLoss: Math.round(clamp(jitter(base.maxSingleLoss, 0.4), 2, 900)),
    netPosition: Math.round(jitter(base.netPosition, 0.35)),
  };
}

const round2 = (v: number) => Math.round(v * 100) / 100;

export interface ReplayStage {
  label: string;
  blurb: string;
  features: SessionFeatures;
}

/**
 * A scripted, monotonically escalating session used by "Replay high-risk session".
 * Tuned so the model returns green -> amber -> red, making the tiered interventions visible.
 */
export const REPLAY_STAGES: ReplayStage[] = [
  {
    label: "Settling in",
    blurb: "Small, steady stakes early in the evening.",
    features: {
      stakeEscalationRatio: 1.1,
      lossChaseScore: 0.22,
      sessionDurationMin: 22,
      betsPerMin: 1.1,
      depositVelocity: 0.3,
      timeOfDayBucket: 2,
      maxSingleLoss: 18,
      netPosition: -12,
    },
  },
  {
    label: "Losses mounting",
    blurb: "Stakes creep up and deposits quicken after a cold streak.",
    features: {
      stakeEscalationRatio: 1.38,
      lossChaseScore: 0.41,
      sessionDurationMin: 50,
      betsPerMin: 1.28,
      depositVelocity: 0.78,
      timeOfDayBucket: 2,
      maxSingleLoss: 37,
      netPosition: -30,
    },
  },
  {
    label: "Chasing hard",
    blurb: "Rapid deposits, bigger bets, deep in the red past midnight.",
    features: {
      stakeEscalationRatio: 3.3,
      lossChaseScore: 0.9,
      sessionDurationMin: 168,
      betsPerMin: 5.2,
      depositVelocity: 4.3,
      timeOfDayBucket: 3,
      maxSingleLoss: 400,
      netPosition: -560,
    },
  },
];
