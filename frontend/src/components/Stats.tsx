"use client";
import { Bar, BarChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts";
import type { Project } from "@/types";
import { apiCsv, isApiMode } from "@/services/api";
export function Chart({ items, by }: { items: Project[]; by: "domain" | "faculty" | "validation" }) {
  const data = Object.entries(items.reduce<Record<string, number>>((m, p) => ({ ...m, [p[by]]: (m[p[by]] ?? 0) + 1 }), {})).map(([name, count]) => ({ name, count }));
  return <section className="mt-8"><h2 className="mb-2 font-bold">Projects by {by === "validation" ? "review status" : by}</h2>
    <ResponsiveContainer width="100%" height={220}><BarChart data={data} layout="vertical"><XAxis type="number" allowDecimals={false} stroke="currentColor" /><YAxis type="category" dataKey="name" width={130} stroke="currentColor" tick={{ fontSize: 12 }} /><Tooltip contentStyle={{ background: "var(--surface)" }} /><Bar dataKey="count" fill="#2fbf8f" radius={6} /></BarChart></ResponsiveContainer></section>;
}
export const Counts = ({ items }: { items: Project[] }) => <div className="grid grid-cols-2 gap-4 md:grid-cols-5">{["Total", "Draft", "Approved", "Pending", "Rejected"].map(k => <p key={k} className="border-t-4 border-accent pt-2"><b className="block text-3xl">{k === "Total" ? items.length : items.filter(p => p.validation === k).length}</b>{k}</p>)}</div>;
function saveCsv(filename: string, rows: string[][]) {
  const cell = (v: string) => `"${(/^[=+\-@]/.test(v) ? "'" + v : v).replace(/"/g, '""')}"`;
  const a = document.createElement("a");
  a.href = URL.createObjectURL(new Blob(["\ufeff" + rows.map(r => r.map(cell).join(",")).join("\r\n")], { type: "text/csv" }));
  a.download = filename; a.click(); setTimeout(() => URL.revokeObjectURL(a.href), 0);
}
function saveBlob(filename: string, blob: Blob) {
  const a = document.createElement("a");
  a.href = URL.createObjectURL(blob);
  a.download = filename;
  a.click();
  setTimeout(() => URL.revokeObjectURL(a.href), 0);
}
export async function downloadCsv(items: Project[], filters: Record<string, string> = {}) {
  if (isApiMode) {
    const query = new URLSearchParams(Object.entries(filters).filter(([, value]) => Boolean(value)));
    const queryString = query.toString();
    saveBlob("projects.csv", await apiCsv(`/exports/projects.csv${queryString ? `?${queryString}` : ""}`));
    return;
  }
  saveCsv("projects.csv", [["id", "title", "domain", "faculty", "progress", "validation"], ...items.map(p => [p.id, p.title, p.domain, p.faculty, p.progress, p.validation])]);
}
export async function downloadRecordCsv(kind: "patents" | "startups", items: { id: string; title: string; ref: string; status: string; validation: string }[]) {
  if (isApiMode) {
    saveBlob(`${kind}.csv`, await apiCsv(`/exports/${kind}.csv`));
    return;
  }
  saveCsv(`${kind}.csv`, [["id", "title", "reference", "status", "validation"], ...items.map(item => [item.id, item.title, item.ref, item.status, item.validation])]);
}
