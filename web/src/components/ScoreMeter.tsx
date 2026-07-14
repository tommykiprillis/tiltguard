import type { RiskBand } from "../api/types";
import { bandVisual } from "../lib/bands";
import { riskIndex } from "../lib/format";

interface Props {
  score: number | null;
  band: RiskBand | null;
  size?: "sm" | "lg";
}

/**
 * Horizontal risk meter. The fill colour follows the band and the width animates on
 * change (used both in cards and, larger, in the replay spotlight).
 */
export function ScoreMeter({ score, band, size = "sm" }: Props) {
  const v = bandVisual(band);
  const idx = riskIndex(score);
  const height = size === "lg" ? "h-2.5" : "h-1.5";
  const numberCls = size === "lg" ? "text-4xl" : "text-lg";

  return (
    <div className="flex items-center gap-3">
      <div className={`relative flex-1 ${height} overflow-hidden rounded-full bg-white/5`}>
        {/* subtle band track */}
        <div className="absolute inset-0 opacity-[0.15] bg-gradient-to-r from-emerald-500 via-amber-500 to-rose-500" />
        <div
          className="relative h-full rounded-full transition-[width] duration-700 ease-out"
          style={{
            width: `${idx}%`,
            backgroundColor: `rgb(${v.accent})`,
            boxShadow: `0 0 12px rgb(${v.accent} / 0.6)`,
          }}
        />
      </div>
      <div className={`nums ${numberCls} font-mono font-semibold leading-none ${v.text}`}>
        {idx}
        <span className="ml-0.5 text-[0.5em] text-slate-500 align-top">/100</span>
      </div>
    </div>
  );
}
