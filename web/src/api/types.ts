export type RiskBand = "green" | "amber" | "red";

export interface SessionFeatures {
  stakeEscalationRatio: number;
  lossChaseScore: number;
  sessionDurationMin: number;
  betsPerMin: number;
  depositVelocity: number;
  timeOfDayBucket: number;
  maxSingleLoss: number;
  netPosition: number;
}

export interface TopFactor {
  feature: string;
  contribution: number;
  value: number;
}

export interface Intervention {
  sessionId: number;
  playerId: string;
  riskBand: RiskBand;
  tier: "MONITOR" | "SOFT_NUDGE" | "HARD_INTERVENTION";
  headline: string;
  messages: string[];
  actions: string[];
  signals: string[];
  scoredAt: string;
}

export interface Session {
  id: number;
  playerId: string;
  features: SessionFeatures;
  scored: boolean;
  riskScore: number | null;
  riskBand: RiskBand | null;
  topFactors: TopFactor[];
  intervention: Intervention | null;
  createdAt: string;
  scoredAt: string | null;
}

export interface CreateSessionRequest {
  playerId?: string;
  features: SessionFeatures;
}
