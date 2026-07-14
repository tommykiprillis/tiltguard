import type { ReplayState } from "../hooks/useReplay";
import { bandVisual, type Tier } from "../lib/bands";
import { REPLAY_STAGES } from "../lib/scenarios";
import { InterventionBadge } from "./InterventionBadge";
import { RiskBadge } from "./RiskBadge";
import { ScoreMeter } from "./ScoreMeter";
import { SpinnerIcon } from "./Icons";

interface Props {
  state: ReplayState;
  onDismiss: () => void;
}

export function ReplaySpotlight({ state, onDismiss }: Props) {
  // Only render once a replay has started.
  if (!state.running && !state.done && !state.error) return null;

  const session = state.session;
  const band = session?.riskBand ?? null;
  const v = bandVisual(band);
  const iv = session?.intervention ?? null;

  return (
    <section
      className="panel relative overflow-hidden p-5 transition-colors duration-700 sm:p-6"
      style={{
        boxShadow: `0 0 0 1px rgb(${v.accent} / 0.25), 0 24px 60px -30px rgb(${v.accent} / 0.5)`,
      }}
    >
      {/* ambient wash that follows the band */}
      <div
        className="pointer-events-none absolute -right-24 -top-24 h-64 w-64 rounded-full opacity-30 blur-3xl transition-colors duration-700"
        style={{ backgroundColor: `rgb(${v.accent})` }}
      />

      <div className="relative flex items-center justify-between gap-3">
        <div className="flex items-center gap-2">
          <span className="text-[10px] font-semibold uppercase tracking-[0.2em] text-brand-300">
            Replay
          </span>
          <span className="text-sm font-medium text-slate-300">Escalating session</span>
        </div>
        {state.done && (
          <button className="text-xs text-slate-500 hover:text-slate-300" onClick={onDismiss}>
            Dismiss
          </button>
        )}
      </div>

      {/* Stage progress track */}
      <ol className="relative mt-4 grid grid-cols-3 gap-2">
        {REPLAY_STAGES.map((stage, i) => {
          const stageBand = state.bands[i];
          const sv = bandVisual(stageBand);
          const active = state.stageIndex === i;
          const reached = state.stageIndex >= i;
          return (
            <li key={stage.label} className="min-w-0">
              <div
                className="h-1 rounded-full transition-all duration-500"
                style={{
                  backgroundColor: reached ? `rgb(${sv.accent})` : "rgba(255,255,255,0.06)",
                }}
              />
              <p
                className={`mt-2 truncate text-xs font-medium transition-colors ${
                  active ? "text-slate-100" : reached ? "text-slate-400" : "text-slate-600"
                }`}
              >
                {stage.label}
              </p>
              <p className="truncate text-[11px] text-slate-600">{stage.blurb}</p>
            </li>
          );
        })}
      </ol>

      <div className="relative mt-5 grid gap-5 lg:grid-cols-[minmax(0,1fr)_minmax(0,1.2fr)]">
        {/* Score + band */}
        <div className="flex flex-col justify-center gap-3">
          <div className="flex items-center gap-2">
            <RiskBadge band={band} size="md" />
            {session && (
              <span className="truncate font-mono text-xs text-slate-500">{session.playerId}</span>
            )}
          </div>
          <ScoreMeter score={session?.riskScore ?? 0} band={band} size="lg" />
        </div>

        {/* Intervention */}
        <div className="rounded-xl border border-white/5 bg-white/[0.02] p-4">
          {!session ? (
            <div className="flex items-center gap-2 text-sm text-slate-400">
              <SpinnerIcon className="h-4 w-4 animate-spin text-brand-300" />
              Scoring stage {state.stageIndex + 1}…
            </div>
          ) : iv ? (
            <>
              <div className="mb-2 flex items-center justify-between gap-2">
                <InterventionBadge tier={iv.tier as Tier} />
                <span className="font-display text-sm font-semibold text-slate-200">
                  {iv.headline}
                </span>
              </div>
              <ul className="space-y-1.5">
                {iv.messages.slice(0, 3).map((m, i) => (
                  <li key={i} className="flex gap-2 text-xs leading-relaxed text-slate-400">
                    <span className={`mt-1 h-1 w-1 shrink-0 rounded-full ${v.dot}`} />
                    {m}
                  </li>
                ))}
              </ul>
              {iv.signals.length > 0 && (
                <div className="mt-3 flex flex-wrap gap-1.5">
                  {iv.signals.slice(0, 4).map((sig) => (
                    <span
                      key={sig}
                      className="chip bg-white/5 text-[10px] text-slate-400 ring-1 ring-inset ring-white/10"
                    >
                      {sig}
                    </span>
                  ))}
                </div>
              )}
            </>
          ) : null}
        </div>
      </div>

      {state.error && (
        <p className="relative mt-4 text-xs text-rose-300">
          Replay interrupted: {state.error}
        </p>
      )}
    </section>
  );
}
