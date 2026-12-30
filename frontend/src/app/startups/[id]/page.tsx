"use client";
import { useParams } from "next/navigation";
import { RecordDetail } from "@/components/Records";
import { Shell } from "@/components/ui";
export default function Page() { const { id } = useParams<{ id: string }>(); return <Shell role="inventor" title="Details">{u => <RecordDetail kind="startups" userId={u.id} id={id} />}</Shell>; }
