"use client";
import { useEffect, useState } from "react";
import { projectService } from "@/services/projects";
import type { Project } from "@/types";
export function useProjects() {
  const [items, setItems] = useState<Project[] | null>(null), [error, setError] = useState("");
  useEffect(() => { projectService.list().then(setItems).catch((e: Error) => setError(e.message)); }, []);
  return { items, error };
}
