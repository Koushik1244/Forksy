"use client";

import Link from "next/link";
import { useEffect, useState } from "react";

import { ApiError, apiRequest, apiRequestWithCsrf } from "@/lib/api";
import type { Account } from "@/lib/api";

interface AccountNavProps {
  onSignedOut: () => void;
}

export function AccountNav({ onSignedOut }: AccountNavProps) {
  const [account, setAccount] = useState<Account | null>(null);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [isSigningOut, setIsSigningOut] = useState(false);

  useEffect(() => {
    let active = true;

    async function loadAccount() {
      try {
        const response = await apiRequest("/api/v1/auth/me");
        const currentAccount = (await response.json()) as Account;
        if (active) {
          setAccount(currentAccount);
        }
      } catch (requestError) {
        if (!(requestError instanceof ApiError && requestError.status === 401) && active) {
          setError("Account details could not be loaded.");
        }
      } finally {
        if (active) {
          setIsLoading(false);
        }
      }
    }

    void loadAccount();
    return () => {
      active = false;
    };
  }, []);

  async function signOut() {
    setError(null);
    setIsSigningOut(true);

    try {
      await apiRequestWithCsrf("/api/v1/auth/logout", { method: "POST" });
    } catch (requestError) {
      if (!(requestError instanceof ApiError && requestError.status === 401)) {
        setError("Could not sign out. Please try again.");
        setIsSigningOut(false);
        return;
      }
    }

    setAccount(null);
    onSignedOut();
  }

  if (isLoading) {
    return <p className="sidebar-status">Checking account…</p>;
  }

  if (account) {
    return (
      <div className="sidebar-account">
        <span className="sidebar-label">Signed in as</span>
        <span className="account-identity">
          <span className="account-name">{account.displayName}</span>
          <span className="account-email" title={account.email}>{account.email}</span>
        </span>
        {account.moderator && <Link href="/moderation">Moderation</Link>}
        <button
          className="sidebar-action"
          disabled={isSigningOut}
          onClick={signOut}
          type="button"
        >
          {isSigningOut ? "Signing out…" : "Sign out"}
        </button>
        {error && (
          <span className="sidebar-error" role="alert">
            {error}
          </span>
        )}
      </div>
    );
  }

  return (
    <div className="sidebar-account">
      <span className="sidebar-label">Your account</span>
      <Link href="/login">Sign in</Link>
      <Link href="/register">Create account</Link>
      {error && (
        <span className="sidebar-error" role="alert">
          {error}
        </span>
      )}
    </div>
  );
}
