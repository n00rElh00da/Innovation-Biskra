"use client";
import { LangSwitch, useT } from "@/i18n";
import { FolderOpen, CirclePlus, User as UserIcon, LayoutDashboard, FileCheck, List, History, Award, Rocket, Globe } from "lucide-react";
import { Logo } from "./Logo";
import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useEffect, useState, type ReactNode } from "react";
import { auth, type User } from "@/services/auth";
import type { Role } from "@/types";
export function ThemeToggle() {
  const t = useT();
  return <button className="btn-quiet" onClick={() => { const d = document.documentElement.classList.toggle("dark"); localStorage.setItem("hub.theme", d ? "dark" : "light"); }}>{t("theme")}</button>;
}
export function Badge({ value }: { value: string }) { const t = useT(); return <span className={`badge ${value}`}>{t(value)}</span>; }
const menus = {
  user: [["/projects", "mine", FolderOpen], ["/projects/new", "new", CirclePlus], ["/profile", "profile", UserIcon], ["/dashboard", "overview", LayoutDashboard], ["/patents", "patents", Award], ["/startups", "startups", Rocket], ["/innovation", "directory", Globe]],
  admin: [["/admin/dashboard", "dash", LayoutDashboard], ["/admin/reviews", "queue", FileCheck], ["/admin/projects", "all", List], ["/admin/history", "history", History], ["/innovation", "directory", Globe]],
} as const;
export function Shell({ role, title, children }: { role: Role; title: string; children: (u: User) => ReactNode }) {
  const router = useRouter(), path = usePathname(), t = useT();
  const [user, setUser] = useState<User | null>(null);
  const [error, setError] = useState("");
  useEffect(() => {
    let active = true;
    auth.current().then(u => {
      if (!active) return;
      if (u?.role === role) setUser(u);
      else router.replace("/login");
    }).catch((reason: Error) => {
      if (active) setError(reason.message);
    });
    return () => { active = false; };
  }, [role, router]);
  if (!user) return <p className="p-8" role={error ? "alert" : undefined}>{error || t("loading")}</p>;
  const known = menus[role].find(([href]) => href === path);
  return <div className="md:flex">
    <aside className="side flex flex-col gap-2 p-4 md:sticky md:top-0 md:h-screen md:w-56 md:shrink-0 md:overflow-y-auto">
      <Link href="/"><Logo /></Link><LangSwitch />
      <nav className="flex gap-1 overflow-x-auto md:flex-col">{menus[role].map(([href, key, Icon]) => <Link key={href} href={href} aria-current={path === href ? "page" : undefined} className="navlink"><Icon size={16} aria-hidden />{t(key)}</Link>)}</nav>
      <div className="flex flex-wrap items-center gap-2 md:mt-auto"><b className="w-full">{user.name}</b><ThemeToggle /><button className="btn-quiet" onClick={async () => {
        try { await auth.logout(); router.push("/login"); }
        catch (reason) { setError((reason as Error).message); }
      }}>{t("out")}</button></div>
    </aside>
    <main className="enter min-w-0 flex-1 p-6 md:p-8"><h1 className="mb-6 text-3xl font-bold">{known ? t(known[1]) : title}</h1>{children(user)}</main>
  </div>;
}
