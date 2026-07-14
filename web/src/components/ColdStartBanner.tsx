import type { ServiceStatus } from "../hooks/useSessions";
import { AlertIcon, RefreshIcon, SpinnerIcon } from "./Icons";

interface Props {
  status: ServiceStatus;
  error: string | null;
  onRetry: () => void;
}

export function ColdStartBanner({ status, error, onRetry }: Props) {
  if (status === "online") return null;

  if (status === "error") {
    return (
      <div className="panel flex flex-col items-start gap-3 border-rose-500/20 bg-rose-500/5 p-4 sm:flex-row sm:items-center sm:justify-between">
        <div className="flex items-start gap-3">
          <AlertIcon className="mt-0.5 h-5 w-5 shrink-0 text-rose-400" />
          <div>
            <p className="text-sm font-medium text-rose-200">Can’t reach the API</p>
            <p className="text-xs text-slate-400">
              {error ?? "The service is unavailable."} Check that the API is running and
              <code className="mx-1 rounded bg-white/10 px-1 py-0.5 text-[11px]">VITE_API_BASE</code>
              is correct.
            </p>
          </div>
        </div>
        <button className="btn-ghost shrink-0" onClick={onRetry}>
          <RefreshIcon className="h-4 w-4" />
          Retry
        </button>
      </div>
    );
  }

  // connecting or waking
  const waking = status === "waking";
  return (
    <div className="panel flex items-center gap-3 border-brand-500/20 bg-brand-500/5 p-4">
      <SpinnerIcon className="h-5 w-5 shrink-0 animate-spin text-brand-300" />
      <div>
        <p className="text-sm font-medium text-brand-200">
          {waking ? "Waking the service…" : "Connecting to the console…"}
        </p>
        <p className="text-xs text-slate-400">
          Free hosts sleep after inactivity, so the first request can take 30–60s. Retrying with
          backoff.
        </p>
      </div>
    </div>
  );
}
