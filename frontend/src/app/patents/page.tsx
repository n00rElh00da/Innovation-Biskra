"use client";
import { Shell } from "@/components/ui";
import { Records } from "@/components/Records";
export default function Page() { return <Shell role="inventor" title="My patents">{u => <Records kind="patents" userId={u.id} />}</Shell>; }
