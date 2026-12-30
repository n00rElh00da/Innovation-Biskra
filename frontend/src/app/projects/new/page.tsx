"use client";
import { useRouter } from "next/navigation";
import { ProjectForm } from "@/components/ProjectForm";
import { Shell } from "@/components/ui";
import { projectService } from "@/services/projects";
export default function Page() {
  const router = useRouter();
  return <Shell role="inventor" title="New declaration">{u => <div className="card max-w-3xl"><ProjectForm ownerId={u.id} onSave={async d => { await projectService.create(d); router.push("/projects"); }} /></div>}</Shell>;
}
