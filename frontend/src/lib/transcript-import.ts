import type { ConversationMessage } from "./api";

type ImportedMessage = Pick<ConversationMessage, "role" | "content" | "contentFormat" | "authoredAt">;

export interface ImportedTranscript {
  title: string;
  description: string;
  sourceProvider: string;
  sourceModel: string;
  category: string;
  tags: string[];
  messages: ImportedMessage[];
}

export const maxTranscriptBytes = 8 * 1024 * 1024;

const timestampPattern = /^(\d{4})-(\d{2})-(\d{2})T\d{2}:\d{2}(?::\d{2}(?:\.\d{1,6})?)?(?:Z|[+-](?:0\d|1[0-7]):[0-5]\d|[+-]18:00)$/;

function isTimestamp(value: string) {
  const match = timestampPattern.exec(value);
  if (!match || Number.isNaN(Date.parse(value))) return false;
  const [year, month, day] = match.slice(1).map(Number);
  const date = new Date(0);
  date.setUTCFullYear(year, month - 1, day);
  return date.getUTCFullYear() === year && date.getUTCMonth() === month - 1
    && date.getUTCDate() === day && !value.includes("T24:");
}

function asObject(value: unknown, label: string): Record<string, unknown> {
  if (value === null || typeof value !== "object" || Array.isArray(value)) {
    throw new Error(label + " must be a JSON object.");
  }
  return value as Record<string, unknown>;
}

function optionalText(value: unknown, label: string, limit: number) {
  if (value == null) return "";
  if (typeof value !== "string" || value.length > limit) {
    throw new Error(label + " must be text of up to " + limit + " characters.");
  }
  return value;
}

function parseMessage(value: unknown, index: number): ImportedMessage {
  const label = "Message " + (index + 1);
  const message = asObject(value, label);
  const { role, content } = message;
  if (role !== "system" && role !== "user" && role !== "assistant" && role !== "tool") {
    throw new Error(label + " must have a system, user, assistant, or tool role.");
  }
  if (typeof content !== "string" || content.length === 0 || content.length > 100000) {
    throw new Error(label + " must have between 1 and 100,000 characters of content.");
  }
  const contentFormat = message.contentFormat ?? "text/markdown";
  if (contentFormat !== "text/markdown" && contentFormat !== "text/plain") {
    throw new Error(label + " content format must be text/markdown or text/plain.");
  }
  const authoredAt = message.authoredAt ?? null;
  if (authoredAt !== null && (typeof authoredAt !== "string" || !isTimestamp(authoredAt))) {
    throw new Error(label + " needs an ISO timestamp with a time zone and at most six fractional digits.");
  }
  return { role, content, contentFormat, authoredAt };
}

export function parseTranscriptImport(text: string): ImportedTranscript {
  let input: unknown;
  try {
    input = JSON.parse(text.replace(/^\uFEFF/, ""));
  } catch {
    throw new Error("Choose a valid Forksy transcript JSON file.");
  }
  const record = asObject(input, "The transcript");
  const title = optionalText(record.title, "Title", 200);
  if (!title.trim()) throw new Error("The transcript needs a title.");
  const tags: unknown = record.tags ?? [];
  if (!Array.isArray(tags) || tags.length > 10 || !tags.every(
    (tag): tag is string => typeof tag === "string" && Boolean(tag.trim()) && tag.length <= 40,
  )) {
    throw new Error("Use up to 10 non-empty tags, each up to 40 characters.");
  }
  if (!Array.isArray(record.messages) || record.messages.length === 0 || record.messages.length > 1000) {
    throw new Error("The transcript must contain between 1 and 1,000 messages.");
  }

  return {
    title,
    description: optionalText(record.description, "Description", 2000),
    sourceProvider: optionalText(record.sourceProvider, "Provider", 80),
    sourceModel: optionalText(record.sourceModel, "Model", 120),
    category: optionalText(record.category, "Category", 80),
    tags,
    messages: record.messages.map(parseMessage),
  };
}
