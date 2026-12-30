"use client";
import { Shell } from "@/components/ui";
import { Chart, Counts } from "@/components/Stats";
import { useProjects } from "@/components/useProjects";
function View({ id }: { id: string }) {
  const { items, error } = useProjects();
  if (!items) return <p>{error || "Loading…"}</p>;
  const mine = items.filter(p => p.ownerId === id);
  return <><Counts items={mine} /><Chart items={mine} by="validation" /></>;
}
export default function Page() { return <Shell role="inventor" title="Overview">{u => <View id={u.id} />}</Shell>; }
