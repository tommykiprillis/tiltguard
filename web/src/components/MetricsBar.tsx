import type { RiskBand, Session } from "../api/types";
import { BANDS } from "../lib/bands";

interface Props {
  sessions: Session[];
}

const ORDER: RiskBand[] = ["green", "amber", "red"];

export function MetricsBar({ sessions }: Props) {
  const scored = sessions.filter((s) => s.riskBand);
  const counts: Record<RiskBand, number> = { green: 0, amber: 0, red: 0 };
  for (const s of scored) if (s.riskBand) counts[s.riskBand] += 1;
  const total = scored.length;

  return (
    <section className="panel p-4 sm:p-5">
      <div className="grid grid-cols-2 gap-4 sm:grid-cols-4">
        <Stat label="Live sessions" value={total} accent="148 163 184" />
        {ORDER.map((band) => (
          <Stat
            key={band}
            label={BANDS[band].label}
            value={counts[band]}
            accent={BANDS[band].accent}
            share={total ? counts[band] / total : 0}
          />
        ))}
      </div>

      {/* Distribution bar */}
      <div className="mt-4 flex h-2 overflow-hidden rounded-full bg-white/5">
        {total === 0 ? (
          <div className="h-full w-full bg-white/5" />
        ) : (
          ORDER.map((band) => (
            <div
              key={band}
              className="h-full transition-[width] duration-500"
              style={{
                width: `${(counts[band] / total) * 100}%`,
                backgroundColor: `rgb(${BANDS[band].accent})`,
              }}
            />
          ))
        )}
      </div>
    </section>
  );
}

function Stat({
  label,
  value,
  accent,
  share,
}: {
  label: string;
  value: number;
  accent: string;
  share?: number;
}) {
  return (
    <div className="flex items-center gap-3">
      <span
        className="h-9 w-1 rounded-full"
        style={{ backgroundColor: `rgb(${accent})`, boxShadow: `0 0 12px rgb(${accent} / 0.5)` }}
      />
      <div>
        <div className="nums font-display text-2xl font-semibold leading-none text-slate-100">
          {value}
        </div>
        <div className="mt-1 text-[11px] uppercase tracking-wider text-slate-500">
          {label}
          {share !== undefined && value > 0 && (
            <span className="nums ml-1 text-slate-600">{Math.round(share * 100)}%</span>
          )}
        </div>
      </div>
    </div>
  );
}
