import type { RiskBand } from "../api/types";

export interface BandVisual {
  label: string;
  /** "R,G,B" triplet for inline styling of meters/glows. */
  accent: string;
  text: string;
  chip: string;
  dot: string;
  border: string;
  softBg: string;
}

/**
 * Full literal class strings (no dynamic concatenation) so Tailwind's content
 * scanner keeps them in the production build.
 */
export const BANDS: Record<RiskBand, BandVisual> = {
  green: {
    label: "Green",
    accent: "16 185 129",
    text: "text-emerald-300",
    chip: "bg-emerald-500/10 text-emerald-300 ring-1 ring-inset ring-emerald-500/25",
    dot: "bg-emerald-400",
    border: "border-emerald-500/30",
    softBg: "bg-emerald-500/5",
  },
  amber: {
    label: "Amber",
    accent: "245 158 11",
    text: "text-amber-300",
    chip: "bg-amber-500/10 text-amber-300 ring-1 ring-inset ring-amber-500/25",
    dot: "bg-amber-400",
    border: "border-amber-500/30",
    softBg: "bg-amber-500/5",
  },
  red: {
    label: "Red",
    accent: "244 63 94",
    text: "text-rose-300",
    chip: "bg-rose-500/10 text-rose-300 ring-1 ring-inset ring-rose-500/25",
    dot: "bg-rose-400",
    border: "border-rose-500/30",
    softBg: "bg-rose-500/5",
  },
};

export type Tier = "MONITOR" | "SOFT_NUDGE" | "HARD_INTERVENTION";

export const TIER_TO_BAND: Record<Tier, RiskBand> = {
  MONITOR: "green",
  SOFT_NUDGE: "amber",
  HARD_INTERVENTION: "red",
};

export const TIER_LABEL: Record<Tier, string> = {
  MONITOR: "Monitor",
  SOFT_NUDGE: "Soft nudge",
  HARD_INTERVENTION: "Hard intervention",
};

export function bandVisual(band: RiskBand | null): BandVisual {
  return band ? BANDS[band] : NEUTRAL;
}

export const NEUTRAL: BandVisual = {
  label: "Unscored",
  accent: "148 163 184",
  text: "text-slate-400",
  chip: "bg-white/5 text-slate-400 ring-1 ring-inset ring-white/10",
  dot: "bg-slate-500",
  border: "border-white/10",
  softBg: "bg-white/5",
};
