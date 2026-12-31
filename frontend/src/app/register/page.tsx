"use client";
import { useRouter } from "next/navigation";
import { useState } from "react";
import { AuthLayout, Tabs } from "@/components/AuthLayout";
import { useT } from "@/i18n";
import { ProfileFields } from "@/components/ProfileFields";
import { auth } from "@/services/auth";
export default function Register() {
  const t = useT(), router = useRouter(), [error, setError] = useState("");
  return <AuthLayout><Tabs active="register" />
    <form className="space-y-4" onSubmit={async e => {
      e.preventDefault();
      try {
        const user = await auth.register(Object.fromEntries(new FormData(e.currentTarget)) as Record<string, string>);
        router.push(user.role === "admin" ? "/admin/dashboard" : "/dashboard");
      } catch (x) { setError((x as Error).message); }
    }}>
      <ProfileFields />
      <input name="password" type="password" minLength={8} required aria-label={t("password")} placeholder={t("password")} className="field" />
      <input name="confirm" type="password" required aria-label={t("confirm")} placeholder={t("confirm")} className="field" />
      {error && <p role="alert">{error}</p>}<button className="btn">{t("register")}</button>
    </form></AuthLayout>;
}
