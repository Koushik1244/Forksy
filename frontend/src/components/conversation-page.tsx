"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import ReactMarkdown from "react-markdown";

import { AppShell } from "@/components/app-shell";
import { ReportConversation } from "@/components/report-conversation";
import { ApiError, apiRequest, apiRequestWithCsrf, getErrorMessage } from "@/lib/api";
import type { Account, Conversation } from "@/lib/api";

interface ConversationPageProps {
  conversationId: string;
}

function formatDate(value: string | null) {
  if (!value) {
    return "Not recorded";
  }

  const date = new Date(value);
  return Number.isNaN(date.getTime())
    ? "Not recorded"
    : new Intl.DateTimeFormat(undefined, {
        dateStyle: "medium",
        timeStyle: "short",
      }).format(date);
}

export function ConversationPage({ conversationId }: ConversationPageProps) {
  const router = useRouter();
  const [conversation, setConversation] = useState<Conversation | null>(null);
  const [account, setAccount] = useState<Account | null>(null);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [isPublishing, setIsPublishing] = useState(false);
  const [publishError, setPublishError] = useState<string | null>(null);
  const [showUnpublishConfirmation, setShowUnpublishConfirmation] = useState(false);
  const [isUnpublishing, setIsUnpublishing] = useState(false);
  const [unpublishError, setUnpublishError] = useState<string | null>(null);
  const [isForking, setIsForking] = useState(false);
  const [forkError, setForkError] = useState<string | null>(null);

  useEffect(() => {
    let active = true;

    async function loadConversation() {
      setIsLoading(true);
      setError(null);
      try {
        const response = await apiRequest(
          `/api/v1/conversations/${encodeURIComponent(conversationId)}`,
        );
        const loadedConversation = (await response.json()) as Conversation;
        let currentAccount: Account | null = null;
        try {
          const accountResponse = await apiRequest("/api/v1/auth/me");
          currentAccount = (await accountResponse.json()) as Account;
        } catch (accountError) {
          if (
            !(accountError instanceof ApiError && accountError.status === 401)
          ) {
            throw accountError;
          }
        }

        if (active) {
          setConversation(loadedConversation);
          setAccount(currentAccount);
        }
      } catch (requestError) {
        if (active) {
          setError(
            requestError instanceof ApiError && requestError.status === 404
              ? "This conversation is unavailable or you do not have permission to view it."
              : getErrorMessage(requestError),
          );
        }
      } finally {
        if (active) {
          setIsLoading(false);
        }
      }
    }

    void loadConversation();
    return () => {
      active = false;
    };
  }, [conversationId]);

  async function publishConversation() {
    setPublishError(null);
    setIsPublishing(true);
    try {
      const response = await apiRequestWithCsrf(
        `/api/v1/conversations/${encodeURIComponent(conversationId)}/publish`,
        { method: "POST" },
      );
      const updatedConversation = (await response.json()) as Conversation;
      setConversation(updatedConversation);
    } catch (requestError) {
      setPublishError(getErrorMessage(requestError));
    } finally {
      setIsPublishing(false);
    }
  }

  async function forkConversation() {
    setForkError(null);
    setIsForking(true);
    try {
      const response = await apiRequestWithCsrf(
        `/api/v1/conversations/${encodeURIComponent(conversationId)}/fork`,
        { method: "POST" },
      );
      const fork = (await response.json()) as Conversation;
      router.push(`/conversations/${fork.id}`);
    } catch (requestError) {
      setForkError(getErrorMessage(requestError));
      setIsForking(false);
    }
  }

  async function unpublishConversation() {
    setUnpublishError(null);
    setIsUnpublishing(true);
    try {
      const response = await apiRequestWithCsrf(
        `/api/v1/conversations/${encodeURIComponent(conversationId)}/unpublish`,
        { method: "POST" },
      );
      setConversation((await response.json()) as Conversation);
      setShowUnpublishConfirmation(false);
    } catch (requestError) {
      setUnpublishError(getErrorMessage(requestError));
    } finally {
      setIsUnpublishing(false);
    }
  }

  const isOwner =
    conversation !== null && account?.id === conversation.ownerId;
  const canPublish =
    isOwner &&
    conversation.status === "draft" &&
    conversation.messages.length > 0;
  const canFork =
    conversation?.status === "published" &&
    conversation.visibility !== "private";
  const canUnpublish = isOwner && conversation.status === "published";

  return (
    <AppShell
      active="home"
      breadcrumb="Conversations / Record"
      actions={
        canPublish ? (
          <button
            className="button button-primary"
            disabled={isPublishing}
            onClick={publishConversation}
            type="button"
          >
            {isPublishing ? "Publishing…" : "Publish conversation"}
          </button>
        ) : undefined
      }
    >
      {isLoading ? (
        <p className="status-message" role="status">
          Loading conversation…
        </p>
      ) : error ? (
        <section className="page-state" role="alert">
          <h1 className="page-title">Conversation not available</h1>
          <p>{error}</p>
          <Link className="text-link" href="/">
            Return to Forksy
          </Link>
        </section>
      ) : conversation ? (
        <article className="conversation-reading">
          <header className="reading-header">
            <div className="reading-heading">
              <span className={`status-tag status-${conversation.status}`}>
                {conversation.status}
              </span>
              <h1 className="page-title">{conversation.title}</h1>
              {conversation.description && (
                <p className="reading-description">{conversation.description}</p>
              )}
              <p className="reading-byline">
                By <strong>{conversation.ownerDisplayName}</strong>
                <span aria-hidden="true"> · </span>
                Updated {formatDate(conversation.updatedAt)}
              </p>
              {conversation.parentConversationId && (
                <p className="reading-lineage">
                  Forked from{" "}
                  <Link
                    className="text-link"
                    href={`/conversations/${encodeURIComponent(conversation.parentConversationId)}`}
                  >
                    its parent conversation
                  </Link>
                </p>
              )}
            </div>
            <div className="reading-actions">
              {canUnpublish && (
                <button
                  className="button button-outline"
                  disabled={showUnpublishConfirmation}
                  onClick={() => setShowUnpublishConfirmation(true)}
                  type="button"
                >
                  Unpublish
                </button>
              )}
              {isOwner && conversation.status === "draft" && (
                <Link
                  className="button button-outline"
                  href={`/conversations/${encodeURIComponent(conversation.id)}/edit`}
                >
                  Edit draft
                </Link>
              )}
              {canFork &&
                (account ? (
                  <button
                    className="button button-outline"
                    disabled={isForking}
                    onClick={forkConversation}
                    type="button"
                  >
                    {isForking ? "Creating fork…" : "Fork conversation"}
                  </button>
                ) : (
                  <Link
                    className="button button-outline"
                    href={`/login?next=${encodeURIComponent(`/conversations/${conversation.id}`)}`}
                  >
                    Sign in to fork
                  </Link>
                ))}
            </div>
          </header>

          {canUnpublish && showUnpublishConfirmation && (
            <section className="unpublish-confirmation" aria-labelledby="unpublish-heading">
              <h2 id="unpublish-heading">Return this conversation to a draft?</h2>
              <p>The shared link will stop working for readers. Existing forks keep their copies.</p>
              <div className="reading-actions">
                <button className="button button-primary" type="button" disabled={isUnpublishing} onClick={unpublishConversation}>
                  {isUnpublishing ? "Unpublishing…" : "Return to draft"}
                </button>
                <button
                  className="button button-outline"
                  disabled={isUnpublishing}
                  onClick={() => {
                    setShowUnpublishConfirmation(false);
                    setUnpublishError(null);
                  }}
                  type="button"
                >
                  Cancel
                </button>
              </div>
              {unpublishError && <p className="form-error" role="alert">{unpublishError}</p>}
            </section>
          )}

          {forkError && (
            <p className="form-error publish-error" role="alert">
              {forkError}
            </p>
          )}
          {publishError && (
            <p className="form-error publish-error" role="alert">
              {publishError}
            </p>
          )}

          <div className="reading-layout">
            <section
              aria-label="Conversation transcript"
              className="reading-transcript"
            >
              <div className="section-heading transcript-heading">
                <div>
                  <h2>Transcript</h2>
                  <p>{conversation.messages.length} ordered messages</p>
                </div>
              </div>
              {conversation.messages.map((message, index) => (
                <section className="reading-message" key={message.id}>
                  <div className="reading-index">
                    <span className={`role-label role-${message.role}`}>
                      {message.role}
                    </span>
                    <time dateTime={message.authoredAt ?? message.createdAt}>
                      {message.authoredAt
                        ? formatDate(message.authoredAt)
                        : `Entry ${String(index + 1).padStart(2, "0")}`}
                    </time>
                  </div>
                  <div className="message-content">
                    {message.contentFormat === "text/markdown" ? (
                      <ReactMarkdown
                        components={{
                          a: ({ children, href }) => (
                            <a href={href} rel="noreferrer" target="_blank">
                              {children}
                            </a>
                          ),
                          code: ({ children, className }) => (
                            <code className={className}>{children}</code>
                          ),
                        }}
                      >
                        {message.content}
                      </ReactMarkdown>
                    ) : (
                      <p className="plain-message">{message.content}</p>
                    )}
                  </div>
                </section>
              ))}
            </section>
            <aside className="reading-record">
              <h2>Catalogue record</h2>
              <dl>
                <div>
                  <dt>Provider</dt>
                  <dd>{conversation.sourceProvider || "Not specified"}</dd>
                </div>
                <div>
                  <dt>Model</dt>
                  <dd>{conversation.sourceModel || "Not specified"}</dd>
                </div>
                <div>
                  <dt>Visibility</dt>
                  <dd>{conversation.visibility}</dd>
                </div>
                <div>
                  <dt>Published</dt>
                  <dd>{formatDate(conversation.publishedAt)}</dd>
                </div>
                <div>
                  <dt>Created</dt>
                  <dd>{formatDate(conversation.createdAt)}</dd>
                </div>
              </dl>
              {account && canFork && <ReportConversation key={conversationId} conversationId={conversationId} />}
            </aside>
          </div>
        </article>
      ) : null}
    </AppShell>
  );
}
