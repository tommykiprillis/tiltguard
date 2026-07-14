import type { TopFactor } from "../api/types";
import { formatFeatureValue, prettyFeature } from "../lib/format";

interface Props {
  factors: TopFactor[];
  max?: number;
}

/** The strongest contributing features, as labelled contribution bars. */
export function TopFactors({ factors, max = 3 }: Props) {
  const items = factors.slice(0, max);
  if (items.length === 0) {
    return <p className="text-xs text-slate-500">No dominant factors.</p>;
  }
  const peak = Math.max(...items.map((f) => f.contribution), 0.0001);

  return (
    <ul className="space-y-1.5">
      {items.map((f) => (
        <li key={f.feature} className="grid grid-cols-[1fr_auto] items-center gap-x-3">
          <div className="min-w-0">
            <div className="mb-1 flex items-baseline justify-between gap-2">
              <span className="truncate text-xs font-medium text-slate-300">
                {prettyFeature(f.feature)}
              </span>
              <span className="nums shrink-0 font-mono text-[11px] text-slate-500">
                {formatFeatureValue(f.feature, f.value)}
              </span>
            </div>
            <div className="h-1 overflow-hidden rounded-full bg-white/5">
              <div
                className="h-full rounded-full bg-brand-400/80 transition-[width] duration-500"
                style={{ width: `${(f.contribution / peak) * 100}%` }}
              />
            </div>
          </div>
          <span className="nums font-mono text-[11px] text-slate-500">
            {Math.round(f.contribution * 100)}%
          </span>
        </li>
      ))}
    </ul>
  );
}
