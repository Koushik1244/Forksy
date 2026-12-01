const API_BASE_URL =
  process.env.NEXT_PUBLIC_API_BASE_URL ?? "http://localhost:8080";

export class ApiError extends Error {
  constructor(
    message: string,
    readonly status: number,
  ) {
    super(message);
    this.name = "ApiError";
  }
}

export interface Account {
  id: string;
  email: string;
  displayName: string;
  createdAt: string;
  moderator: boolean;
}

export const reportReasons = {
  privacy: "Private information",
  spam: "Spam",
  harassment: "Harassment",
  other: "Other",
} as const;

export interface ModerationReportPage {
  items: {
    id: string;
    conversationId: string;
    title: string;
    reason: keyof typeof reportReasons;
    notes: string | null;
    createdAt: string;
  }[];
  hasNext: boolean;
}

export interface ConversationMessage {
  id: string;
  position: number;
  role: "system" | "user" | "assistant" | "tool";
  content: string;
  contentFormat: "text/plain" | "text/markdown";
  authoredAt: string | null;
  createdAt: string;
}

export interface Conversation {
  id: string;
  ownerId: string;
  ownerDisplayName: string;
  title: string;
  description: string | null;
  status: "draft" | "published" | "archived";
  visibility: "private" | "unlisted" | "public";
  sourceProvider: string | null;
  sourceModel: string | null;
  category: string | null;
  tags: string[];
  messages: ConversationMessage[];
  createdAt: string;
  updatedAt: string;
  publishedAt: string | null;
  parentConversationId: string | null;
}

export interface ConversationCard {
  id: string;
  title: string;
  description: string | null;
  creator: {
    id: string;
    displayName: string;
  };
  sourceProvider: string | null;
  sourceModel: string | null;
  messageCount: number;
  forkCount: number;
  category: string | null;
  tags: string[];
  createdAt: string;
  publishedAt: string;
}

export interface ConversationDiscovery {
  items: ConversationCard[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  facets: {
    categories: string[];
    tags: string[];
  };
}

export type OwnedConversation = Pick<
  Conversation,
  "id" | "title" | "status" | "visibility" | "updatedAt" | "parentConversationId"
>;

export interface OwnedConversationPage {
  items: OwnedConversation[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null;
}

export async function apiRequest(
  path: string,
  options: RequestInit = {},
): Promise<Response> {
  const headers = new Headers(options.headers);
  if (options.body && !headers.has("Content-Type")) {
    headers.set("Content-Type", "application/json");
  }

  const response = await fetch(`${API_BASE_URL}${path}`, {
    ...options,
    credentials: "include",
    headers,
  });

  if (!response.ok) {
    let message = `The request failed with status ${response.status}.`;
    if (
      response.headers
        .get("content-type")
        ?.includes("application/problem+json")
    ) {
      const body: unknown = await response.json();
      if (isRecord(body)) {
        if (typeof body.detail === "string") {
          message = body.detail;
        } else if (typeof body.title === "string") {
          message = body.title;
        }
      }
    }
    throw new ApiError(message, response.status);
  }

  return response;
}

export async function apiRequestWithCsrf(
  path: string,
  options: RequestInit = {},
): Promise<Response> {
  const response = await apiRequest("/api/v1/auth/csrf");
  const body: unknown = await response.json();
  if (
    !isRecord(body) ||
    typeof body.token !== "string" ||
    typeof body.headerName !== "string"
  ) {
    throw new Error("The server returned an invalid CSRF token response.");
  }

  const headers = new Headers(options.headers);
  headers.set(body.headerName, body.token);
  return apiRequest(path, { ...options, headers });
}

export function getErrorMessage(error: unknown): string {
  if (error instanceof Error) {
    return error.message;
  }
  return "An unexpected error occurred. Please try again.";
}
