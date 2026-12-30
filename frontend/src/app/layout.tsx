import "@fontsource/ibm-plex-sans/400.css";
import "@fontsource/ibm-plex-sans/700.css";
import "@fontsource/ibm-plex-sans-arabic/400.css";
import "@fontsource/ibm-plex-sans-arabic/700.css";
import "./globals.css";
import type { ReactNode } from "react";
export const metadata = { title: "Innovation Biskra", description: "University innovation management" };
export default function Layout({ children }: { children: ReactNode }) {
  return <html lang="en" suppressHydrationWarning><head><script dangerouslySetInnerHTML={{ __html: "if(localStorage.getItem('hub.theme')==='dark')document.documentElement.classList.add('dark')" }} /></head><body>{children}</body></html>;
}
