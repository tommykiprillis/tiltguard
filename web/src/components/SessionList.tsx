import type { Session } from "../api/types";
import type { ServiceStatus } from "../hooks/useSessions";
import { SessionCard } from "./SessionCard";

interface Props {
  sessions: Session[];
  status: ServiceStatus;
  limit?: number;
}

function SkeletonCard() {
  return (
    <div className="panel shimmer p-4">
      <div className="mb-3 flex items-center justify-between">
        <div className="h-4 w-28 rounded bg-white/5" />
        <div className="h-5 w-16 rounded-full bg-white/5" />
      </div>
      <div className="h-2 w-full rounded-full bg-white/5" />
      <div className="mt-4 space-y-2">
        <div className="h-2 w-3/4 rounded bg-white/5" />
        <div className="h-2 w-2/3 rounded bg-white/5" />
        <div className="h-2 w-1/2 rounded bg-white/5" />
      </div>
    </div>
  );
}

export function SessionList({ sessions, status, limit = 24 }: Props) {
  if (status === "connecting" && sessions.length === 0) {
    return (
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-3">
        {Array.from({ length: 6 }).map((_, i) => (
          <SkeletonCard key={i} />
        ))}
      </div>
    );
  }

  if (sessions.length === 0) {
    return (
      <div className="panel flex flex-col items-center justify-center gap-2 px-6 py-16 text-center">
        <p className="font-display text-lg font-semibold text-slate-200">No live sessions yet</p>
        <p className="max-w-sm text-sm text-slate-500">
          Turn on <span className="text-slate-300">Auto-stream</span> to simulate live traffic, add a
          single session, or run the high-risk replay to watch the interventions escalate.
        </p>
      </div>
    );
  }

  const shown = sessions.slice(0, limit);
  return (
    <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-3">
      {shown.map((s) => (
        <SessionCard key={s.id} session={s} />
      ))}
    </div>
  );
}
