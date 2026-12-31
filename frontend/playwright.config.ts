import { defineConfig, devices } from "@playwright/test";

export default defineConfig({
  testDir: "./tests",
  fullyParallel: false,
  workers: 1,
  reporter: "list",
  expect: { timeout: 30_000 },
  use: {
    baseURL: "http://127.0.0.1:3100",
    ...devices["Desktop Chrome"],
  },
  webServer: {
    command: "npm run dev -- --hostname 127.0.0.1 --port 3100",
    url: "http://127.0.0.1:3100/login",
    reuseExistingServer: !process.env.CI,
    env: {
      NEXT_PUBLIC_DATA_MODE: "api",
      NEXT_PUBLIC_API_BASE_URL: "/api/v1",
      NEXT_DIST_DIR: ".next-e2e",
    },
    timeout: 120_000,
  },
});
