"use client";
import { useT } from "@/i18n";
export const fields = ["lastName", "firstName", "email", "phone", "status", "level", "faculty", "department", "speciality", "laboratory"];
export function ProfileFields({ values = {}, emailReadOnly = false }: { values?: Record<string, string>; emailReadOnly?: boolean }) {
  const t = useT();
  return <div className="grid gap-3 md:grid-cols-2">{fields.map(k => <label key={k} className="block text-sm">{t(k)}<input name={k} type={k === "email" ? "email" : "text"} required={k !== "laboratory"} readOnly={k === "email" && emailReadOnly} defaultValue={values[k]} className="field" /></label>)}</div>;
}
