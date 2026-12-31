export type Role = "user" | "admin";
export type Validation = "Draft" | "Pending" | "Approved" | "Rejected";
export const stages = ["Idea", "Prototype", "Pilot", "Commercialisation"] as const;
export type Progress = (typeof stages)[number];
export interface Decision { decision: "Approved" | "Rejected"; adminId: string; at: string; reason?: string }
export interface FileAttachment { id?: string; name: string; size: number; contentType?: string; uploadedAt?: string }
export interface Project { id: string; ownerId: string; title: string; publicTitle?: string; publicAbstract?: string; description: string; domain: string; faculty: string; progress: Progress; validation: Validation; history: Decision[]; type: string; date: string; objectives?: string; keywords?: string; supervisor?: string; team?: { name: string; role: string }[]; files?: FileAttachment[] }
export type NewProject = Pick<Project, "ownerId" | "title" | "publicTitle" | "publicAbstract" | "description" | "domain" | "faculty" | "progress" | "type" | "date" | "objectives" | "keywords" | "supervisor" | "team" | "files">;
export interface ProjectService {
  list(): Promise<Project[]>;
  create(data: NewProject): Promise<Project>;
  update(id: string, data: NewProject): Promise<Project>;
  setProgress(id: string, progress: Progress): Promise<Project>;
  submit(id: string): Promise<Project>;
  review(id: string, d: Omit<Decision, "at">): Promise<Project>;
}
