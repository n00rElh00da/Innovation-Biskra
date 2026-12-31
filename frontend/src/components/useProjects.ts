"use client";
import { useEffect, useState } from "react";
import { projectService } from "@/services/projects";
import type { Project } from "@/types";
export function useProjects(enabled = true) {
  const [items, setItems] = useState<Project[] | null>(null), [error, setError] = useState("");
  useEffect(() => {
    if (!enabled) return;
    projectService.list().then(setItems).catch((e: Error) => setError(e.message));
  }, [enabled]);
  return { items, error };
}
