import { useMemo, type ReactNode } from "react";
import { Radio, RefreshCw, TriangleAlert } from "lucide-react";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";
import { computeFreshness, type WifiConfigSummary } from "@/types/wifi";

/**
 * Top stat cards, adapted from `dashboard-01`'s `section-cards`. The block's
 * placeholder metrics (Revenue / Customers / Accounts / Growth) are replaced with
 * real ones derived from the loaded configs. The trend arrows / % badges are
 * dropped — there is no meaningful period-over-period comparison here, and a fake
 * trend would mislead. "Last Full Sync" and the area chart are also omitted: the
 * backend exposes no sync-run history to populate them honestly.
 */
export function SectionCards({ configs }: { configs: WifiConfigSummary[] }) {
  const stats = useMemo(() => {
    const now = Date.now();
    let syncedToday = 0;
    let stale = 0;
    let known = 0;
    for (const c of configs) {
      const f = computeFreshness(c.lastSyncedAt, now);
      if (!f.known) continue; // no timestamp from the backend → don't fake a count
      known++;
      if (f.stale) stale++;
      else syncedToday++;
    }
    return { total: configs.length, syncedToday, stale, known };
  }, [configs]);

  // When the list carries no timestamps at all, the freshness-derived cards have
  // nothing real to show — surface "—" instead of a misleading 0.
  const hasFreshness = stats.known > 0;

  return (
    <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
      <StatCard
        title="Total CPEs"
        value={stats.total}
        description="Configurations in the local store"
        icon={<Radio className="size-4 text-muted-foreground" />}
      />
      <StatCard
        title="Synced Today"
        value={hasFreshness ? stats.syncedToday : "—"}
        description={
          hasFreshness
            ? "Refreshed within the last 24 hours"
            : "Backend list has no lastSyncedAt"
        }
        icon={<RefreshCw className="size-4 text-muted-foreground" />}
      />
      <StatCard
        title="Stale Configs"
        value={hasFreshness ? stats.stale : "—"}
        description={
          hasFreshness
            ? "Older than the freshness threshold"
            : "Backend list has no lastSyncedAt"
        }
        icon={<TriangleAlert className="size-4 text-muted-foreground" />}
      />
    </div>
  );
}

function StatCard({
  title,
  value,
  description,
  icon,
}: {
  title: string;
  value: number | string;
  description: string;
  icon: ReactNode;
}) {
  return (
    <Card>
      <CardHeader className="flex-row items-center justify-between gap-2 space-y-0 pb-2">
        <CardDescription>{title}</CardDescription>
        {icon}
      </CardHeader>
      <CardContent>
        <CardTitle className="text-3xl tabular-nums">{value}</CardTitle>
      </CardContent>
      <div className="px-6 pb-4 text-xs text-muted-foreground">{description}</div>
    </Card>
  );
}
