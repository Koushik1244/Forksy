import { randomUUID } from "node:crypto";
import { expect, test, type Page } from "@playwright/test";

async function signUp(page: Page, displayName: string) {
  await page.goto("/register");
  await expect(page.getByRole("complementary").getByRole("link", {
    name: "Create account",
    exact: true,
  })).toBeVisible();
  await page.getByLabel("Display name").fill(displayName);
  await page.getByLabel("Email address").fill("browser-" + randomUUID() + "@example.test");
  await page.getByLabel(/^Password/).fill("Browser-test-fixture-276");
  await page.getByRole("button", { name: "Create account", exact: true }).click();
  await expect(page.getByRole("heading", { name: "New conversation", exact: true })).toBeVisible();
}

test("an author can publish and another account can find, fork, and revise the transcript", async ({
  page,
  browser,
  baseURL,
}) => {
  const title = "Browser publication " + randomUUID();
  const originalMessage = "What do we know about the opening chapter?";
  const assistantMessage = "Start with the narrator and the setting.";
  const forkMessage = "How does the setting influence the narrator?";

  await signUp(page, "Browser Author");
  await page.getByLabel("Conversation title").fill(title);
  await page.getByRole("textbox", { name: "Message 1 content" }).fill(originalMessage);
  await page.getByRole("button", { name: "Add message" }).click();
  await page.getByRole("textbox", { name: "Message 2 content" }).fill(assistantMessage);
  await page.getByLabel("Visibility").selectOption("public");
  await page.getByRole("button", { name: "Create draft" }).click();
  await expect(page.getByRole("heading", { name: title })).toBeVisible();
  const sourcePath = new URL(page.url()).pathname;
  await page.getByRole("button", { name: "Publish conversation" }).click();
  await expect(page.getByRole("button", { name: "Unpublish", exact: true })).toBeVisible();

  const reader = await browser.newPage({ baseURL });
  try {
    await signUp(reader, "Browser Reader");
    await reader.getByRole("link", { name: "Explore", exact: true }).click();
    await reader.getByRole("searchbox").fill(title);
    await reader.getByRole("button", { name: "Search", exact: true }).click();
    await reader.getByRole("link", { name: title }).click();
    await expect(reader.getByRole("region", { name: "Conversation transcript" }).getByText(originalMessage)).toBeVisible();
    await expect(reader.getByRole("region", { name: "Conversation transcript" }).getByText(assistantMessage)).toBeVisible();

    await reader.getByRole("button", { name: "Fork conversation" }).click();
    await expect(reader.getByRole("link", { name: "its parent conversation" })).toHaveAttribute("href", sourcePath);
    await reader.getByRole("link", { name: "Edit draft" }).click();
    await reader.getByRole("textbox", { name: "Message 1 content" }).fill(forkMessage);
    await reader.getByRole("button", { name: "Save changes" }).click();
    await expect(reader.getByRole("region", { name: "Conversation transcript" }).getByText(forkMessage)).toBeVisible();

    await page.reload();
    const sourceTranscript = page.getByRole("region", { name: "Conversation transcript" });
    await expect(sourceTranscript.getByText(originalMessage)).toBeVisible();
    await expect(sourceTranscript.getByText(forkMessage)).toHaveCount(0);
  } finally {
    await reader.close();
  }
});
