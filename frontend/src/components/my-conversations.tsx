"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useEffect, useState } from "react";

import { AppShell } from "@/components/app-shell";
import { ApiError, apiRequest, getErrorMessage, type OwnedConversationPage } from "@/lib/api";

const updatedDate = new Intl.DateTimeFormat(undefined, { dateStyle: "medium" });

export function MyConversations() {
  const router = useRouter();
  const [page, setPage] = useState(0);
  const [retry, setRetry] = useState(0);
  const [result, setResult] = useState<OwnedConversationPage | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const controller = new AbortController();

    async function loadConversations() {
      setError(null);
      setResult(null);
      try {
        const response = await apiRequest(`/api/v1/conversations/mine?page=${page}`, {
          signal: controller.signal,
        });
        const data = (await response.json()) as OwnedConversationPage;
        if (!controller.signal.aborted) setResult(data);
      } catch (requestError) {
        if (controller.signal.aborted) return;
        if (requestError instanceof ApiError && requestError.status === 401) {
          router.replace(`/login?next=${encodeURIComponent("/conversations/mine")}`);
          return;
        }
        setError(getErrorMessage(requestError));
      }
    }

    void loadConversations();
    return () => controller.abort();
  }, [page, retry, router]);

  return (
    <AppShell
      active="mine"
      breadcrumb="Conversations / My conversations"
      actions={<Link className="button button-primary" href="/conversations/new">New conversation</Link>}
    >
      <section className="owned-conversations" aria-labelledby="owned-heading">
        <h1 className="page-title" id="owned-heading">My conversations</h1>
        {error ? (
          <div className="page-state" role="alert">
            <p>{error}</p>
            <button className="button button-outline" type="button" onClick={() => setRetry(retry + 1)}>
              Try again
            </button>
          </div>
        ) : !result ? (
          <p className="status-message" role="status">Loading your conversations…</p>
        ) : (
          <>
            {result.items.length ? (
              <ul className="owned-records">
                {result.items.map((item) => (
                  <li className="owned-record" key={item.id}>
                    <div className="owned-record-main">
                      <Link className="text-link" href={`/conversations/${item.id}`}>{item.title}</Link>
                      <div className="owned-record-status">
                        <span className={`status-tag status-${item.status}`}>{item.status}</span>
                        {item.status === "published" && <span>{item.visibility}</span>}
                        {item.parentConversationId && <span>Fork</span>}
                      </div>
                    </div>
                    <span className="owned-record-date">
                      Updated <time dateTime={item.updatedAt}>{updatedDate.format(new Date(item.updatedAt))}</time>
                    </span>
                  </li>
                ))}
              </ul>
            ) : (
              <div className="page-state">
                <p>{page === 0 ? "Create a draft or fork a conversation to see it here." : "There are no conversations on this page."}</p>
              </div>
            )}
            {(page > 0 || result.totalPages > 1) && (
              <nav className="explore-pagination" aria-label="My conversation pages">
                <button className="button button-outline" type="button" disabled={page === 0} onClick={() => setPage(page - 1)}>
                  Previous
                </button>
                <span>Page {page + 1}</span>
                <button className="button button-outline" type="button" disabled={page + 1 >= result.totalPages} onClick={() => setPage(page + 1)}>
                  Next
                </button>
              </nav>
            )}
          </>
        )}
      </section>
    </AppShell>
  );
}
