"use client";
import { Shell } from "@/components/ui";
import { Chart, Counts, downloadCsv } from "@/components/Stats";
import { Institution } from "@/components/Institution";
import { useProjects } from "@/components/useProjects";
function View() {
  const { items, error } = useProjects();
  if (!items) return <p>{error || "Loading…"}</p>;
  const mine = items;
  return <><Counts items={mine} /><Institution items={mine} /><button className="btn mt-6" onClick={() => downloadCsv(mine)}>Export projects CSV</button><Chart items={mine} by="faculty" /><Chart items={mine} by="domain" /><Chart items={mine} by="validation" /></>;
}
export default function Page() { return <Shell role="admin" title="Institution dashboard">{() => <View />}</Shell>; }
