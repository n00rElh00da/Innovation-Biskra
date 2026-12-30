"use client";
import { useRecords } from "@/components/Records";
import { Badge, Shell } from "@/components/ui";
import { useProjects } from "@/components/useProjects";
function View() {
  const { items, error } = useProjects();
  const patents = useRecords("patents"), startups = useRecords("startups");
  if (!items) return <p>{error || "Loading…"}</p>;
  const rows = [...items, ...(patents.items ?? []), ...(startups.items ?? [])].flatMap(p => p.history.map(h => ({ ...h, title: p.title }))).sort((a, b) => b.at.localeCompare(a.at));
  return <>{rows.map((h, i) => <article key={i} className="border-b border-line py-3"><b>{h.title}</b> <Badge value={h.decision} /><p>{h.at.slice(0, 10)} · {h.adminId} {h.reason}</p></article>)}</>;
}
export default function Page() { return <Shell role="admin" title="Validation history">{() => <View />}</Shell>; }
