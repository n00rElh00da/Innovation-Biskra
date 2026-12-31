"use client";
import Link from "next/link";
import { useCallback, useEffect, useState } from "react";
import { Badge, Shell } from "@/components/ui";
import { useT } from "@/i18n";
import { projectService as service } from "@/services/projects";
import { stages, type Project } from "@/types";
function Projects({ userId }: { userId: string }) {
  const t = useT();
  const [items, setItems] = useState<Project[] | null>(null), [q, setQ] = useState(""), [error, setError] = useState("");
  const load = useCallback(() => { setError(""); service.list().then(all => setItems(all.filter(p => p.ownerId === userId))).catch((e: Error) => setError(e.message)); }, [userId]);
  useEffect(load, [load]);
  if (error && !items) return <div role="alert"><p>{error}</p><button className="btn mt-3" onClick={load}>{t("retry")}</button></div>;
  if (!items) return <p>{t("loading")}</p>;
  const shown = items.filter(p => p.title.toLowerCase().includes(q.toLowerCase()));
  const decisions = items.flatMap(p => p.history.map(h => ({ ...h, title: p.title }))).sort((a, b) => b.at.localeCompare(a.at)).slice(0, 4);
  return <>
    <div className="mb-4 flex flex-wrap items-center gap-3"><p className="opacity-70">{items.length} {t("declarations")}</p><Link href="/projects/new" className="btn ms-auto">+ {t("declare")}</Link></div>
    {error && <p role="alert">{error}</p>}
    <div className="grid gap-6 xl:grid-cols-[1fr_18rem]">
      <div className="space-y-4">
        <input aria-label={t("search")} placeholder={t("search")} value={q} onChange={e => setQ(e.target.value)} className="field" />
        {!shown.length && <p>{t("none")}</p>}
        {shown.map((p, n) => <article key={p.id} className="card rise" style={{ animationDelay: `${n * 0.07}s` }}>
          <div className="flex justify-between gap-3"><div><p className="text-xs opacity-60">{p.id.toUpperCase()} · {p.domain}</p><h2 className="text-lg font-bold">{p.title}</h2></div><Badge value={p.validation} /></div>
          <ol className="my-3 grid grid-cols-4 gap-2 text-xs">{stages.map((s, i) => <li key={s} aria-current={s === p.progress ? "step" : undefined} className={`border-t-4 pt-1 ${i <= stages.indexOf(p.progress) ? "border-accent" : "border-line opacity-60"} ${s === p.progress ? "font-bold" : ""}`}>{t(s)}</li>)}</ol>
          {p.validation === "Rejected" && <p className="Rejected mb-3 rounded-lg p-3 text-sm"><b>{t("reason")}:</b> {p.history.at(-1)?.reason}</p>}
          <div className="flex flex-wrap items-center gap-3 text-sm"><span>{p.team?.length ?? 0} {t("members")} · {p.files?.length ?? 0} {t("files")}</span>
            {(p.validation === "Draft" || p.validation === "Rejected") && <button className="btn" onClick={() => {
              if (!p.publicTitle?.trim()) return setError("Add a distinct public-safe title in project details before submitting.");
              service.submit(p.id).then(load).catch((e: Error) => setError(e.message));
            }}>{t("submit")}</button>}
            <Link href={`/projects/${p.id}`} className="text-accent ms-auto font-bold">{t(p.validation === "Rejected" ? "fix" : "open")}</Link></div>
        </article>)}
      </div>
      <aside className="card h-fit"><h2 className="mb-3 font-bold">{t("recent")}</h2>{decisions.map((h, i) => <p key={i} className="mb-3 text-sm"><b>{h.title}</b><br />{t(h.decision)} · {h.at.slice(0, 10)}</p>)}</aside>
    </div>
  </>;
}
export default function Page() { return <Shell role="user" title="My projects">{u => <Projects userId={u.id} />}</Shell>; }
