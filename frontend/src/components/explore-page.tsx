"use client";

import Link from "next/link";
import { useEffect, useState, type FormEvent } from "react";
import { GitFork, MessageSquareText, SlidersHorizontal } from "lucide-react";

import { AppShell } from "@/components/app-shell";
import {
  apiRequest,
  getErrorMessage,
  type ConversationCard,
  type ConversationDiscovery,
} from "@/lib/api";

const PAGE_SIZE = 12;

function publishedDate(value: string) {
  return new Intl.DateTimeFormat("en", { dateStyle: "medium" }).format(
    new Date(value),
  );
}

export function ExplorePage() {
  const [searchInput, setSearchInput] = useState("");
  const [query, setQuery] = useState("");
  const [category, setCategory] = useState("");
  const [selectedTags, setSelectedTags] = useState<string[]>([]);
  const [sort, setSort] = useState<"newest" | "most_forked">("newest");
  const [page, setPage] = useState(0);
  const [filtersOpen, setFiltersOpen] = useState(false);
  const [reloadKey, setReloadKey] = useState(0);
  const [discovery, setDiscovery] = useState<ConversationDiscovery | null>(null);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const controller = new AbortController();
    let active = true;

    async function loadConversations() {
      setIsLoading(true);
      setError(null);
      const parameters = new URLSearchParams({
        page: String(page),
        size: String(PAGE_SIZE),
        sort,
      });
      if (query) {
        parameters.set("q", query);
      }
      if (category) {
        parameters.set("category", category);
      }
      for (const tag of selectedTags) {
        parameters.append("tag", tag);
      }

      try {
        const response = await apiRequest(
          `/api/v1/conversations?${parameters.toString()}`,
          { signal: controller.signal },
        );
        const result = (await response.json()) as ConversationDiscovery;
        if (active) {
          setDiscovery(result);
        }
      } catch (requestError) {
        if (active && !controller.signal.aborted) {
          setDiscovery(null);
          setError(getErrorMessage(requestError));
        }
      } finally {
        if (active) {
          setIsLoading(false);
        }
      }
    }

    void loadConversations();
    return () => {
      active = false;
      controller.abort();
    };
  }, [category, page, query, reloadKey, selectedTags, sort]);

  function applySearch(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setPage(0);
    setQuery(searchInput.trim());
  }

  function toggleTag(tag: string) {
    setPage(0);
    setSelectedTags((current) =>
      current.includes(tag)
        ? current.filter((selected) => selected !== tag)
        : [...current, tag],
    );
  }

  function clearFilters() {
    setSearchInput("");
    setQuery("");
    setCategory("");
    setSelectedTags([]);
    setSort("newest");
    setPage(0);
  }

  const activeFilterCount =
    Number(Boolean(query)) +
    Number(Boolean(category)) +
    selectedTags.length +
    Number(sort !== "newest");
  const popular = sort === "most_forked";

  return (
    <AppShell active="explore" breadcrumb="Conversations / Explore">
      <section className="explore-page" aria-labelledby="explore-title">
        <div className="explore-heading">
          <div>
            <h1 className="page-title" id="explore-title">
              Explore conversations
            </h1>
            <p className="explore-description">
              Search public records, refine by subject, and follow a conversation’s branches.
            </p>
          </div>
        </div>

        <form className="explore-search" onSubmit={applySearch} role="search">
          <label className="sr-only" htmlFor="conversation-search">
            Search conversation titles and descriptions
          </label>
          <input
            id="conversation-search"
            maxLength={200}
            onChange={(event) => setSearchInput(event.target.value)}
            placeholder="Search titles and descriptions"
            type="search"
            value={searchInput}
          />
          <button className="button button-primary" type="submit">
            Search
          </button>
        </form>

        <div className="explore-toolbar">
          <button
            aria-controls="explore-filters"
            aria-expanded={filtersOpen}
            className="button button-outline explore-filter-toggle"
            onClick={() => setFiltersOpen((open) => !open)}
            type="button"
          >
            <SlidersHorizontal aria-hidden="true" size={16} />
            Filters
            {activeFilterCount > 0 && (
              <span className="filter-count">{activeFilterCount}</span>
            )}
          </button>
          <p aria-live="polite" className="explore-result-count">
            {isLoading
              ? "Finding public conversations…"
              : error
                ? "Results unavailable"
                : `${discovery?.totalElements ?? 0} public ${
                    (discovery?.totalElements ?? 0) === 1
                      ? "conversation"
                      : "conversations"
                  }`}
          </p>
          <label className="explore-sort">
            <span>Sort by</span>
            <select
              onChange={(event) => {
                setPage(0);
                setSort(
                  event.target.value === "most_forked"
                    ? "most_forked"
                    : "newest",
                );
              }}
              value={sort}
            >
              <option value="newest">Recently published</option>
              <option value="most_forked">Most forked</option>
            </select>
          </label>
        </div>

        <div className="explore-layout">
          <aside
            aria-label="Conversation filters"
            className={
              filtersOpen
                ? "explore-filters is-open"
                : "explore-filters"
            }
            id="explore-filters"
          >
            <div className="explore-filter-heading">
              <h2>Refine results</h2>
              {activeFilterCount > 0 && (
                <button className="text-link" onClick={clearFilters} type="button">
                  Clear
                </button>
              )}
            </div>
            <label className="explore-field-label" htmlFor="category-filter">
              Category
            </label>
            <select
              id="category-filter"
              onChange={(event) => {
                setPage(0);
                setCategory(event.target.value);
              }}
              value={category}
            >
              <option value="">All categories</option>
              {(discovery?.facets.categories ?? []).map((value) => (
                <option key={value} value={value}>
                  {value}
                </option>
              ))}
            </select>

            <fieldset className="explore-tags">
              <legend>Tags</legend>
              {isLoading && !discovery ? (
                <p className="filter-hint">Loading available tags…</p>
              ) : discovery?.facets.tags.length ? (
                <div className="explore-tag-options">
                  {discovery.facets.tags.map((tag) => (
                    <label className="explore-tag-option" key={tag}>
                      <input
                        checked={selectedTags.includes(tag)}
                        onChange={() => toggleTag(tag)}
                        type="checkbox"
                      />
                      <span>{tag}</span>
                    </label>
                  ))}
                </div>
              ) : (
                <p className="filter-hint">No public tags are available yet.</p>
              )}
            </fieldset>
          </aside>

          <section aria-label="Public conversations" className="explore-results">
            <div className="explore-results-heading">
              <h2>{popular ? "Popular conversations" : "Recently published"}</h2>
              {activeFilterCount > 0 && (
                <button className="text-link explore-clear" onClick={clearFilters} type="button">
                  Clear filters
                </button>
              )}
            </div>

            {error ? (
              <div className="explore-state explore-error" role="alert">
                <h3>Conversations could not be loaded</h3>
                <p>{error}</p>
                <button
                  className="button button-outline"
                  onClick={() => setReloadKey((key) => key + 1)}
                  type="button"
                >
                  Try again
                </button>
              </div>
            ) : isLoading ? (
              <div aria-label="Loading conversations" aria-busy="true" className="explore-record-grid">
                {Array.from({ length: 4 }, (_, index) => (
                  <div className="conversation-skeleton" key={index}>
                    <span />
                    <span />
                    <span />
                    <span />
                  </div>
                ))}
              </div>
            ) : discovery?.items.length ? (
              <>
                <div className="explore-record-grid">
                  {discovery.items.map((conversation) => (
                    <ConversationRecord
                      conversation={conversation}
                      key={conversation.id}
                    />
                  ))}
                </div>
                {discovery.totalPages > 1 && (
                  <nav aria-label="Conversation pages" className="explore-pagination">
                    <button
                      className="button button-outline"
                      disabled={page === 0}
                      onClick={() => setPage((current) => Math.max(0, current - 1))}
                      type="button"
                    >
                      Previous
                    </button>
                    <span>
                      Page {page + 1} of {discovery.totalPages}
                    </span>
                    <button
                      className="button button-outline"
                      disabled={page + 1 >= discovery.totalPages}
                      onClick={() => setPage((current) => current + 1)}
                      type="button"
                    >
                      Next
                    </button>
                  </nav>
                )}
              </>
            ) : (
              <div className="explore-state" role="status">
                <h3>
                  {activeFilterCount > 0
                    ? "No public conversations match these filters"
                    : "No public conversations yet"}
                </h3>
                <p>
                  {activeFilterCount > 0
                    ? "Try a different search or clear some filters."
                    : "Published public conversations will appear here."}
                </p>
                {activeFilterCount > 0 && (
                  <button
                    className="button button-outline"
                    onClick={clearFilters}
                    type="button"
                  >
                    Clear filters
                  </button>
                )}
              </div>
            )}
          </section>
        </div>
      </section>
    </AppShell>
  );
}

function ConversationRecord({
  conversation,
}: {
  conversation: ConversationCard;
}) {
  const source = [conversation.sourceProvider, conversation.sourceModel]
    .filter(Boolean)
    .join(" · ");

  return (
    <article className="conversation-record">
      <p className="record-classification">
        {conversation.category ?? "Uncategorized"}
      </p>
      <h3>
        <Link href={`/conversations/${encodeURIComponent(conversation.id)}`}>
          {conversation.title}
        </Link>
      </h3>
      <p className="record-description">
        {conversation.description || "No description provided."}
      </p>
      {conversation.tags.length > 0 && (
        <ul aria-label="Conversation tags" className="record-tags">
          {conversation.tags.map((tag) => (
            <li key={tag}>{tag}</li>
          ))}
        </ul>
      )}
      <p className="record-creator">
        By {conversation.creator.displayName}
        {source ? ` · ${source}` : " · Source not specified"}
      </p>
      <div className="record-footer">
        <time dateTime={conversation.publishedAt}>
          Published {publishedDate(conversation.publishedAt)}
        </time>
        <div
          aria-label="Conversation statistics"
          className="record-stats"
          role="group"
        >
          <span aria-label={`${conversation.messageCount} messages`}>
            <MessageSquareText aria-hidden="true" size={14} />
            {conversation.messageCount}
          </span>
          <span aria-label={`${conversation.forkCount} forks`}>
            <GitFork aria-hidden="true" size={14} />
            {conversation.forkCount}
          </span>
        </div>
      </div>
    </article>
  );
}
