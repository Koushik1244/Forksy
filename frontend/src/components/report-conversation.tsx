"use client";

import { useState, type FormEvent } from "react";

import { apiRequestWithCsrf, getErrorMessage, reportReasons } from "@/lib/api";

export function ReportConversation({ conversationId }: { conversationId: string }) {
  const [sent, setSent] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const fields = new FormData(event.currentTarget);
    setBusy(true);
    setError(null);
    try {
      await apiRequestWithCsrf("/api/v1/conversations/" + conversationId + "/reports", {
        method: "POST",
        body: JSON.stringify({ reason: fields.get("reason"), notes: fields.get("notes") }),
      });
      setSent(true);
    } catch (requestError) {
      setError(getErrorMessage(requestError));
    } finally {
      setBusy(false);
    }
  }

  return (
    <details className="content-report">
      <summary>Report this conversation</summary>
      {sent ? (
        <p role="status">Report submitted for review.</p>
      ) : (
        <form className="report-form" method="post" onSubmit={submit}>
          <label className="form-field">
            <span>Reason</span>
            <select name="reason" defaultValue="" required>
              <option value="" disabled>Select a reason</option>
              {Object.entries(reportReasons).map(([value, label]) => (
                <option key={value} value={value}>{label}</option>
              ))}
            </select>
          </label>
          <label className="form-field">
            <span>Details (optional)</span>
            <textarea name="notes" maxLength={1000} rows={3} />
          </label>
          {error && <p className="form-error" role="alert">{error}</p>}
          <button className="button button-outline" type="submit" disabled={busy}>
            {busy ? "Sending…" : "Submit report"}
          </button>
        </form>
      )}
    </details>
  );
}
