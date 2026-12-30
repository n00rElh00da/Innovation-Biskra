"use client";
import { Bar, BarChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts";
import type { Project } from "@/types";
export function Chart({ items, by }: { items: Project[]; by: "domain" | "faculty" | "validation" }) {
  const data = Object.entries(items.reduce<Record<string, number>>((m, p) => ({ ...m, [p[by]]: (m[p[by]] ?? 0) + 1 }), {})).map(([name, count]) => ({ name, count }));
  return <section className="mt-8"><h2 className="mb-2 font-bold">Projects by {by === "validation" ? "review status" : by}</h2>
    <ResponsiveContainer width="100%" height={220}><BarChart data={data} layout="vertical"><XAxis type="number" allowDecimals={false} stroke="currentColor" /><YAxis type="category" dataKey="name" width={130} stroke="currentColor" tick={{ fontSize: 12 }} /><Tooltip contentStyle={{ background: "var(--surface)" }} /><Bar dataKey="count" fill="#2fbf8f" radius={6} /></BarChart></ResponsiveContainer></section>;
}
export const Counts = ({ items }: { items: Project[] }) => <div className="grid grid-cols-2 gap-4 md:grid-cols-4">{["Total", "Approved", "Pending", "Rejected"].map(k => <p key={k} className="border-t-4 border-accent pt-2"><b className="block text-3xl">{k === "Total" ? items.length : items.filter(p => p.validation === k).length}</b>{k}</p>)}</div>;
export function downloadCsv(items: Project[]) {
  const cell = (v: string) => `"${(/^[=+\-@]/.test(v) ? "'" + v : v).replace(/"/g, '""')}"`;
  const rows = [["id", "title", "domain", "faculty", "progress", "validation"], ...items.map(p => [p.id, p.title, p.domain, p.faculty, p.progress, p.validation])];
  const a = document.createElement("a");
  a.href = URL.createObjectURL(new Blob(["\ufeff" + rows.map(r => r.map(cell).join(",")).join("\r\n")], { type: "text/csv" }));
  a.download = "projects.csv"; a.click(); URL.revokeObjectURL(a.href);
}
