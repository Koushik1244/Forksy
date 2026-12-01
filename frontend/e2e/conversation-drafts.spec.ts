import { randomUUID } from "node:crypto";
import AxeBuilder from "@axe-core/playwright";
import { expect, test, type APIRequestContext, type Page } from "@playwright/test";

import type { Conversation } from "../src/lib/api";

const apiBaseUrl = process.env.NEXT_PUBLIC_API_BASE_URL ?? "http://localhost:8080";
const originalTimestamp = "2026-11-29T12:34:56.789Z";
const draftMessage = "A private draft transcript for the browser tests.";

async function post(request: APIRequestContext, path: string, data: object) {
  const csrfResponse = await request.get(`${apiBaseUrl}/api/v1/auth/csrf`);
  await expect(csrfResponse).toBeOK();
  const { token, headerName } = await csrfResponse.json();
  const response = await request.post(`${apiBaseUrl}${path}`, {
    data,
    headers: { [headerName]: token },
  });
  await expect(response).toBeOK();
  return response;
}

async function createDraft(request: APIRequestContext, visibility = "private") {
  const accountId = randomUUID();
  const credentials = {
    email: `browser-${accountId}@example.test`,
    password: "Browser-test-fixture-276",
  };
  await post(request, "/api/v1/auth/register", {
    ...credentials,
    displayName: "Browser Test",
  });
  await post(request, "/api/v1/auth/login", credentials);
  const response = await post(request, "/api/v1/conversations", {
    title: `Browser draft ${accountId}`,
    visibility,
    messages: [
      { role: "user", content: draftMessage, authoredAt: originalTimestamp },
    ],
  });
  return (await response.json()) as Conversation;
}

test("signing out clears the private transcript and owner controls", async ({ page }) => {
  const draft = await createDraft(page.request);
  const path = `/conversations/${draft.id}`;
  await page.goto(path);
  await expect(page.getByText(draftMessage)).toBeVisible();
  await expect(page.getByRole("button", { name: "Publish conversation" })).toBeVisible();

  await page.getByRole("button", { name: "Sign out" }).click();
  await expect(page).toHaveURL("/");
  await expect(page.getByText(draftMessage)).toHaveCount(0);
  await expect(page.getByRole("button", { name: "Publish conversation" })).toHaveCount(0);

  await page.goto(path);
  await expect(page.getByRole("heading", { name: "Conversation not available" })).toBeVisible();
  await expect(page.getByText(draftMessage)).toHaveCount(0);
});

test("editing draft metadata preserves the complete message timestamp", async ({ page }) => {
  const draft = await createDraft(page.request);
  const path = `/conversations/${draft.id}`;
  await page.goto(`${path}/edit`);
  await page.getByRole("textbox", { name: /^Description/ }).fill("Updated draft description");
  await page.getByRole("button", { name: "Save changes" }).click();
  await expect(page).toHaveURL(path);
  await expect(page.getByRole("article").getByText("Updated draft description")).toBeVisible();

  const response = await page.request.get(`${apiBaseUrl}/api/v1${path}`);
  await expect(response).toBeOK();
  const updated = (await response.json()) as Conversation;
  expect(updated.messages[0].authoredAt).toBe(originalTimestamp);
});

test("authors can reopen a saved draft from My conversations", async ({ page }) => {
  const draft = await createDraft(page.request);
  await page.goto("/");
  await page.getByRole("link", { name: "My conversations" }).click();
  await expect(page.getByRole("heading", { name: "My conversations" })).toBeVisible();
  await page.getByRole("link", { name: draft.title }).click();
  await expect(page.getByText(draftMessage)).toBeVisible();
});

test("unpublishing removes a conversation from Explore and reader access", async ({ page, browser, baseURL }) => {
  const draft = await createDraft(page.request, "public");
  const path = `/conversations/${draft.id}`;
  await post(page.request, `/api/v1${path}/publish`, {});

  const visitor = await browser.newPage({ baseURL });
  try {
    await visitor.goto("/explore");
    await expect(visitor.getByRole("link", { name: draft.title })).toBeVisible();

    await page.goto(path);
    await page.getByRole("button", { name: "Unpublish", exact: true }).click();
    await page.getByRole("button", { name: "Return to draft" }).click();
    await expect(page.getByRole("link", { name: "Edit draft" })).toBeVisible();

    await visitor.reload();
    await visitor.getByRole("searchbox").fill(draft.title);
    await visitor.getByRole("button", { name: "Search", exact: true }).click();
    await expect(visitor.getByRole("heading", { name: "No public conversations match these filters" })).toBeVisible();
    await visitor.goto(path);
    await expect(visitor.getByRole("heading", { name: "Conversation not available" })).toBeVisible();
  } finally {
    await visitor.close();
  }
});

async function checkAccessibility(page: Page, path: string) {
  await expect(page.getByRole("main").getByRole("heading", { level: 1 })).toBeVisible();
  const { violations } = await new AxeBuilder({ page })
    .withTags(["wcag2a", "wcag2aa", "wcag21a", "wcag21aa"])
    .analyze();
  expect.soft(violations.map(({ id, nodes }) => ({ id, targets: nodes.map((node) => node.target) })), path).toEqual([]);
  const overflow = await page.evaluate(() => document.documentElement.scrollWidth > window.innerWidth);
  expect.soft(overflow, path + " has horizontal overflow").toBe(false);
}

for (const viewport of [{ width: 1440, height: 900 }, { width: 390, height: 844 }]) {
  test("primary pages pass accessibility checks at " + viewport.width + "px", async ({ page }) => {
    test.slow();
    await page.setViewportSize(viewport);

    for (const path of ["/", "/login", "/register", "/explore"]) {
      await page.goto(path);
      await checkAccessibility(page, path);
    }

    const draft = await createDraft(page.request);
    for (const path of ["/conversations/mine", "/conversations/new", "/conversations/" + draft.id, "/conversations/" + draft.id + "/edit"]) {
      await page.goto(path);
      if (path === "/conversations/mine") await expect(page.getByRole("link", { name: draft.title })).toBeVisible();
      await checkAccessibility(page, path);
    }
  });
}

test("keyboard users can jump from navigation to page content", async ({ page }) => {
  await page.goto("/");
  await page.keyboard.press("Tab");
  await expect(page.getByRole("link", { name: "Skip to content" })).toBeFocused();
  await page.keyboard.press("Enter");
  await expect(page.getByRole("main")).toBeFocused();
});
