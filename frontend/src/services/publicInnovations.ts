import { apiRequest } from "./api";

export type PublicInnovationType = "projects" | "patents" | "startups";
export type PublicInnovation = {
  id: string;
  type: PublicInnovationType;
  publicTitle: string;
  publicAbstract: string | null;
  domain: string | null;
  faculty: string | null;
  category: string | null;
};
export type PublicInnovationPage = {
  content: PublicInnovation[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
};

export async function listPublicInnovations(filters: {
  page: number;
  size: number;
  query: string;
  type: PublicInnovationType | "";
  domain: string;
  faculty: string;
}, signal?: AbortSignal) {
  const params = new URLSearchParams({
    page: String(filters.page),
    size: String(filters.size),
  });
  if (filters.query.trim()) params.set("q", filters.query.trim());
  if (filters.type) params.set("type", filters.type);
  if (filters.domain.trim()) params.set("domain", filters.domain.trim());
  if (filters.faculty.trim()) params.set("faculty", filters.faculty.trim());
  return apiRequest<PublicInnovationPage>(`/public/innovations?${params}`, { signal });
}
