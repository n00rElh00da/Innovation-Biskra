import { stages } from "@/types";
import type { Project, ProjectService, Validation } from "@/types";
const domains = ["AgriTech", "Renewable Energy", "Health", "Water", "Materials"];
const faculties = ["Exact Sciences", "Science and Technology", "Economics"];
const states: Validation[] = ["Approved", "Pending", "Draft", "Rejected"];
const seed: Project[] = Array.from({ length: 30 }, (_, i) => ({
  id: `p${i + 1}`, ownerId: `u${(i % 20) + 1}`, domain: domains[i % 5], type: ["Invention", "Prototype", "Startup idea"][i % 3], date: `${2023 + (i % 4)}-0${(i % 8) + 1}-15`, faculty: faculties[i % 3],
  title: `${domains[i % 5]} demo prototype ${i + 1}`, description: "Demonstration record for testing the platform.",
  progress: stages[i % 4], validation: states[i % 4],
  history: i % 4 === 0 || i % 4 === 3 ? [{ decision: i % 4 ? "Rejected" : "Approved", adminId: "admin1", at: "2026-11-02T09:00:00Z", ...(i % 4 ? { reason: "Objectives need more detail." } : {}) }] : [],
}));
const KEY = "hub.projects.v3";
const read = (): Project[] => JSON.parse(localStorage.getItem(KEY) ?? "null") ?? seed;
function change(id: string, from: Validation[], fn: (p: Project) => Project): Project {
  const all = read(), old = all.find(p => p.id === id);
  if (!old || !from.includes(old.validation)) throw new Error("This action is not allowed for the project.");
  const next = fn(old);
  localStorage.setItem(KEY, JSON.stringify(all.map(p => (p.id === id ? next : p))));
  return next;
}
const mock: ProjectService = {
  async list() { return read(); },
  async create(data) {
    const p: Project = { ...data, id: `p-${Date.now()}`, validation: "Draft", history: [] };
    localStorage.setItem(KEY, JSON.stringify([p, ...read()]));
    return p;
  },
  async update(id, data) { return change(id, ["Draft", "Pending", "Approved", "Rejected"], p => ({ ...p, ...data, validation: "Draft" })); },
  async setProgress(id, progress) { return change(id, ["Draft", "Pending", "Approved", "Rejected"], p => ({ ...p, progress })); },
  async submit(id) { return change(id, ["Draft", "Rejected"], p => ({ ...p, validation: "Pending" })); },
  async review(id, d) {
    if (d.decision === "Rejected" && !d.reason?.trim()) throw new Error("A rejection reason is required.");
    return change(id, ["Pending"], p => ({ ...p, validation: d.decision, history: [...p.history, { ...d, at: new Date().toISOString() }] }));
  },
};
import { toList } from "./toList";
async function call<T>(path: string, body?: unknown, method?: string): Promise<T> {
  const r = await fetch(`${process.env.NEXT_PUBLIC_API_BASE_URL ?? "/api"}${path}`, { method: method ?? (body ? "POST" : "GET"), credentials: "include", headers: { "Content-Type": "application/json" }, body: body ? JSON.stringify(body) : undefined });
  if (!r.ok) throw new Error(`Request failed (${r.status})`);
  return r.json() as Promise<T>;
}
const http: ProjectService = {
  list: async () => toList<Project>(await call("/projects")),
  create: d => call("/projects", d),
  update: (id, d) => call(`/projects/${id}`, d, "PUT"),
  setProgress: (id, progress) => call(`/projects/${id}/progress`, { progress }, "PATCH"),
  submit: id => call(`/projects/${id}/submit`, {}),
  review: (id, d) => call(`/projects/${id}/reviews`, d),
};
export const projectService = process.env.NEXT_PUBLIC_DATA_MODE === "api" ? http : mock;
