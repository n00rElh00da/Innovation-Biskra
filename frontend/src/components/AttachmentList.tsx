"use client";
import { useState } from "react";
import type { FileAttachment } from "@/types";
import { downloadAttachment, saveBlob } from "@/services/attachments";

export function AttachmentList({
  files,
  onRemove,
}: {
  files: FileAttachment[];
  onRemove?: (file: FileAttachment, index: number) => Promise<void>;
}) {
  const [error, setError] = useState("");
  if (!files.length) return <p className="text-sm">No documents uploaded.</p>;
  return <div className="grid gap-2">
    {files.map((file, index) => {
      const id = file.id;
      return <div key={id ?? `${file.name}-${index}`} className="flex flex-wrap items-center justify-between gap-2">
      <span>{file.name} · {(file.size / (1024 * 1024)).toFixed(2)} MiB</span>
      {id && <div className="flex gap-2">
        <button type="button" className="btn-quiet" onClick={async () => {
          try {
            saveBlob(await downloadAttachment(id), file.name);
            setError("");
          } catch (reason) {
            setError((reason as Error).message);
          }
        }}>Download</button>
      </div>}
      {onRemove && <button type="button" className="btn-quiet" onClick={async () => {
          try {
            await onRemove(file, index);
            setError("");
          } catch (reason) {
            setError((reason as Error).message);
          }
        }}>Remove</button>}
    </div>;
    })}
    {error && <p role="alert">{error}</p>}
  </div>;
}
