"use client";
import { useParams } from "next/navigation";
import { ProjectForm } from "@/components/ProjectForm";
import { Badge, Shell } from "@/components/ui";
import { useProjects } from "@/components/useProjects";
import { stages, type Progress } from "@/types";
import { projectService } from "@/services/projects";
import { AttachmentList } from "@/components/AttachmentList";
function View({ userId }: { userId: string }) {
  const { id } = useParams<{ id: string }>(), { items, error } = useProjects();
  if (!items) return <p>{error || "Loading…"}</p>;
  const p = items.find(x => x.id === id && x.ownerId === userId);
  if (!p) return <p>Project not found.</p>;
  return <><p className="mb-4"><Badge value={p.validation} /> · {p.progress}</p>
    {p.history.map(h => <p key={h.at}>{h.decision} on {h.at.slice(0, 10)} {h.reason}</p>)}
    <label className="mb-4 block">Update progress<select aria-label="Update progress" className="field" defaultValue={p.progress} onChange={e => projectService.setProgress(p.id, e.target.value as Progress).then(() => location.reload()).catch((x: Error) => alert(x.message))}>{stages.map(s => <option key={s}>{s}</option>)}</select></label>
    <details className="card mb-4"><summary className="cursor-pointer font-bold">Edit (returns the project to Draft)</summary><ProjectForm ownerId={userId} initial={p} onSave={d => projectService.update(p.id, d)} /></details><div className="card"><p><b>Public title:</b> {p.publicTitle || "Not set"}</p><p><b>Public abstract:</b> {p.publicAbstract || "Not set"}</p><p>{p.description}</p><p className="mt-3">{p.type} · {p.domain} · {p.faculty}</p><p>Supervisor: {p.supervisor || "not set"}</p><p>Team: {p.team?.map(m => `${m.name} (${m.role})`).join(", ") || "none"}</p><h2 className="mt-4 font-bold">Supporting documents</h2><AttachmentList files={p.files ?? []} /></div>
  </>;
}
export default function Page() { return <Shell role="user" title="Project details">{u => <View userId={u.id} />}</Shell>; }
