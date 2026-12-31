"use client";
import { useEffect, useState } from "react";
import { RecordQueue } from "@/components/Records";
import { Shell } from "@/components/ui";
import { AttachmentList } from "@/components/AttachmentList";
import { projectService as service } from "@/services/projects";
import type { Decision, Project } from "@/types";
function Queue({ adminId }: { adminId: string }) {
  const [items, setItems] = useState<Project[] | null>(null);
  const [error, setError] = useState("");
  const load = () => service.list().then(a => setItems(a.filter(p => p.validation === "Pending"))).catch((e: Error) => setError(e.message));
  useEffect(() => { load(); }, []);
  async function decide(p: Project, decision: Decision["decision"], reason: string) {
    if (decision === "Rejected" && !reason.trim()) return setError("A rejection reason is required.");
    if (!window.confirm(`${decision}: ${p.title}?`)) return;
    try { await service.review(p.id, { decision, adminId, reason: decision === "Rejected" ? reason.trim() : undefined }); setError(""); load(); }
    catch (x) { setError((x as Error).message); }
  }
  return <>
    {error && <p role="alert" className="mb-4 font-bold">{error}</p>}
    {!items ? <p>Loading…</p> : !items.length ? <p>Nothing waiting for review.</p> : items.map(p =>
      <article key={p.id} className="border-b border-line py-5">
        <h2 className="font-bold">{p.title}</h2>
        <p>{p.faculty} · {p.domain} · applicant {p.ownerId}</p>
        <p className="my-2">{p.description}</p>
        <AttachmentList files={p.files ?? []} />
        {p.history.map(h => <p key={h.at} className="text-sm">{h.decision} on {h.at.slice(0, 10)} by {h.adminId} {h.reason}</p>)}
        <textarea aria-label={`Rejection reason for ${p.title}`} placeholder="Reason (required to reject)" className="field my-2" />
        <div className="flex gap-2">
          <button className="btn" onClick={() => decide(p, "Approved", "")}>Approve</button>
          <button className="btn-quiet" onClick={e => decide(p, "Rejected", e.currentTarget.closest("article")?.querySelector("textarea")?.value ?? "")}>Reject</button>
        </div>
      </article>)}
  </>;
}
export default function Page() { return <Shell role="admin" title="Review queue">{u => <><h2 className="text-xl font-bold">Projects</h2><Queue adminId={u.id} /><RecordQueue kind="patents" adminId={u.id} /><RecordQueue kind="startups" adminId={u.id} /></>}</Shell>; }
