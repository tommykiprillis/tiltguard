export const FEATURE_LABELS: Record<string, string> = {
  stake_escalation_ratio: "Stake escalation",
  loss_chase_score: "Loss chasing",
  session_duration_min: "Session length",
  bets_per_min: "Bet velocity",
  deposit_velocity: "Deposit velocity",
  time_of_day_bucket: "Time of day",
  max_single_loss: "Max single loss",
  net_position: "Net position",
};

const TIME_OF_DAY = ["Morning", "Afternoon", "Evening", "Late night"];

export function prettyFeature(name: string): string {
  return FEATURE_LABELS[name] ?? name.replace(/_/g, " ");
}

/** Human-friendly rendering of a raw feature value. */
export function formatFeatureValue(name: string, value: number): string {
  switch (name) {
    case "time_of_day_bucket":
      return TIME_OF_DAY[value] ?? String(value);
    case "loss_chase_score":
      return value.toFixed(2);
    case "stake_escalation_ratio":
      return `${value.toFixed(1)}x`;
    case "session_duration_min":
      return formatDuration(value);
    case "bets_per_min":
      return `${value.toFixed(1)}/min`;
    case "deposit_velocity":
      return `${value.toFixed(1)}/hr`;
    case "max_single_loss":
      return money(value);
    case "net_position":
      return (value >= 0 ? "+" : "-") + money(Math.abs(value));
    default:
      return String(value);
  }
}

export function money(v: number): string {
  return `$${Math.round(Math.abs(v)).toLocaleString()}`;
}

export function formatDuration(minutes: number): string {
  const total = Math.round(minutes);
  const h = Math.floor(total / 60);
  const m = total % 60;
  return h > 0 ? `${h}h ${m}m` : `${m}m`;
}

/** Risk score (0..1) as a 0-100 index. */
export function riskIndex(score: number | null): number {
  return score == null ? 0 : Math.round(score * 100);
}

export function relativeTime(iso: string | null): string {
  if (!iso) return "—";
  const then = new Date(iso).getTime();
  const secs = Math.max(0, Math.round((Date.now() - then) / 1000));
  if (secs < 5) return "just now";
  if (secs < 60) return `${secs}s ago`;
  const mins = Math.floor(secs / 60);
  if (mins < 60) return `${mins}m ago`;
  const hrs = Math.floor(mins / 60);
  return `${hrs}h ago`;
}

const ADJ = ["swift", "quiet", "bold", "lucky", "night", "steady", "amber", "river"];
const NOUN = ["fox", "kite", "otter", "hawk", "maple", "delta", "cobalt", "wren"];

export function randomPlayerId(): string {
  const a = ADJ[Math.floor(Math.random() * ADJ.length)];
  const n = NOUN[Math.floor(Math.random() * NOUN.length)];
  const d = Math.floor(100 + Math.random() * 900);
  return `${a}-${n}-${d}`;
}
