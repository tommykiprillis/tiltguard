import type { ServiceStatus } from "../hooks/useSessions";
import { relativeTime } from "../lib/format";
import { BoltIcon, PauseIcon, PlayIcon, PlusIcon, ShieldIcon } from "./Icons";

interface Props {
  status: ServiceStatus;
  lastUpdated: number | null;
  autoOn: boolean;
  onToggleAuto: () => void;
  onAddSession: () => void;
  addBusy: boolean;
  onReplay: () => void;
  replayBusy: boolean;
}

const STATUS_META: Record<ServiceStatus, { label: string; dot: string; text: string }> = {
  online: { label: "Live", dot: "bg-emerald-400", text: "text-emerald-300" },
  waking: { label: "Waking", dot: "bg-amber-400 animate-pulse", text: "text-amber-300" },
  connecting: { label: "Connecting", dot: "bg-amber-400 animate-pulse", text: "text-amber-300" },
  error: { label: "Offline", dot: "bg-rose-400", text: "text-rose-300" },
};

export function Header(props: Props) {
  const { status, lastUpdated, autoOn, onToggleAuto, onAddSession, addBusy, onReplay, replayBusy } =
    props;
  const s = STATUS_META[status];

  return (
    <header className="sticky top-0 z-20 border-b border-white/5 bg-ink-950/80 backdrop-blur-md">
      <div className="mx-auto flex max-w-7xl flex-col gap-3 px-4 py-3 sm:flex-row sm:items-center sm:justify-between sm:px-6">
        <div className="flex items-center gap-3">
          <span className="grid h-10 w-10 place-items-center rounded-xl bg-brand-500/15 text-brand-300 ring-1 ring-inset ring-brand-500/25">
            <ShieldIcon className="h-6 w-6" />
          </span>
          <div>
            <h1 className="font-display text-lg font-bold leading-none tracking-tight text-slate-50">
              TiltGuard
            </h1>
            <p className="mt-1 text-xs text-slate-500">Responsible-gambling risk console</p>
          </div>

          <span className="ml-2 inline-flex items-center gap-2 rounded-full border border-white/5 bg-white/5 px-2.5 py-1">
            <span className={`h-1.5 w-1.5 rounded-full ${s.dot}`} />
            <span className={`text-xs font-medium ${s.text}`}>{s.label}</span>
            {status === "online" && lastUpdated && (
              <span className="text-[11px] text-slate-600">· {relativeTime(new Date(lastUpdated).toISOString())}</span>
            )}
          </span>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <button className="btn-ghost" onClick={onToggleAuto} aria-pressed={autoOn}>
            {autoOn ? <PauseIcon className="h-4 w-4" /> : <PlayIcon className="h-4 w-4" />}
            {autoOn ? "Pause stream" : "Auto-stream"}
          </button>
          <button className="btn-ghost" onClick={onAddSession} disabled={addBusy}>
            <PlusIcon className="h-4 w-4" />
            Add session
          </button>
          <button className="btn-primary" onClick={onReplay} disabled={replayBusy}>
            <BoltIcon className="h-4 w-4" />
            {replayBusy ? "Replaying…" : "Replay high-risk session"}
          </button>
        </div>
      </div>
    </header>
  );
}
