import type { FileAttachment } from "@/types";
import { apiDownload, apiRequest, apiUpload } from "./api";

export type AttachmentResource = "projects" | "patents" | "startups";

export function uploadAttachment(resource: AttachmentResource, resourceId: string, file: File) {
  return apiUpload<FileAttachment>(`/${resource}/${resourceId}/attachments`, file);
}

export function downloadAttachment(id: string) {
  return apiDownload(`/files/${id}/download`);
}

export function deleteAttachment(id: string) {
  return apiRequest<void>(`/files/${id}`, { method: "DELETE" });
}

export function saveBlob(blob: Blob, filename: string) {
  const url = URL.createObjectURL(blob);
  const link = document.createElement("a");
  link.href = url;
  link.download = filename;
  link.click();
  window.setTimeout(() => URL.revokeObjectURL(url), 1000);
}
