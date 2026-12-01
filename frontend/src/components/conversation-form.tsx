"use client";

import { useRouter } from "next/navigation";
import { useEffect, useRef, useState, type FormEvent } from "react";
import { Plus, X } from "lucide-react";

import { AppShell } from "@/components/app-shell";
import { ApiError, apiRequest, apiRequestWithCsrf, getErrorMessage } from "@/lib/api";
import type { Account, Conversation } from "@/lib/api";
import { maxTranscriptBytes, parseTranscriptImport, type ImportedTranscript } from "@/lib/transcript-import";

type MessageRole = "system" | "user" | "assistant" | "tool";
type ContentFormat = "text/plain" | "text/markdown";
type Visibility = "private" | "unlisted" | "public";

interface MessageDraft {
  id: number;
  role: MessageRole;
  content: string;
  contentFormat: ContentFormat;
  authoredAt: string | null;
  editedAuthoredAt?: string;
}

interface ConversationFormProps {
  conversationId?: string;
}

function toLocalDateTime(value: string | null) {
  if (!value) {
    return "";
  }

  const date = new Date(value);
  return Number.isNaN(date.getTime())
    ? ""
    : new Date(date.getTime() - date.getTimezoneOffset() * 60_000)
        .toISOString()
        .slice(0, 16);
}

export function ConversationForm({ conversationId }: ConversationFormProps) {
  const router = useRouter();
  const nextId = useRef(2);
  const isEditing = Boolean(conversationId);
  const [isCheckingSession, setIsCheckingSession] = useState(true);
  const [sessionError, setSessionError] = useState<string | null>(null);
  const [title, setTitle] = useState("");
  const [description, setDescription] = useState("");
  const [category, setCategory] = useState("");
  const [tagsText, setTagsText] = useState("");
  const [originalTags, setOriginalTags] = useState<string[] | null>(null);
  const [sourceProvider, setSourceProvider] = useState("");
  const [sourceModel, setSourceModel] = useState("");
  const [visibility, setVisibility] = useState<Visibility>("private");
  const [messages, setMessages] = useState<MessageDraft[]>([
    {
      id: 1,
      role: "user",
      content: "",
      contentFormat: "text/markdown",
      authoredAt: null,
    },
  ]);
  const [error, setError] = useState<string | null>(null);
  const [isSaving, setIsSaving] = useState(false);
  const [isReadingImport, setIsReadingImport] = useState(false);
  const [importError, setImportError] = useState<string | null>(null);
  const [importStatus, setImportStatus] = useState<string | null>(null);
  const [pendingImport, setPendingImport] = useState<ImportedTranscript | null>(null);

  useEffect(() => {
    let active = true;

    async function checkSession() {
      setIsCheckingSession(true);
      setSessionError(null);
      try {
        const accountResponse = await apiRequest("/api/v1/auth/me");
        const account = (await accountResponse.json()) as Account;
        if (conversationId) {
          const conversationResponse = await apiRequest(
            `/api/v1/conversations/${encodeURIComponent(conversationId)}`,
          );
          const conversation =
            (await conversationResponse.json()) as Conversation;
          if (
            conversation.ownerId !== account.id ||
            conversation.status !== "draft"
          ) {
            throw new Error("Only your own unpublished drafts can be edited.");
          }
          if (active) {
            setTitle(conversation.title);
            setDescription(conversation.description ?? "");
            setCategory(conversation.category ?? "");
            setTagsText(conversation.tags.join(", "));
            setOriginalTags(conversation.tags);
            setSourceProvider(conversation.sourceProvider ?? "");
            setSourceModel(conversation.sourceModel ?? "");
            setVisibility(conversation.visibility);
            setMessages(
              conversation.messages.map((message, index) => ({
                id: index + 1,
                role: message.role,
                content: message.content,
                contentFormat: message.contentFormat,
                authoredAt: message.authoredAt,
              })),
            );
            nextId.current = conversation.messages.length + 1;
          }
        }
        if (active) {
          setIsCheckingSession(false);
        }
      } catch (requestError) {
        if (requestError instanceof ApiError && requestError.status === 401) {
          router.replace("/login");
          return;
        }
        if (active) {
          setSessionError(getErrorMessage(requestError));
          setIsCheckingSession(false);
        }
      }
    }

    void checkSession();
    return () => {
      active = false;
    };
  }, [conversationId, router]);

  function updateMessage(id: number, patch: Partial<MessageDraft>) {
    setMessages((current) =>
      current.map((message) =>
        message.id === id ? { ...message, ...patch } : message,
      ),
    );
  }

  function addMessage() {
    const id = nextId.current;
    nextId.current += 1;
    setMessages((current) => [
      ...current,
      {
        id,
        role: "assistant",
        content: "",
        contentFormat: "text/markdown",
        authoredAt: null,
      },
    ]);
  }

  function removeMessage(id: number) {
    setMessages((current) =>
      current.length > 1 ? current.filter((message) => message.id !== id) : current,
    );
  }

  async function readImport(file: File) {
    setImportError(null);
    setImportStatus(null);
    setPendingImport(null);
    if (file.size > maxTranscriptBytes) {
      setImportError("Choose a JSON file no larger than 8 MiB.");
      return;
    }
    setIsReadingImport(true);
    try {
      setPendingImport(parseTranscriptImport(await file.text()));
    } catch (requestError) {
      setImportError(getErrorMessage(requestError));
    } finally {
      setIsReadingImport(false);
    }
  }

  function loadImport(transcript: ImportedTranscript) {
    setTitle(transcript.title);
    setDescription(transcript.description);
    setCategory(transcript.category);
    setTagsText(transcript.tags.join(", "));
    setOriginalTags(transcript.tags);
    setSourceProvider(transcript.sourceProvider);
    setSourceModel(transcript.sourceModel);
    setVisibility("private");
    const firstId = nextId.current;
    setMessages(transcript.messages.map((message, index) => ({ ...message, id: firstId + index })));
    nextId.current += transcript.messages.length;
    setError(null);
    setPendingImport(null);
    setImportStatus("Transcript loaded. Review the messages before creating your draft.");
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (isReadingImport || pendingImport) return;
    setError(null);
    const tags = originalTags ?? tagsText
      .split(",")
      .map((tag) => tag.trim())
      .filter(Boolean);
    if (tags.length > 10 || tags.some((tag) => tag.length > 40)) {
      setError("Use up to 10 tags, with no tag longer than 40 characters.");
      return;
    }
    setIsSaving(true);

    try {
      const request = {
        title: title.trim(),
        description: description.trim() || null,
        category: category.trim() || null,
        tags,
        visibility,
        sourceProvider: sourceProvider.trim() || null,
        sourceModel: sourceModel.trim() || null,
        messages: messages.map((message) => {
          let authoredAt = message.authoredAt;
          if (message.editedAuthoredAt !== undefined) {
            authoredAt = message.editedAuthoredAt
              ? new Date(message.editedAuthoredAt).toISOString()
              : null;
          }

          return {
            role: message.role,
            content: message.content,
            contentFormat: message.contentFormat,
            authoredAt,
          };
        }),
      };
      const requestPath = conversationId
        ? `/api/v1/conversations/${encodeURIComponent(conversationId)}`
        : "/api/v1/conversations";
      const response = await apiRequestWithCsrf(requestPath, {
        method: conversationId ? "PUT" : "POST",
        body: JSON.stringify(request),
      });
      const conversation = (await response.json()) as Conversation;
      router.push(`/conversations/${conversation.id}`);
    } catch (requestError) {
      setError(getErrorMessage(requestError));
      setIsSaving(false);
    }
  }

  if (isCheckingSession) {
    return (
      <AppShell
        active="new"
        breadcrumb={`Conversations / ${isEditing ? "Edit draft" : "New"}`}
      >
        <p className="status-message" role="status">
          Checking your account…
        </p>
      </AppShell>
    );
  }

  if (sessionError) {
    return (
      <AppShell
        active="new"
        breadcrumb={`Conversations / ${isEditing ? "Edit draft" : "New"}`}
      >
        <p className="form-error" role="alert">
          {sessionError}
        </p>
        {isEditing ? (
          <p className="status-message">
            Return to the conversation and check that it is still an editable
            draft.
          </p>
        ) : (
          <p className="status-message">
            Check that the backend is running, then refresh this page.
          </p>
        )}
      </AppShell>
    );
  }

  return (
    <AppShell
      active="new"
      breadcrumb={`Conversations / ${isEditing ? "Edit draft" : "New"}`}
      actions={
        <button
          className="button button-primary"
          disabled={isSaving || isReadingImport || Boolean(pendingImport)}
          form="conversation-form"
          type="submit"
        >
          {isSaving ? "Saving…" : isEditing ? "Save changes" : "Create draft"}
        </button>
      }
    >
      <div className="workspace-heading">
        <div>
          <h1 className="page-title">
            {isEditing ? "Edit conversation draft" : "New conversation"}
          </h1>
          <p className="page-description">
            {isEditing
              ? "Revise the record and transcript before publishing."
              : "Add the conversation in order. You can publish it from its record."}
          </p>
        </div>
      </div>
      <form
        className="conversation-layout"
        id="conversation-form"
        onSubmit={handleSubmit}
      >
        <section className="transcript-work">
          {!isEditing && (
            <div className="transcript-import">
              <label className="form-field">
                <span>Import transcript JSON</span>
                <input
                  accept=".json,application/json"
                  disabled={isReadingImport || isSaving}
                  onChange={(event) => {
                    const file = event.currentTarget.files?.[0];
                    if (file) void readImport(file);
                    event.currentTarget.value = "";
                  }}
                  type="file"
                />
              </label>
              {isReadingImport && <p role="status">Reading transcript…</p>}
              {importError && <p className="form-error" role="alert">{importError}</p>}
              {importStatus && <p role="status">{importStatus}</p>}
              {pendingImport && (
                <div className="import-preview">
                  <p><strong>{pendingImport.title}</strong> · {pendingImport.messages.length} messages</p>
                  <p>Loading the file replaces the current editor fields.</p>
                  <div className="reading-actions">
                    <button className="button button-outline" type="button" onClick={() => loadImport(pendingImport)}>Load into editor</button>
                    <button className="button button-outline" type="button" onClick={() => setPendingImport(null)}>Discard import</button>
                  </div>
                </div>
              )}
            </div>
          )}
          <label className="form-field title-field">
            <span>Conversation title</span>
            <input
              maxLength={200}
              onChange={(event) => setTitle(event.target.value)}
              placeholder="Give this conversation a clear title"
              required
              value={title}
            />
          </label>
          <label className="form-field description-field">
            <span>Description <span className="optional">(optional)</span></span>
            <textarea
              maxLength={2000}
              onChange={(event) => setDescription(event.target.value)}
              rows={2}
              value={description}
            />
          </label>
          <div className="transcript-section">
            <div className="section-heading">
              <div>
                <h2>Transcript</h2>
                <p>Messages are stored in the order shown.</p>
              </div>
              <span className="index-label">{messages.length} messages</span>
            </div>
            <div className="message-editors">
              {messages.map((message, index) => (
                <article className="message-editor" key={message.id}>
                  <div className="message-index">
                    <span className="message-position">
                      {String(index + 1).padStart(2, "0")}
                    </span>
                    <label className="sr-only" htmlFor={`role-${message.id}`}>
                      Message {index + 1} role
                    </label>
                    <select
                      id={`role-${message.id}`}
                      onChange={(event) =>
                        updateMessage(message.id, {
                          role: event.target.value as MessageRole,
                        })
                      }
                      value={message.role}
                    >
                      <option value="system">System</option>
                      <option value="user">User</option>
                      <option value="assistant">Assistant</option>
                      <option value="tool">Tool</option>
                    </select>
                  </div>
                  <div className="message-inputs">
                    <label className="sr-only" htmlFor={`content-${message.id}`}>
                      Message {index + 1} content
                    </label>
                    <textarea
                      id={`content-${message.id}`}
                      maxLength={100000}
                      onChange={(event) =>
                        updateMessage(message.id, { content: event.target.value })
                      }
                      placeholder={`Write the ${message.role} message…`}
                      required
                      rows={4}
                      value={message.content}
                    />
                    <div className="message-meta-controls">
                      <label>
                        <span className="sr-only">
                          Message {index + 1} content format
                        </span>
                        <select
                          onChange={(event) =>
                            updateMessage(message.id, {
                              contentFormat: event.target.value as ContentFormat,
                            })
                          }
                          value={message.contentFormat}
                        >
                          <option value="text/markdown">Markdown</option>
                          <option value="text/plain">Plain text</option>
                        </select>
                      </label>
                      <label>
                        <span className="sr-only">
                          Message {index + 1} source time
                        </span>
                        <input
                          aria-label={`Message ${index + 1} source time (optional)`}
                          onChange={(event) =>
                            updateMessage(message.id, {
                              editedAuthoredAt: event.target.value,
                            })
                          }
                          type="datetime-local"
                          value={message.editedAuthoredAt ?? toLocalDateTime(message.authoredAt)}
                        />
                      </label>
                      <button
                        aria-label={`Remove message ${index + 1}`}
                        className="icon-button"
                        disabled={messages.length === 1}
                        onClick={() => removeMessage(message.id)}
                        type="button"
                      >
                        <X aria-hidden="true" size={16} />
                      </button>
                    </div>
                  </div>
                </article>
              ))}
            </div>
            <button className="button button-outline add-message" onClick={addMessage} type="button">
              <Plus aria-hidden="true" size={16} />
              Add message
            </button>
          </div>
          {error && (
            <p className="form-error" role="alert">
              {error}
            </p>
          )}
        </section>
        <aside className="record-panel">
          <h2>Conversation details</h2>
          <label className="form-field">
            <span>Provider <span className="optional">(optional)</span></span>
            <input
              maxLength={80}
              onChange={(event) => setSourceProvider(event.target.value)}
              placeholder="Not specified"
              value={sourceProvider}
            />
          </label>
          <label className="form-field">
            <span>Model <span className="optional">(optional)</span></span>
            <input
              maxLength={120}
              onChange={(event) => setSourceModel(event.target.value)}
              placeholder="Not specified"
              value={sourceModel}
            />
          </label>
          <label className="form-field">
            <span>Category <span className="optional">(optional)</span></span>
            <input
              maxLength={80}
              onChange={(event) => setCategory(event.target.value)}
              placeholder="For example, research"
              value={category}
            />
          </label>
          <label className="form-field">
            <span>Tags <span className="optional">(optional)</span></span>
            <input
              maxLength={500}
              onChange={(event) => {
                setOriginalTags(null);
                setTagsText(event.target.value);
              }}
              placeholder="Comma-separated tags"
              value={tagsText}
            />
            <span className="field-hint">Up to 10 tags, 40 characters each.</span>
          </label>
          <label className="form-field">
            <span>Visibility</span>
            <select
              onChange={(event) =>
                setVisibility(event.target.value as Visibility)
              }
              value={visibility}
            >
              <option value="private">Private</option>
              <option value="unlisted">Unlisted</option>
              <option value="public">Public</option>
            </select>
          </label>
          <p className="record-note">
            Drafts stay private. This setting applies when you publish.
          </p>
        </aside>
      </form>
    </AppShell>
  );
}
