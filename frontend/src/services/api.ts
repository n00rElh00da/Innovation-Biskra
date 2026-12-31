export class ApiError extends Error {
  constructor(public readonly status: number, message: string) {
    super(message);
    this.name = "ApiError";
  }
}

const baseUrl = (process.env.NEXT_PUBLIC_API_BASE_URL ?? "/api/v1").replace(/\/+$/, "");
let csrfToken: string | null = null;
let csrfRequest: Promise<string> | null = null;

function url(path: string) {
  return `${baseUrl}${path.startsWith("/") ? path : `/${path}`}`;
}

async function getCsrfToken(): Promise<string> {
  if (csrfToken) return csrfToken;
  if (csrfRequest) return csrfRequest;
  csrfRequest = (async () => {
    const response = await fetch(url("/auth/csrf"), {
      credentials: "include",
      headers: { Accept: "application/json" },
    });
    if (!response.ok) throw new ApiError(response.status, `Request failed (${response.status}).`);
    const payload = await response.json() as { token?: string };
    if (!payload.token) throw new Error("The server did not provide a CSRF token.");
    csrfToken = payload.token;
    return payload.token;
  })();
  try {
    return await csrfRequest;
  } finally {
    csrfRequest = null;
  }
}

export function clearCsrfToken() {
  csrfToken = null;
}

async function responseError(response: Response): Promise<ApiError> {
  const text = await response.text();
  let message = text || `Request failed (${response.status}).`;
  try {
    const payload = JSON.parse(text) as { detail?: string; title?: string };
    message = payload.detail || payload.title || message;
  } catch {
    // Non-JSON errors keep their response text.
  }
  return new ApiError(response.status, message);
}

export async function apiRequest<T>(path: string, init: RequestInit = {}): Promise<T> {
  const method = (init.method ?? "GET").toUpperCase();
  const headers = new Headers(init.headers);
  if (!headers.has("Accept")) headers.set("Accept", "application/json");
  if (init.body !== undefined && !headers.has("Content-Type")) headers.set("Content-Type", "application/json");
  if (!["GET", "HEAD", "OPTIONS"].includes(method) && !headers.has("X-CSRF-TOKEN")) {
    headers.set("X-CSRF-TOKEN", await getCsrfToken());
  }
  const response = await fetch(url(path), { ...init, method, headers, credentials: "include" });
  if (!response.ok) throw await responseError(response);
  if (response.status === 204) return undefined as T;
  return response.json() as Promise<T>;
}

export async function apiUpload<T>(path: string, file: File): Promise<T> {
  const body = new FormData();
  body.append("file", file);
  const response = await fetch(url(path), {
    method: "POST",
    credentials: "include",
    headers: {
      Accept: "application/json",
      "X-CSRF-TOKEN": await getCsrfToken(),
    },
    body,
  });
  if (!response.ok) throw await responseError(response);
  return response.json() as Promise<T>;
}

export async function apiDownload(path: string): Promise<Blob> {
  const response = await fetch(url(path), {
    credentials: "include",
    headers: { Accept: "application/octet-stream" },
  });
  if (!response.ok) throw await responseError(response);
  return response.blob();
}

export async function apiCsv(path: string): Promise<Blob> {
  const response = await fetch(url(path), {
    credentials: "include",
    headers: { Accept: "text/csv" },
  });
  if (!response.ok) throw await responseError(response);
  return response.blob();
}

export const isApiMode = process.env.NEXT_PUBLIC_DATA_MODE === "api";
