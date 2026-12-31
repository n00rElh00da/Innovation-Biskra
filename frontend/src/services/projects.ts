import { stages } from "@/types";
import type { FileAttachment, Project, ProjectService, Validation } from "@/types";
import { apiRequest, isApiMode } from "./api";
import { toList } from "./toList";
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
const http: ProjectService = {
  list: async () => toList<Project>(await apiRequest<unknown>("/projects")),
  create: ({ ownerId: _ownerId, files: _files, ...data }) => apiRequest<Project>("/projects", { method: "POST", body: JSON.stringify(data) }),
  update: (id, { ownerId: _ownerId, files: _files, ...data }) => apiRequest<Project>(`/projects/${id}`, { method: "PUT", body: JSON.stringify(data) }),
  setProgress: (id, progress) => apiRequest<Project>(`/projects/${id}/progress`, { method: "PATCH", body: JSON.stringify({ progress }) }),
  submit: id => apiRequest<Project>(`/projects/${id}/submit`, { method: "POST" }),
  review: (id, { decision, reason }) => apiRequest<Project>(`/projects/${id}/reviews`, { method: "POST", body: JSON.stringify({ decision, reason }) }),
};
export const projectService = isApiMode ? http : mock;
