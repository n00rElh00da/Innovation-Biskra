"use client";
import Link from "next/link";
import { AuthLayout } from "@/components/AuthLayout";
import { useT } from "@/i18n";
export default function Home() {
  const t = useT();
  return <AuthLayout><div className="mt-16 grid gap-4"><Link href="/login" className="btn text-center">{t("signin")}</Link><Link href="/register" className="btn-quiet text-center">{t("signup")}</Link><Link href="/innovation" className="text-center underline">{t("directory")}</Link></div></AuthLayout>;
}
