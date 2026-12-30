"use client";
export default function ErrorPage({ reset }: { reset: () => void }) {
  return <main className="p-10"><h1 className="mb-4 text-2xl font-bold">Une erreur est survenue / Something went wrong</h1><button className="btn" onClick={reset}>Réessayer / Retry</button></main>;
}
