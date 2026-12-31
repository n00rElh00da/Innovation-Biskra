"use client";
import { useEffect, useState } from "react";
import { ProfileFields } from "@/components/ProfileFields";
import { Shell } from "@/components/ui";
import { auth } from "@/services/auth";
function Form({ id }: { id: string }) {
  const [profile, setProfile] = useState<Record<string, string> | null>(null);
  const [saved, setSaved] = useState(false), [error, setError] = useState("");
  useEffect(() => {
    let active = true;
    auth.profile(id).then(value => { if (active) setProfile(value); }).catch((reason: Error) => { if (active) setError(reason.message); });
    return () => { active = false; };
  }, [id]);
  if (!profile) return <p role={error ? "alert" : undefined}>{error || "Loading…"}</p>;
  return <form className="space-y-4" onChange={() => setSaved(false)} onSubmit={async e => {
    e.preventDefault();
    try {
      await auth.saveProfile(id, Object.fromEntries(new FormData(e.currentTarget)) as Record<string, string>);
      setSaved(true); setError("");
    } catch (reason) { setError((reason as Error).message); }
  }}>
    <ProfileFields values={profile} emailReadOnly /><button className="btn me-3">Save</button><button type="reset" className="btn-quiet">Cancel</button>{saved && <p role="status">Profile saved.</p>}{error && <p role="alert">{error}</p>}
  </form>;
}
export default function Page() { return <Shell role="user" title="My profile">{u => <Form id={u.id} />}</Shell>; }
