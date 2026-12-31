"use client";
import { useState } from "react";
import { stages } from "@/types";
import type { NewProject, Progress, Project } from "@/types";
import { isApiMode } from "@/services/api";
export function ProjectForm({ ownerId, initial, onSave }: { ownerId: string; initial?: Project; onSave: (p: NewProject) => Promise<unknown> }) {
  const [team, setTeam] = useState(initial?.team ?? []), [files, setFiles] = useState(initial?.files ?? []), [msg, setMsg] = useState("");
  const [name, setName] = useState(""), [role, setRole] = useState("");
  const input = (k: "title" | "domain" | "faculty" | "keywords" | "supervisor" | "objectives", label: string, required = false) => <input name={k} aria-label={label} placeholder={label} required={required} pattern={required ? ".*\\S.*" : undefined} defaultValue={initial?.[k]} className="field" />;
  return <form className="mb-10 grid gap-3" onSubmit={async e => {
    e.preventDefault(); const form = e.currentTarget, f = new FormData(form), s = (k: string) => String(f.get(k)).trim();
    try {
      await onSave({ ownerId, title: s("title"), publicTitle: s("publicTitle") || undefined, publicAbstract: s("publicAbstract") || undefined, description: s("description"), objectives: s("objectives"), domain: s("domain"), faculty: s("faculty"), keywords: s("keywords"), supervisor: s("supervisor"), type: s("type"), date: s("date"), progress: s("progress") as Progress, team, files });
      if (!initial) { form.reset(); setTeam([]); setFiles([]); }
      setMsg("Saved.");
    } catch (x) { setMsg((x as Error).message); }
  }}>
    <h2 className="text-xl font-bold">{initial ? "Edit project" : "New project"}</h2>
    {input("title", "Title", true)}
    <label className="block text-sm">Public-safe title (required before review)<input name="publicTitle" aria-label="Public-safe title" maxLength={250} defaultValue={initial?.publicTitle} className="field" /></label>
    <label className="block text-sm">Public abstract (optional, up to 2,000 characters)<textarea name="publicAbstract" aria-label="Public abstract" maxLength={2000} defaultValue={initial?.publicAbstract} className="field" /></label>
    <p className="text-sm">These separate fields are published automatically after approval. Do not copy confidential details from the private title or description.</p>
    <textarea name="description" aria-label="Description" placeholder="Description" required minLength={20} defaultValue={initial?.description} className="field" />
    {input("objectives", "Objectives")}{input("domain", "Domain", true)}{input("keywords", "Keywords, comma separated")}{input("faculty", "Faculty", true)}{input("supervisor", "Supervisor")}
    <select name="type" aria-label="Project type" defaultValue={initial?.type} className="field"><option>Invention</option><option>Prototype</option><option>Startup idea</option></select>
    <label>Start date<input name="date" type="date" required defaultValue={initial?.date ?? new Date().toISOString().slice(0, 10)} className="field" /></label>
    <select name="progress" aria-label="Development status" defaultValue={initial?.progress} className="field">{stages.map(s => <option key={s}>{s}</option>)}</select>
    <fieldset className="grid gap-2"><legend className="font-bold">Team</legend>
      {team.map((m, i) => <p key={i} className="flex justify-between">{m.name} · {m.role}<button type="button" className="btn-quiet" onClick={() => setTeam(team.filter((_, j) => j !== i))}>Remove</button></p>)}
      <div className="flex flex-wrap gap-2"><input aria-label="Member name" placeholder="Member name" value={name} onChange={e => setName(e.target.value)} className="field !w-auto" /><input aria-label="Member role" placeholder="Role" value={role} onChange={e => setRole(e.target.value)} className="field !w-auto" /><button type="button" className="btn-quiet" onClick={() => { if (name.trim()) { setTeam([...team, { name: name.trim(), role: role.trim() || "Member" }]); setName(""); setRole(""); } }}>Add member</button></div>
    </fieldset>
    {!isApiMode && <label>Supporting documents (PDF, PNG or JPG, up to 5 MB)<input type="file" multiple accept=".pdf,.png,.jpg,.jpeg" className="field" onChange={e => {
      const picked = Array.from(e.target.files ?? []), ok = picked.filter(f => /\.(pdf|png|jpe?g)$/i.test(f.name) && f.size <= 5e6);
      setFiles([...files, ...ok.map(f => ({ name: f.name, size: f.size }))]); setMsg(ok.length < picked.length ? "Some files were refused (type or size)." : ""); e.target.value = "";
    }} /></label>}
    {isApiMode && <p className="text-sm">File uploads will be enabled in the upload phase.</p>}
    {files.map((f, i) => <p key={i} className="flex justify-between">{f.name}<button type="button" className="btn-quiet" onClick={() => setFiles(files.filter((_, j) => j !== i))}>Remove</button></p>)}
    <button className="btn justify-self-start">{initial ? "Save changes" : "Save as draft"}</button>{msg && <p role="status">{msg}</p>}
  </form>;
}
