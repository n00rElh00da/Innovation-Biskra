"use client";
import Link from "next/link";
import { useState } from "react";
import { Logo } from "@/components/Logo";
import { useProjects } from "@/components/useProjects";
import { isApiMode } from "@/services/api";
export default function Directory() {
  const { items, error } = useProjects(!isApiMode);
  const [q, setQ] = useState(""), [page, setPage] = useState(0);
  const found = items?.filter(p => p.validation === "Approved" && `${p.title} ${p.domain} ${p.faculty}`.toLowerCase().includes(q.toLowerCase())) ?? [];
  const pages = Math.max(1, Math.ceil(found.length / 6));
  return <main className="mx-auto max-w-5xl px-6 py-6">
    <Link href="/"><Logo /></Link><h1 className="my-6 text-3xl font-extrabold">Innovation directory</h1>
    <input aria-label="Search directory" placeholder="Search title, domain or faculty" className="field mb-6" value={q} onChange={e => { setQ(e.target.value); setPage(0); }} />
    {isApiMode ? <p role="status">The public directory will be available once the approved-project publication endpoint is enabled.</p> : error && <p role="alert">{error}</p>}
    {!isApiMode && (!items ? <p>Loading…</p> : !found.length && <p>No approved projects match.</p>)}
    <div className="grid gap-4 md:grid-cols-3">{found.slice(page * 6, page * 6 + 6).map(p => <article key={p.id} className="rounded-2xl bg-surface p-5 shadow-sm"><p className="text-accent text-sm font-bold">{p.domain}</p><h2 className="my-1 font-bold">{p.title}</h2><p className="text-sm">{p.faculty}</p></article>)}</div>
    <div className="mt-6 flex items-center gap-3"><button className="btn-quiet" disabled={!page} onClick={() => setPage(page - 1)}>Previous</button><span>{page + 1} / {pages}</span><button className="btn-quiet" disabled={page >= pages - 1} onClick={() => setPage(page + 1)}>Next</button></div>
  </main>;
}
