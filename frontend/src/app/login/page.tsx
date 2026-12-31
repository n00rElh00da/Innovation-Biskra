"use client";
import { useRouter } from "next/navigation";
import { useState } from "react";
import { AuthLayout, Tabs } from "@/components/AuthLayout";
import { useT } from "@/i18n";
import { auth } from "@/services/auth";
export default function Login() {
  const router = useRouter(), t = useT();
  const [error, setError] = useState("");
  return <AuthLayout><Tabs active="login" />
    <form className="space-y-4" onSubmit={async e => {
      e.preventDefault(); const f = new FormData(e.currentTarget);
      try { const u = await auth.login(String(f.get("email")), String(f.get("password"))); router.push(u.role === "admin" ? "/admin/dashboard" : "/projects"); }
      catch (x) { setError((x as Error).message); }
    }}>
      <label className="block">{t("email")}<input name="email" type="email" required className="field" /></label>
      <label className="block">{t("password")}<input name="password" type="password" required className="field" /></label>
      {error && <p role="alert">{error}</p>}
      <button className="btn w-full">{t("signin")}</button>
    </form>
    <p className="mt-6 text-sm">{t("demo")}: inventor@demo.dz / admin@demo.dz · demo1234</p>
  </AuthLayout>;
}
