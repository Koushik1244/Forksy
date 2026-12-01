"use client";

import Link from "next/link";
import { useEffect, useState } from "react";

import { AppShell } from "@/components/app-shell";
import { apiRequest, apiRequestWithCsrf, getErrorMessage, reportReasons, type ModerationReportPage } from "@/lib/api";

const dateFormat = new Intl.DateTimeFormat(undefined, { dateStyle: "medium", timeStyle: "short" });

export function ModerationQueue() {
  const [page, setPage] = useState(0);
  const [revision, setRevision] = useState(0);
  const [reports, setReports] = useState<ModerationReportPage | null>(null);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [actionError, setActionError] = useState<string | null>(null);
  const [archiveId, setArchiveId] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    const controller = new AbortController();
    async function load() {
      setLoadError(null);
      setReports(null);
      try {
        const response = await apiRequest("/api/v1/moderation/reports?page=" + page, {
          signal: controller.signal,
        });
        const result = (await response.json()) as ModerationReportPage;
        if (!controller.signal.aborted) setReports(result);
      } catch (requestError) {
        if (!controller.signal.aborted) setLoadError(getErrorMessage(requestError));
      }
    }
    void load();
    return () => controller.abort();
  }, [page, revision]);

  async function resolve(reportId: string, outcome: "archive" | "dismiss") {
    setBusy(true);
    setActionError(null);
    try {
      await apiRequestWithCsrf("/api/v1/moderation/reports/" + reportId + "/resolve", {
        method: "POST",
        body: JSON.stringify({ outcome }),
      });
      setArchiveId(null);
      setRevision((current) => current + 1);
    } catch (requestError) {
      setActionError(getErrorMessage(requestError));
    } finally {
      setBusy(false);
    }
  }

  return (
    <AppShell active="account" breadcrumb="Moderation / Reports">
      <section className="owned-conversations" aria-labelledby="moderation-heading">
        <h1 className="page-title" id="moderation-heading">Moderation queue</h1>
        {actionError && <p className="form-error" role="alert">{actionError}</p>}
        {loadError ? (
          <div className="page-state" role="alert">
            <p>{loadError}</p>
            <button className="button button-outline" type="button" onClick={() => setRevision((current) => current + 1)}>
              Try again
            </button>
          </div>
        ) : !reports ? (
          <p className="status-message" role="status">Loading reports…</p>
        ) : (
          <>
            {reports.items.length ? (
              <ul className="owned-records">
                {reports.items.map((report) => (
                  <li className="moderation-report" key={report.id}>
                    <h2><Link className="text-link" href={"/conversations/" + report.conversationId}>{report.title}</Link></h2>
                    <p className="owned-record-date">
                      {reportReasons[report.reason]} · <time dateTime={report.createdAt}>{dateFormat.format(new Date(report.createdAt))}</time>
                    </p>
                    {report.notes && <p className="report-notes">{report.notes}</p>}
                    {archiveId === report.id ? (
                      <>
                        <p>Archive this conversation? Readers will lose access to its link.</p>
                        <div className="reading-actions">
                          <button className="button button-primary" type="button" disabled={busy} onClick={() => resolve(report.id, "archive")}>Confirm archive</button>
                          <button className="button button-outline" type="button" disabled={busy} onClick={() => setArchiveId(null)}>Cancel</button>
                        </div>
                      </>
                    ) : (
                      <div className="reading-actions">
                        <button className="button button-outline" type="button" disabled={busy} onClick={() => setArchiveId(report.id)}>Archive conversation</button>
                        <button className="button button-outline" type="button" disabled={busy} onClick={() => resolve(report.id, "dismiss")}>Dismiss report</button>
                      </div>
                    )}
                  </li>
                ))}
              </ul>
            ) : (
              <p className="status-message" role="status">There are no open reports on this page.</p>
            )}
            {(page > 0 || reports.hasNext) && (
              <nav className="explore-pagination" aria-label="Report pages">
                <button className="button button-outline" type="button" disabled={page === 0 || busy} onClick={() => setPage(page - 1)}>Previous</button>
                <span>Page {page + 1}</span>
                <button className="button button-outline" type="button" disabled={!reports.hasNext || busy} onClick={() => setPage(page + 1)}>Next</button>
              </nav>
            )}
          </>
        )}
      </section>
    </AppShell>
  );
}
