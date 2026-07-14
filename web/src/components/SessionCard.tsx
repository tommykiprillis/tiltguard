import type { Session } from "../api/types";
import { bandVisual, type Tier } from "../lib/bands";
import { relativeTime } from "../lib/format";
import { InterventionBadge } from "./InterventionBadge";
import { RiskBadge } from "./RiskBadge";
import { ScoreMeter } from "./ScoreMeter";
import { TopFactors } from "./TopFactors";

interface Props {
  session: Session;
}

export function SessionCard({ session }: Props) {
  const v = bandVisual(session.riskBand);
  const iv = session.intervention;

  return (
    <article
      className={`panel animate-fade-in-up border-l-2 p-4 ${v.border} transition-colors`}
      style={{ borderLeftColor: `rgb(${v.accent})` }}
    >
      <header className="mb-3 flex items-start justify-between gap-3">
        <div className="min-w-0">
          <h3 className="truncate font-display text-sm font-semibold text-slate-100">
            {session.playerId}
          </h3>
          <p className="nums text-[11px] text-slate-500">
            #{session.id} · {relativeTime(session.scoredAt ?? session.createdAt)}
          </p>
        </div>
        <RiskBadge band={session.riskBand} />
      </header>

      <ScoreMeter score={session.riskScore} band={session.riskBand} />

      <div className="mt-4">
        <p className="mb-1.5 text-[10px] font-semibold uppercase tracking-wider text-slate-500">
          Top factors
        </p>
        <TopFactors factors={session.topFactors} />
      </div>

      {iv && (
        <footer className="mt-4 border-t border-white/5 pt-3">
          <div className="mb-1.5 flex items-center justify-between gap-2">
            <InterventionBadge tier={iv.tier as Tier} />
            {iv.signals.length > 0 && (
              <span className="text-[10px] text-slate-500">
                {iv.signals.length} signal{iv.signals.length === 1 ? "" : "s"}
              </span>
            )}
          </div>
          <p className="text-xs leading-relaxed text-slate-400">{iv.headline}</p>
        </footer>
      )}
    </article>
  );
}
