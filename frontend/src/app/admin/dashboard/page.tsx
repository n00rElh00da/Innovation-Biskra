"use client";
import { useEffect, useState } from "react";
import { Shell } from "@/components/ui";
import { Chart, Counts, downloadCsv } from "@/components/Stats";
import { Institution } from "@/components/Institution";
import { InstitutionSummary, type InstitutionMetrics } from "@/components/DashboardMetrics";
import { useProjects } from "@/components/useProjects";
import { apiRequest, isApiMode } from "@/services/api";
function View() {
  const { items, error } = useProjects();
  const [metrics, setMetrics] = useState<InstitutionMetrics | null>(null), [metricsError, setMetricsError] = useState(""), [exportError, setExportError] = useState("");
  useEffect(() => {
    if (!isApiMode) return;
    apiRequest<InstitutionMetrics>("/dashboard/admin").then(setMetrics).catch((reason: Error) => setMetricsError(reason.message));
  }, []);
  if (isApiMode && !metrics) return <p role={metricsError ? "alert" : undefined}>{metricsError || "Loading…"}</p>;
  if (!items) return <p role={error ? "alert" : undefined}>{error || "Loading…"}</p>;
  const mine = items;
  return <>{isApiMode && metrics ? <InstitutionSummary metrics={metrics} /> : <><Counts items={mine} /><Institution items={mine} /></>}
    <button className="btn mt-6" onClick={async () => {
      try { await downloadCsv(mine); setExportError(""); }
      catch (reason) { setExportError((reason as Error).message); }
    }}>Export authorized projects CSV</button>{exportError && <p role="alert">{exportError}</p>}
    <Chart items={mine} by="faculty" /><Chart items={mine} by="domain" /><Chart items={mine} by="validation" /></>;
}
export default function Page() { return <Shell role="admin" title="Institution dashboard">{() => <View />}</Shell>; }
