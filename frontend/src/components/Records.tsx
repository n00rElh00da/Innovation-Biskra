"use client";
import Link from "next/link";
import { useEffect, useState } from "react";
import { recordService as service, type Entry, type EntryInput, type Kind } from "@/services/records";
import { Badge } from "./ui";
import { downloadRecordCsv } from "./Stats";
import { isApiMode } from "@/services/api";
import { AttachmentList } from "./AttachmentList";
import { deleteAttachment, uploadAttachment } from "@/services/attachments";
import type { FileAttachment } from "@/types";
const MAX_FILE_SIZE = 25 * 1024 * 1024;
const extra: Record<Kind, [string, string, string?][]> = {
  patents: [["filingDate", "Filing date", "date"], ["organization", "Filing organization"], ["inventors", "Inventors, comma separated"], ["project", "Related project"]],
  startups: [["created", "Creation date", "date"], ["structure", "Accompanying structure"], ["products", "Products or services"], ["partners", "Partners"], ["project", "Related project"]],
};
export function useRecords(kind: Kind) {
  const [items, setItems] = useState<Entry[] | null>(null), [error, setError] = useState("");
  const load = () => service.list(kind).then(setItems).catch((e: Error) => setError(e.message));
  useEffect(() => { load(); }, [kind]);
  const run = <T,>(p: Promise<T>): Promise<T | undefined> => p.then(result => { setError(""); return load().then(() => result); }).catch((e: Error) => { setError(e.message); return undefined; });
  return { items, error, setError, run };
}
function Form({ kind, ownerId, initial, onSave }: { kind: Kind; ownerId: string; initial?: Entry; onSave: (data: EntryInput) => Promise<Entry | undefined> }) {
  const patent = kind === "patents", [files, setFiles] = useState<FileAttachment[]>(initial?.files ?? []), [pendingFiles, setPendingFiles] = useState<File[]>([]), [note, setNote] = useState(""), [saving, setSaving] = useState(false);
  return <form className="my-6 grid gap-3" onSubmit={async ev => {
    ev.preventDefault(); const form = ev.currentTarget, f = new FormData(form), s = (k: string) => String(f.get(k) ?? "").trim();
    setSaving(true);
    try {
      const saved = await onSave({ ownerId, title: s("title"), publicTitle: s("publicTitle") || undefined, publicAbstract: s("publicAbstract") || undefined, ref: s("ref"), status: s("status"), label: s("label") || undefined, details: Object.fromEntries(extra[kind].map(([k]) => [k, s(k)])), files: isApiMode ? [] : files });
      if (!saved) return;
      if (isApiMode) {
        for (const file of pendingFiles) {
          const uploaded = await uploadAttachment(kind, saved.id, file);
          setFiles(current => [...current, uploaded]);
          setPendingFiles(current => current.filter(item => item !== file));
        }
      }
      setNote("Saved.");
      if (!initial) { form.reset(); setFiles([]); setPendingFiles([]); }
    } catch (reason) {
      setNote((reason as Error).message);
    } finally {
      setSaving(false);
    }
  }}>
    <input name="title" aria-label="Name" placeholder={patent ? "Patent title" : "Startup name"} required pattern=".*\S.*" defaultValue={initial?.title} className="field" />
    <label className="text-sm">Public-safe title (required before review)<input name="publicTitle" maxLength={250} defaultValue={initial?.publicTitle} className="field" /></label>
    <label className="text-sm">Public abstract (optional, up to 2,000 characters)<textarea name="publicAbstract" maxLength={2000} defaultValue={initial?.publicAbstract} className="field" /></label>
    <p className="text-sm">These separate fields are published automatically after approval. Keep patent filing details and confidential business information private.</p>
    <input name="ref" aria-label={patent ? "Patent number" : "Sector"} placeholder={patent ? "Patent number" : "Sector"} required defaultValue={initial?.ref} className="field" />
    <select name="status" aria-label={patent ? "Patent status" : "Legal status"} defaultValue={initial?.status} className="field">{(patent ? ["In Preparation", "Filed", "Under Evaluation", "Granted"] : ["SARL", "EURL", "SPA", "Auto-entrepreneur"]).map(v => <option key={v}>{v}</option>)}</select>
    {!patent && <input name="label" aria-label="Label" placeholder="Label (optional)" defaultValue={initial?.label} className="field" />}
    {extra[kind].map(([k, label, type]) => <label key={k} className="text-sm">{label}<input name={k} type={type ?? "text"} defaultValue={initial?.details[k]} className="field" /></label>)}
    <label className="text-sm">Documents (PDF, PNG, JPG, up to 25 MiB each)<input type="file" multiple accept=".pdf,.png,.jpg,.jpeg" className="field" disabled={saving} onChange={e => {
      const all = Array.from(e.target.files ?? []), ok = all.filter(x => /\.(pdf|png|jpe?g)$/i.test(x.name) && x.size > 0 && x.size <= MAX_FILE_SIZE);
      if (isApiMode) setPendingFiles(current => [...current, ...ok]);
      else setFiles(current => [...current, ...ok.map(x => ({ name: x.name, size: x.size }))]);
      setNote(ok.length < all.length ? "Some files were refused (type or size)." : ""); e.target.value = "";
    }} /></label>
    <AttachmentList files={files} onRemove={async (_, index) => {
      const file = files[index];
      if (isApiMode && file?.id) await deleteAttachment(file.id);
      setFiles(current => current.filter((_, currentIndex) => currentIndex !== index));
    }} />
    {pendingFiles.map((file, i) => <p key={`${file.name}-${i}`} className="flex justify-between">{file.name} · waiting to upload<button type="button" className="btn-quiet" onClick={() => setPendingFiles(current => current.filter((_, j) => j !== i))}>Remove</button></p>)}
    <button className="btn justify-self-start" disabled={saving}>{saving ? "Saving…" : initial ? "Save changes" : patent ? "Add patent" : "Add startup"}</button>{note && <p role="status">{note}</p>}
  </form>;
}
const editable = (e: Entry) => e.validation === "Draft" || e.validation === "Rejected";
export function Records({ kind, userId }: { kind: Kind; userId: string }) {
  const { items, error, setError, run } = useRecords(kind), mine = items?.filter(e => e.ownerId === userId), [exportError, setExportError] = useState("");
  return <><Form kind={kind} ownerId={userId} onSave={data => run(service.save(kind, data))} />{error && <p role="alert">{error}</p>}{exportError && <p role="alert">{exportError}</p>}
    {mine?.length ? <button className="btn my-3" onClick={async () => {
      try { await downloadRecordCsv(kind, mine); setExportError(""); }
      catch (reason) { setExportError((reason as Error).message); }
    }}>Export my authorized {kind} CSV</button> : null}
    {!mine ? <p>Loading…</p> : !mine.length ? <p>Nothing here yet.</p> : mine.map(e => <article key={e.id} className="flex flex-wrap items-center justify-between gap-2 border-b border-line py-3">
      <Link className="font-bold underline" href={`/${kind}/${e.id}`}>{e.title}</Link><span>{e.ref} · {e.status} <Badge value={e.validation} /></span>
      {editable(e) && <button className="btn-quiet" onClick={() => {
        if (!e.publicTitle?.trim()) return setError("Add a distinct public-safe title before submitting.");
        run(service.submit(kind, e.id));
      }}>Submit for review</button>}</article>)}</>;
}
export function RecordDetail({ kind, userId, id }: { kind: Kind; userId: string; id: string }) {
  const { items, error, run } = useRecords(kind);
  if (!items) return <p>{error || "Loading…"}</p>;
  const e = items.find(x => x.id === id && x.ownerId === userId);
  if (!e) return <p>Not found.</p>;
  return <><p><Badge value={e.validation} /></p>{e.history.map(h => <p key={h.at}>{h.decision} on {h.at.slice(0, 10)} {h.reason}</p>)}{error && <p role="alert">{error}</p>}
    {editable(e) ? <Form kind={kind} ownerId={userId} initial={e} onSave={data => run(service.save(kind, data, e.id))} /> : <><dl className="mt-4">{[["Name", e.title], ["Public title", e.publicTitle], ["Public abstract", e.publicAbstract], [kind === "patents" ? "Number" : "Sector", e.ref], ["Status", e.status], ["Label", e.label], ...extra[kind].map(([k, l]) => [l, e.details[k]])].map(([k, v]) => <div key={k} className="border-b border-line py-2"><dt className="text-sm">{k}</dt><dd>{v || "Not provided"}</dd></div>)}</dl><AttachmentList files={e.files} /></>}</>;
}
export function RecordQueue({ kind, adminId }: { kind: Kind; adminId: string }) {
  const { items, error, setError, run } = useRecords(kind), [reasons, setReasons] = useState<Record<string, string>>({});
  const pending = items?.filter(e => e.validation === "Pending");
  const decide = (e: Entry, decision: "Approved" | "Rejected") => {
    const reason = reasons[e.id]?.trim();
    if (decision === "Rejected" && !reason) return setError("A rejection reason is required.");
    if (window.confirm(`${decision}: ${e.title}?`)) run(service.review(kind, e.id, { decision, adminId, reason: decision === "Rejected" ? reason : undefined }));
  };
  return <section className="mt-10"><h2 className="text-xl font-bold capitalize">{kind}</h2>{error && <p role="alert">{error}</p>}
    {!pending ? <p>Loading…</p> : !pending.length ? <p>Nothing waiting.</p> : pending.map(e => <article key={e.id} className="border-b border-line py-4">
      <b>{e.title}</b><p>{e.ref} · {e.status} · applicant {e.ownerId}</p><p className="text-sm">{Object.values(e.details).filter(Boolean).join(" · ")}</p><AttachmentList files={e.files} />
      {e.history.map(h => <p key={h.at} className="text-sm">{h.decision} {h.at.slice(0, 10)} {h.reason}</p>)}
      <textarea aria-label={`Rejection reason for ${e.title}`} placeholder="Reason (required to reject)" className="field my-2" onChange={x => setReasons({ ...reasons, [e.id]: x.target.value })} />
      <button className="btn me-2" onClick={() => decide(e, "Approved")}>Approve</button><button className="btn-quiet" onClick={() => decide(e, "Rejected")}>Reject</button></article>)}</section>;
}
