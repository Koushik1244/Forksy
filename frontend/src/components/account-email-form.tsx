"use client";

import Link from "next/link";
import { useState, type FormEvent } from "react";

import { AppShell } from "@/components/app-shell";
import { apiRequestWithCsrf, getErrorMessage } from "@/lib/api";

const emailActions = {
  verify: {
    heading: "Verify your email",
    description: "Confirm this email address to sign in to Forksy.",
    button: "Verify email",
    endpoint: "/verify-email",
    success: "Your email is verified. You can now sign in.",
  },
  resend: {
    heading: "Resend verification email",
    description: "Enter the email address you used to register.",
    button: "Send verification email",
    endpoint: "/verify-email/request",
    success: "If your address is eligible, you’ll receive a new verification link.",
  },
  forgot: {
    heading: "Reset your password",
    description: "Enter your email address to request a password reset link.",
    button: "Send reset link",
    endpoint: "/password-reset/request",
    success: "If an account exists for that address, you’ll receive a password reset link.",
  },
  reset: {
    heading: "Choose a new password",
    description: "Set a new password for your Forksy account. This signs out your other sessions.",
    button: "Reset password",
    endpoint: "/password-reset",
    success: "Your password was changed. Sign in with the new password.",
  },
} as const;

export function AccountEmailForm({ mode }: { mode: keyof typeof emailActions }) {
  const action = emailActions[mode];
  const requestsEmail = mode === "resend" || mode === "forgot";
  const [submitted, setSubmitted] = useState(false);
  const [sending, setSending] = useState(false);
  const [error, setError] = useState<string | null>(null);

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError(null);
    const fields = new FormData(event.currentTarget);
    const token = new URLSearchParams(window.location.hash.slice(1)).get("token");
    if (!requestsEmail && !token) {
      setError("This link is incomplete. Request a new email.");
      return;
    }
    const password = fields.get("password");
    if (mode === "reset" && password !== fields.get("confirmation")) {
      setError("The passwords do not match.");
      return;
    }

    setSending(true);
    try {
      const body = requestsEmail ? { email: fields.get("email") } : { token, ...(mode === "reset" && { password }) };
      await apiRequestWithCsrf(`/api/v1/auth${action.endpoint}`, {
        method: "POST",
        body: JSON.stringify(body),
      });
      if (!requestsEmail) window.history.replaceState(null, "", window.location.pathname);
      setSubmitted(true);
    } catch (requestError) {
      setError(getErrorMessage(requestError));
    } finally {
      setSending(false);
    }
  }

  return (
    <AppShell active="account" breadcrumb="Account">
      <section className="auth-layout">
        <div className="auth-copy">
          <h1 className="page-title">{action.heading}</h1>
          <p>{action.description}</p>
        </div>
        <div>
          {submitted ? (
            <div className="auth-form" role="status"><p>{action.success}</p></div>
          ) : (
            <form className="auth-form" method="post" onSubmit={submit}>
              {requestsEmail && (
                <label className="form-field">
                  <span>Email address</span>
                  <input name="email" type="email" autoComplete="email" maxLength={254} required />
                </label>
              )}
              {mode === "reset" && (
                <>
                  <label className="form-field">
                    <span>New password</span>
                    <input name="password" type="password" autoComplete="new-password" minLength={12} maxLength={128} required />
                  </label>
                  <label className="form-field">
                    <span>Confirm new password</span>
                    <input name="confirmation" type="password" autoComplete="new-password" minLength={12} maxLength={128} required />
                  </label>
                </>
              )}
              {error && <p className="form-error" role="alert">{error}</p>}
              <button className="button button-primary form-submit" type="submit" disabled={sending}>
                {sending ? "Please wait…" : action.button}
              </button>
            </form>
          )}
          <div className="account-email-links">
            <Link className="text-link" href="/login">Return to sign in</Link>
            {mode === "verify" && !submitted && <Link className="text-link" href="/verify-email/request">Request a new link</Link>}
            {mode === "reset" && !submitted && <Link className="text-link" href="/forgot-password">Request a new link</Link>}
          </div>
        </div>
      </section>
    </AppShell>
  );
}
