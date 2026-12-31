"use client";
import { useState } from "react";
import { downloadCsv } from "@/components/Stats";
import { Badge, Shell } from "@/components/ui";
import { useProjects } from "@/components/useProjects";
function View() {
  const { items, error } = useProjects();
  const [f, setF] = useState({ faculty: "", domain: "", type: "", validation: "", from: "", to: "" }), [exportError, setExportError] = useState("");
  if (!items) return <p>{error || "Loading…"}</p>;
  const found = items.filter(p => (["faculty", "domain", "type", "validation"] as const).every(k => !f[k] || p[k] === f[k]) && (!f.from || p.date >= f.from) && (!f.to || p.date <= f.to));
  return <><div className="mb-4 grid gap-3 md:grid-cols-3">
    {(["faculty", "domain", "type", "validation"] as const).map(k => <select key={k} aria-label={k} className="field" value={f[k]} onChange={e => setF({ ...f, [k]: e.target.value })}><option value="">All: {k}</option>{[...new Set(items.map(p => p[k]))].map(v => <option key={v}>{v}</option>)}</select>)}
    {(["from", "to"] as const).map(k => <label key={k}>{k}<input type="date" className="field" value={f[k]} onChange={e => setF({ ...f, [k]: e.target.value })} /></label>)}</div>
    <p>{found.length} results</p><button className="btn my-3" disabled={!found.length} onClick={async () => {
      try { await downloadCsv(found, f); setExportError(""); }
      catch (reason) { setExportError((reason as Error).message); }
    }}>Export these as CSV</button>{exportError && <p role="alert">{exportError}</p>}
    {found.map(p => <article key={p.id} className="flex flex-wrap justify-between gap-2 border-b border-line py-3"><span><b>{p.title}</b> · {p.faculty} · {p.date}</span><Badge value={p.validation} /></article>)}</>;
}
export default function Page() { return <Shell role="admin" title="All projects">{() => <View />}</Shell>; }
