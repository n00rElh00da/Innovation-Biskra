"use client";
import { useEffect, useState } from "react";
import { Line, LineChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts";
import { recordService, type Entry } from "@/services/records";
import type { Project } from "@/types";
export function Institution({ items }: { items: Project[] }) {
  const [r, setR] = useState<[Entry[], Entry[]]>([[], []]), [error, setError] = useState("");
  useEffect(() => { Promise.all([recordService.list("patents"), recordService.list("startups")]).then(setR).catch((e: Error) => setError(e.message)); }, []);
  const years = [...new Set(items.map(p => p.date.slice(0, 4)))].sort().map(year => ({ year, projects: items.filter(p => p.date.startsWith(year)).length }));
  const rank = [...new Set(items.map(p => p.faculty))].map(name => ({ name, n: items.filter(p => p.faculty === name && p.validation === "Approved").length })).sort((a, b) => b.n - a.n);
  const stats = { Inventors: new Set(items.map(p => p.ownerId)).size, "Patents filed": r[0].filter(e => e.status !== "In Preparation").length, "Patents granted": r[0].filter(e => e.status === "Granted").length, Startups: r[1].length, Labels: r[1].filter(e => e.label).length };
  return <section className="mt-8">{error && <p role="alert">{error}</p>}<div className="grid grid-cols-2 gap-3 md:grid-cols-5">{Object.entries(stats).map(([k, v]) => <p key={k}><b className="block text-2xl">{v}</b>{k}</p>)}</div>
    <h2 className="mt-6 font-bold">Projects per year</h2><ResponsiveContainer width="100%" height={200}><LineChart data={years}><XAxis dataKey="year" stroke="currentColor" /><YAxis allowDecimals={false} stroke="currentColor" /><Tooltip contentStyle={{ background: "var(--surface)" }} /><Line dataKey="projects" stroke="#2fbf8f" strokeWidth={3} /></LineChart></ResponsiveContainer>
    <h2 className="mt-6 font-bold">Faculty ranking by approved projects</h2><ol className="list-inside list-decimal">{rank.map(x => <li key={x.name}>{x.name}: {x.n}</li>)}</ol></section>;
}
