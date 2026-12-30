/** Accepts a plain array or a Spring page ({ content: [...] }). Only the first page is read. */
export function toList<T>(data: unknown): T[] {
  if (Array.isArray(data)) return data as T[];
  if (data && typeof data === "object" && "content" in data && Array.isArray(data.content)) return data.content as T[];
  throw new Error("Unexpected response from the server.");
}
