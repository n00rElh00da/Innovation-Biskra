"use client";
import Link from "next/link";
import { useEffect, useState } from "react";
import { Logo } from "@/components/Logo";
import { useProjects } from "@/components/useProjects";
import { isApiMode } from "@/services/api";
import { listPublicInnovations, type PublicInnovation, type PublicInnovationPage, type PublicInnovationType } from "@/services/publicInnovations";
export default function Directory() {
  const { items, error } = useProjects(!isApiMode);
  const [q, setQ] = useState(""), [page, setPage] = useState(0), [type, setType] = useState<PublicInnovationType | "">("");
  const [domain, setDomain] = useState(""), [faculty, setFaculty] = useState("");
  const [publicPage, setPublicPage] = useState<PublicInnovationPage | null>(null), [publicError, setPublicError] = useState("");
  useEffect(() => {
    if (!isApiMode) return;
    const controller = new AbortController();
    setPublicPage(null);
    setPublicError("");
    listPublicInnovations({ page, size: 6, query: q, type, domain, faculty }, controller.signal)
      .then(result => { if (!controller.signal.aborted) setPublicPage(result); })
      .catch((reason: Error) => { if (!controller.signal.aborted) setPublicError(reason.message); });
    return () => controller.abort();
  }, [page, q, type, domain, faculty]);
  const found = items?.filter(p => p.validation === "Approved"
    && `${p.title} ${p.domain} ${p.faculty}`.toLowerCase().includes(q.toLowerCase())
    && (!domain || p.domain.toLowerCase() === domain.toLowerCase())
    && (!faculty || p.faculty.toLowerCase() === faculty.toLowerCase())) ?? [];
  const pageItems: PublicInnovation[] = publicPage?.content ?? [];
  const pages = isApiMode ? Math.max(1, publicPage?.totalPages ?? 1) : Math.max(1, Math.ceil(found.length / 6));
  return <main className="mx-auto max-w-5xl px-6 py-6">
    <Link href="/"><Logo /></Link><h1 className="my-6 text-3xl font-extrabold">Innovation directory</h1>
    <div className="mb-6 grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
      <input aria-label="Search directory" placeholder="Search public title or abstract" className="field" value={q} onChange={e => { setQ(e.target.value); setPage(0); }} />
      {isApiMode && <select aria-label="Innovation type" className="field" value={type} onChange={e => { setType(e.target.value as PublicInnovationType | ""); setPage(0); }}>
        <option value="">All types</option><option value="projects">Projects</option><option value="patents">Patents</option><option value="startups">Startups</option>
      </select>}
      <input aria-label="Filter by domain" placeholder="Domain" className="field" value={domain} onChange={e => { setDomain(e.target.value); setPage(0); }} />
      <input aria-label="Filter by faculty" placeholder="Faculty" className="field" value={faculty} onChange={e => { setFaculty(e.target.value); setPage(0); }} />
    </div>
    {isApiMode ? publicError && <p role="alert">{publicError}</p> : error && <p role="alert">{error}</p>}
    {isApiMode && !publicPage && !publicError && <p role="status">Loading approved public summaries…</p>}
    {!isApiMode && !items && <p>Loading…</p>}
    {(isApiMode ? publicPage?.content.length === 0 : Boolean(items && !found.length)) && <p>No approved innovations match.</p>}
    <div className="grid gap-4 md:grid-cols-3">
      {isApiMode ? pageItems.map(item => <article key={`${item.type}-${item.id}`} className="rounded-2xl bg-surface p-5 shadow-sm">
        <p className="text-accent text-sm font-bold capitalize">{item.type}</p><h2 className="my-1 font-bold">{item.publicTitle}</h2>
        {item.publicAbstract && <p className="text-sm">{item.publicAbstract}</p>}
        {(item.domain || item.category) && <p className="mt-2 text-sm">{[item.domain, item.category].filter(Boolean).join(" · ")}</p>}
        {item.faculty && <p className="text-sm">{item.faculty}</p>}
      </article>) : found.slice(page * 6, page * 6 + 6).map(p => <article key={p.id} className="rounded-2xl bg-surface p-5 shadow-sm"><p className="text-accent text-sm font-bold">{p.domain}</p><h2 className="my-1 font-bold">{p.title}</h2><p className="text-sm">{p.faculty}</p></article>)}
    </div>
    <div className="mt-6 flex items-center gap-3"><button className="btn-quiet" disabled={!page} onClick={() => setPage(page - 1)}>Previous</button><span>{page + 1} / {pages}</span><button className="btn-quiet" disabled={page >= pages - 1} onClick={() => setPage(page + 1)}>Next</button></div>
  </main>;
}
