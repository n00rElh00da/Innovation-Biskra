import { expect, test, type Page, type Route } from "@playwright/test";

type AccountRole = "USER" | "ADMIN";
type Account = { id: string; name: string; email: string; role: AccountRole };
type Project = Record<string, unknown> & {
  id: string;
  ownerId: string;
  title: string;
  publicTitle: string;
  description: string;
  domain: string;
  faculty: string;
  progress: string;
  validation: string;
  history: unknown[];
  type: string;
  date: string;
};

async function respond(route: Route, payload: unknown, status = 200) {
  await route.fulfill({
    status,
    contentType: "application/json",
    body: JSON.stringify(payload),
  });
}

async function mockApi(page: Page, defaultRole: AccountRole = "USER") {
  let account: Account | null = defaultRole === "ADMIN"
    ? { id: "admin-1", name: "Test Admin", email: "admin@example.dz", role: "ADMIN" }
    : null;
  let project: Project | null = null;
  let createdProject: Record<string, unknown> | null = null;
  let uploadContentType = "";

  await page.route("**/api/v1/**", async route => {
    const request = route.request();
    const { pathname } = new URL(request.url());

    if (pathname === "/api/v1/auth/csrf") {
      await respond(route, { token: "test-csrf-token" });
      return;
    }

    if (pathname === "/api/v1/auth/login" && request.method() === "POST") {
      const body = request.postDataJSON() as { email: string };
      const isAdmin = body.email.startsWith("admin");
      account = isAdmin || defaultRole === "ADMIN"
        ? { id: "admin-1", name: "Test Admin", email: body.email, role: "ADMIN" }
        : { id: "user-1", name: "Test User", email: body.email, role: "USER" };
      await respond(route, account);
      return;
    }

    if (pathname === "/api/v1/auth/me") {
      if (!account) {
        await respond(route, { detail: "Unauthorized" }, 401);
        return;
      }
      await respond(route, account);
      return;
    }

    if (pathname === "/api/v1/projects" && request.method() === "GET") {
      await respond(route, project ? [project] : []);
      return;
    }

    if (pathname === "/api/v1/projects" && request.method() === "POST") {
      createdProject = request.postDataJSON() as Record<string, unknown>;
      const fields = createdProject;
      project = {
        ...fields,
        id: "project-created",
        ownerId: account?.id ?? "user-1",
        title: String(fields.title),
        publicTitle: String(fields.publicTitle),
        description: String(fields.description),
        domain: String(fields.domain),
        faculty: String(fields.faculty),
        progress: String(fields.progress),
        validation: "Draft",
        history: [],
        type: String(fields.type),
        date: String(fields.date),
        files: [],
      };
      await respond(route, project, 201);
      return;
    }

    if (pathname === "/api/v1/projects/project-created/attachments" && request.method() === "POST") {
      uploadContentType = request.headers()["content-type"] ?? "";
      await respond(route, { id: "file-1", name: "supporting.pdf", size: 19_456, contentType: "application/pdf" }, 201);
      return;
    }

    if (pathname === "/api/v1/dashboard/admin") {
      await respond(route, {
        projects: { total: 8, draft: 2, approved: 3, pending: 2, rejected: 1 },
        activeUsers: 12,
        pendingReviews: 3,
        patentsWithFilingActivity: 4,
        patentsGranted: 1,
        startups: 5,
        startupsWithLabels: 2,
      });
      return;
    }

    await respond(route, { detail: `Unexpected API request: ${request.method()} ${pathname}` }, 404);
  });

  return {
    getCreatedProject: () => createdProject,
    getUploadContentType: () => uploadContentType,
  };
}

test.beforeEach(async ({ page }) => {
  await page.addInitScript(() => localStorage.setItem("hub.lang", "en"));
});

test("user can log in, create a project draft, and upload a supporting file", async ({ page }) => {
  const api = await mockApi(page);
  await page.goto("/login");
  await page.getByLabel("Email").fill("user@example.dz");
  await page.getByLabel("Password").fill("safe-password");
  await page.getByRole("button", { name: "Sign in" }).click();

  await expect(page).toHaveURL(/\/projects$/);
  await page.getByRole("link", { name: /New declaration/ }).click();
  await page.getByLabel("Title", { exact: true }).fill("Water-saving prototype");
  await page.getByLabel("Public-safe title").fill("Water-saving prototype");
  await page.getByLabel("Description").fill("A prototype that reduces water use in local agriculture.");
  await page.getByLabel("Domain").fill("Agriculture");
  await page.getByLabel("Faculty").fill("Science and Technology");
  await page.getByLabel("Supporting documents (PDF, PNG or JPG, up to 25 MiB each)")
    .setInputFiles({ name: "supporting.pdf", mimeType: "application/pdf", buffer: Buffer.from("%PDF-1.7 test") });
  await expect(page.getByText("supporting.pdf · waiting to upload")).toBeVisible();
  await page.getByRole("button", { name: "Save as draft" }).click();

  await expect(page).toHaveURL(/\/projects$/);
  await expect(page.getByRole("heading", { name: "Water-saving prototype" })).toBeVisible();
  expect(api.getCreatedProject()).toMatchObject({
    title: "Water-saving prototype",
    publicTitle: "Water-saving prototype",
    domain: "Agriculture",
    faculty: "Science and Technology",
  });
  expect(api.getUploadContentType()).toContain("multipart/form-data");
});

test("admin dashboard shows metric names and definitions with API values", async ({ page }) => {
  await mockApi(page, "ADMIN");
  await page.goto("/admin/dashboard");
  await expect(page).toHaveURL(/\/admin\/dashboard$/);
  const metrics = page.locator("section.card");
  await expect(metrics.filter({ has: page.getByRole("heading", { name: "Active user accounts" }) }))
    .toContainText("12");
  await expect(metrics.filter({ has: page.getByRole("heading", { name: "Active user accounts" }) }))
    .toContainText("not inventor profiles");
  await expect(metrics.filter({ has: page.getByRole("heading", { name: "Pending reviews" }) }))
    .toContainText("Project, patent, and startup records");
  await expect(metrics.filter({ has: page.getByRole("heading", { name: "Patents with filing activity" }) }))
    .toContainText("Filed, under evaluation, or granted");
  await expect(metrics.filter({ has: page.getByRole("heading", { name: "Startups with labels" }) }))
    .toContainText("nonblank label");
});
