import type { RiskBand } from "../api/types";
import { bandVisual } from "../lib/bands";

interface Props {
  band: RiskBand | null;
  size?: "sm" | "md";
}

export function RiskBadge({ band, size = "sm" }: Props) {
  const v = bandVisual(band);
  const pad = size === "md" ? "px-3 py-1.5 text-sm" : "px-2.5 py-1 text-xs";
  return (
    <span className={`chip ${pad} ${v.chip} font-medium uppercase tracking-wide`}>
      <span className={`h-1.5 w-1.5 rounded-full ${v.dot}`} />
      {v.label}
    </span>
  );
}
