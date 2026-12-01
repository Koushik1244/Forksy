"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useEffect, useState, type FormEvent } from "react";

import { AppShell } from "@/components/app-shell";
import { apiRequest, apiRequestWithCsrf, getErrorMessage } from "@/lib/api";

interface AuthFormProps {
  mode: "login" | "register";
}

export function AuthForm({ mode }: AuthFormProps) {
  const router = useRouter();
  const [email, setEmail] = useState("");
  const [displayName, setDisplayName] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [emailEnabled, setEmailEnabled] = useState(false);
  const [awaitingVerification, setAwaitingVerification] = useState(false);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const isRegister = mode === "register";

  useEffect(() => {
    if (isRegister) return;
    const controller = new AbortController();
    void apiRequest("/api/v1/auth/email-options", { signal: controller.signal })
      .then((response) => response.json())
      .then((options: { enabled: boolean }) => setEmailEnabled(options.enabled))
      .catch(() => {});
    return () => controller.abort();
  }, [isRegister]);

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError(null);
    setIsSubmitting(true);

    try {
      if (isRegister) {
        const registration = await apiRequestWithCsrf("/api/v1/auth/register", {
          method: "POST",
          body: JSON.stringify({ email, displayName, password }),
        });
        if (registration.status === 202) {
          setAwaitingVerification(true);
          setIsSubmitting(false);
          return;
        }
      }

      await apiRequestWithCsrf("/api/v1/auth/login", {
        method: "POST",
        body: JSON.stringify({ email, password }),
      });
      const requestedNext = new URLSearchParams(window.location.search).get(
        "next",
      );
      const returnPath =
        requestedNext?.startsWith("/") &&
        !requestedNext.startsWith("//") &&
        !requestedNext.startsWith("/\\")
          ? requestedNext
          : "/conversations/new";
      router.push(returnPath);
    } catch (requestError) {
      setError(getErrorMessage(requestError));
      setIsSubmitting(false);
    }
  }

  if (awaitingVerification) {
    return (
      <AppShell active="account" breadcrumb="Account / Verify email">
        <section className="page-state">
          <h1 className="page-title">Check your inbox</h1>
          <p role="status">If your address is eligible, you’ll receive an email with a verification link.</p>
          <p><Link className="text-link" href="/verify-email/request">Request a new verification email</Link></p>
          <p><Link className="text-link" href="/login">Return to sign in</Link></p>
        </section>
      </AppShell>
    );
  }

  return (
    <AppShell
      active="account"
      breadcrumb={`Account / ${isRegister ? "Create account" : "Sign in"}`}
    >
      <section className="auth-layout">
        <div className="auth-copy">
          <h1 className="page-title">
            {isRegister ? "Create your account" : "Sign in to Forksy"}
          </h1>
          <p>
            {isRegister
              ? "Save a conversation as a draft, then decide when it is ready to publish."
              : "Continue organizing and sharing your conversations."}
          </p>
          <p className="auth-note">
            Your password is stored as a secure hash. Forksy does not send it to
            an external identity provider.
          </p>
        </div>
        <form className="auth-form" onSubmit={handleSubmit}>
          {isRegister && (
            <label className="form-field">
              <span>Display name</span>
              <input
                autoComplete="name"
                maxLength={80}
                onChange={(event) => setDisplayName(event.target.value)}
                required
                value={displayName}
              />
            </label>
          )}
          <label className="form-field">
            <span>Email address</span>
            <input
              autoComplete="email"
              maxLength={254}
              onChange={(event) => setEmail(event.target.value)}
              required
              type="email"
              value={email}
            />
          </label>
          <label className="form-field">
            <span>Password</span>
            <input
              autoComplete={isRegister ? "new-password" : "current-password"}
              maxLength={128}
              minLength={isRegister ? 12 : undefined}
              onChange={(event) => setPassword(event.target.value)}
              required
              type="password"
              value={password}
            />
            {isRegister && (
              <span className="field-hint">
                Use at least 12 characters.
              </span>
            )}
          </label>
          {error && (
            <p className="form-error" role="alert">
              {error}
            </p>
          )}
          <button
            className="button button-primary form-submit"
            disabled={isSubmitting}
            type="submit"
          >
            {isSubmitting
              ? "Please wait…"
              : isRegister
                ? "Create account"
                : "Sign in"}
          </button>
          <p className="form-switch">
            {isRegister ? "Already have an account?" : "New to Forksy?"}{" "}
            <Link href={isRegister ? "/login" : "/register"}>
              {isRegister ? "Sign in" : "Create an account"}
            </Link>
          </p>
          {!isRegister && emailEnabled && (
            <div className="account-email-links">
              <Link className="text-link" href="/forgot-password">Forgot password?</Link>
              <Link className="text-link" href="/verify-email/request">Resend verification email</Link>
            </div>
          )}
        </form>
      </section>
    </AppShell>
  );
}
