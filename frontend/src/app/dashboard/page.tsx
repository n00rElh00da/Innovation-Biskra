"use client";
import { useEffect, useState } from "react";
import { Shell } from "@/components/ui";
import { Chart, Counts, downloadCsv } from "@/components/Stats";
import { StatusSummary, type PersonalMetrics } from "@/components/DashboardMetrics";
import { useProjects } from "@/components/useProjects";
import { apiRequest, isApiMode } from "@/services/api";
function View({ id }: { id: string }) {
  const { items, error } = useProjects();
  const [metrics, setMetrics] = useState<PersonalMetrics | null>(null), [metricsError, setMetricsError] = useState(""), [exportError, setExportError] = useState("");
  useEffect(() => {
    if (!isApiMode) return;
    apiRequest<PersonalMetrics>("/dashboard/me").then(setMetrics).catch((reason: Error) => setMetricsError(reason.message));
  }, []);
  if (isApiMode && !metrics) return <p role={metricsError ? "alert" : undefined}>{metricsError || "Loading…"}</p>;
  if (!items) return <p role={error ? "alert" : undefined}>{error || "Loading…"}</p>;
  const mine = items.filter(p => p.ownerId === id);
  return <>{isApiMode && metrics ? <StatusSummary metrics={metrics} /> : <Counts items={mine} />}
    <button className="btn mt-6" onClick={async () => {
      try { await downloadCsv(mine); setExportError(""); }
      catch (reason) { setExportError((reason as Error).message); }
    }}>Export my authorized projects</button>{exportError && <p role="alert">{exportError}</p>}
    <Chart items={mine} by="validation" /></>;
}
export default function Page() { return <Shell role="user" title="Overview">{u => <View id={u.id} />}</Shell>; }
