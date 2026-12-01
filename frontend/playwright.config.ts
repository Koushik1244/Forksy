import { defineConfig } from "@playwright/test";

export default defineConfig({
  testDir: "./e2e",
  use: {
    baseURL: process.env.FORKSY_E2E_ORIGIN ?? "http://localhost:3000",
    trace: "retain-on-failure",
  },
});
