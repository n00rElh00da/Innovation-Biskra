"use client";
import { Shell } from "@/components/ui";
import { Records } from "@/components/Records";
export default function Page() { return <Shell role="inventor" title="My startups">{u => <Records kind="startups" userId={u.id} />}</Shell>; }
