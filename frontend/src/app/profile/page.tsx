"use client";
import { useState } from "react";
import { ProfileFields } from "@/components/ProfileFields";
import { Shell } from "@/components/ui";
import { auth } from "@/services/auth";
function Form({ id }: { id: string }) {
  const [saved, setSaved] = useState(false);
  return <form className="space-y-4" onChange={() => setSaved(false)} onSubmit={e => { e.preventDefault(); auth.saveProfile(id, Object.fromEntries(new FormData(e.currentTarget)) as Record<string, string>); setSaved(true); }}>
    <ProfileFields values={auth.profile(id)} /><button className="btn me-3">Save</button><button type="reset" className="btn-quiet">Cancel</button>{saved && <p role="status">Profile saved.</p>}
  </form>;
}
export default function Page() { return <Shell role="inventor" title="My profile">{u => <Form id={u.id} />}</Shell>; }
