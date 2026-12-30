"use client";
import Link from "next/link";
import type { ReactNode } from "react";
import { LangSwitch, useT } from "@/i18n";
import { Logo } from "./Logo";
import Network from "./Network";
export function AuthLayout({ children }: { children: ReactNode }) {
  const t = useT();
  return <div className="grid min-h-screen lg:grid-cols-[2fr_3fr]">
    <section className="side flex flex-col gap-6 p-8">
      <Link href="/"><Logo /></Link><Network />
      <h1 className="rise text-3xl font-bold leading-tight">{t("hero")}</h1><p className="rise opacity-80" style={{ animationDelay: ".1s" }}>{t("lead")}</p>
      <ol className="space-y-3">{["s1", "s2", "s3"].map((k, i) => <li key={k} className="rise flex items-center gap-3" style={{ animationDelay: `${0.2 + i * 0.1}s` }}><span className="grid h-7 w-7 place-items-center rounded-full border border-[#2dd4bf]">{i + 1}</span>{t(k)}</li>)}</ol>
      <p className="mt-auto text-sm opacity-70">{t("private")}</p>
    </section>
    <main className="p-6"><div className="flex justify-end"><LangSwitch /></div><div className="enter mx-auto mt-8 max-w-xl">{children}</div></main>
  </div>;
}
export function Tabs({ active }: { active: "login" | "register" }) {
  const t = useT();
  return <nav className="lang mb-6 w-fit">{(["login", "register"] as const).map(k => <Link key={k} href={`/${k}`} aria-current={active === k ? "page" : undefined}>{t(k === "login" ? "signin" : "signup")}</Link>)}</nav>;
}
