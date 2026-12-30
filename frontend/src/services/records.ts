import type { Decision, Validation } from "@/types";
export type Kind = "patents" | "startups";
export interface Entry { id: string; ownerId: string; title: string; ref: string; status: string; label?: string; validation: Validation; history: Decision[]; details: Record<string, string>; files: { name: string; size: number }[] }
export type EntryInput = Pick<Entry, "ownerId" | "title" | "ref" | "status" | "label" | "details" | "files">;
export interface RecordService {
  list(kind: Kind): Promise<Entry[]>;
  save(kind: Kind, data: EntryInput, id?: string): Promise<void>;
  submit(kind: Kind, id: string): Promise<void>;
  review(kind: Kind, id: string, d: Omit<Decision, "at">): Promise<void>;
}
const seed = (k: Kind): Entry[] => Array.from({ length: k === "patents" ? 10 : 8 }, (_, i) => ({ id: `${k}${i}`, ownerId: `u${(i % 4) + 1}`, title: `Demo ${k.slice(0, -1)} ${i + 1}`, ref: k === "patents" ? `DZ-DEMO-${100 + i}` : ["AgriTech", "Health"][i % 2], status: k === "patents" ? ["In Preparation", "Filed", "Under Evaluation", "Granted"][i % 4] : ["SARL", "EURL"][i % 2], label: k === "startups" && i % 3 === 0 ? "Demo label" : undefined, validation: i % 2 ? "Pending" : "Draft", history: [], details: {}, files: [] }));
const read = (k: Kind): Entry[] => JSON.parse(localStorage.getItem(`hub.${k}.v2`) ?? "null") ?? seed(k);
const write = (k: Kind, a: Entry[]) => localStorage.setItem(`hub.${k}.v2`, JSON.stringify(a));
function change(k: Kind, id: string, from: Validation[], fn: (e: Entry) => Entry) {
  const all = read(k), old = all.find(e => e.id === id);
  if (!old || !from.includes(old.validation)) throw new Error("This action is not allowed.");
  write(k, all.map(e => (e.id === id ? fn(old) : e)));
}
const mock: RecordService = {
  async list(k) { return read(k); },
  async save(k, data, id) {
    if (id) change(k, id, ["Draft", "Rejected"], e => ({ ...e, ...data }));
    else write(k, [{ ...data, id: `${k}-${Date.now()}`, validation: "Draft", history: [] }, ...read(k)]);
  },
  async submit(k, id) { change(k, id, ["Draft", "Rejected"], e => ({ ...e, validation: "Pending" })); },
  async review(k, id, d) {
    if (d.decision === "Rejected" && !d.reason?.trim()) throw new Error("A rejection reason is required.");
    change(k, id, ["Pending"], e => ({ ...e, validation: d.decision, history: [...e.history, { ...d, at: new Date().toISOString() }] }));
  },
};
async function call(path: string, method = "GET", body?: unknown) {
  const r = await fetch(`${process.env.NEXT_PUBLIC_API_BASE_URL ?? "/api"}/${path}`, { method, credentials: "include", headers: { "Content-Type": "application/json" }, body: body ? JSON.stringify(body) : undefined });
  if (!r.ok) throw new Error(`Request failed (${r.status})`);
  return r;
}
import { toList } from "./toList";
const http: RecordService = {
  list: async k => toList<Entry>(await (await call(k)).json()),
  save: async (k, d, id) => { await call(id ? `${k}/${id}` : k, id ? "PUT" : "POST", d); },
  submit: async (k, id) => { await call(`${k}/${id}/submit`, "POST"); },
  review: async (k, id, d) => { await call(`${k}/${id}/reviews`, "POST", d); },
};
export const recordService = process.env.NEXT_PUBLIC_DATA_MODE === "api" ? http : mock;
