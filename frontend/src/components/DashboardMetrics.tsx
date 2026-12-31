type StatusCounts = { total: number; draft: number; approved: number; pending: number; rejected: number };

export type PersonalMetrics = { projects: StatusCounts; patents: StatusCounts; startups: StatusCounts };
export type InstitutionMetrics = {
  projects: StatusCounts;
  activeUsers: number;
  pendingReviews: number;
  patentsWithFilingActivity: number;
  patentsGranted: number;
  startups: number;
  startupsWithLabels: number;
};

export function StatusSummary({ metrics }: { metrics: PersonalMetrics }) {
  return <div className="grid gap-4 md:grid-cols-3">
    {(["projects", "patents", "startups"] as const).map(kind => {
      const count = metrics[kind];
      return <section key={kind} className="card">
        <h2 className="font-bold capitalize">{kind}</h2>
        <p className="my-2 text-3xl font-extrabold">{count.total}</p>
        <p className="text-sm">Total registered · {count.draft} draft · {count.approved} approved · {count.pending} pending · {count.rejected} rejected</p>
      </section>;
    })}
  </div>;
}

export function InstitutionSummary({ metrics }: { metrics: InstitutionMetrics }) {
  const values = [
    ["Projects", metrics.projects.total, `${metrics.projects.draft} draft · ${metrics.projects.approved} approved · ${metrics.projects.pending} pending · ${metrics.projects.rejected} rejected`],
    ["Active user accounts", metrics.activeUsers, "Active USER accounts; not inventor profiles"],
    ["Pending reviews", metrics.pendingReviews, "Project, patent, and startup records awaiting an admin decision"],
    ["Patents with filing activity", metrics.patentsWithFilingActivity, "Filed, under evaluation, or granted; granted is included"],
    ["Patents granted", metrics.patentsGranted, "Granted patents; included in filing activity"],
    ["Startups", metrics.startups, "Registered startup records"],
    ["Startups with labels", metrics.startupsWithLabels, "Startup records with a nonblank label"],
  ] as const;
  return <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
    {values.map(([label, value, detail]) => <section key={label} className="card">
      <h2 className="font-bold">{label}</h2><p className="my-2 text-3xl font-extrabold">{value}</p><p className="text-sm">{detail}</p>
    </section>)}
  </div>;
}
