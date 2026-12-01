"use client";

import Link from "next/link";
import { useState, type ReactNode } from "react";

import { AccountNav } from "@/components/account-nav";

type AppSection = "home" | "explore" | "mine" | "new" | "account";

interface AppShellProps {
  active?: AppSection;
  breadcrumb: string;
  actions?: ReactNode;
  children: ReactNode;
}

export function AppShell({
  active,
  breadcrumb,
  actions,
  children,
}: AppShellProps) {
  const [hasSignedOut, setHasSignedOut] = useState(false);

  function returnHomeAfterSignOut() {
    setHasSignedOut(true);
    window.location.replace("/");
  }

  return (
    <div className="app-shell">
      <a className="skip-link" href="#main-content">Skip to content</a>
      <aside className="app-sidebar">
        <Link className="brand" href="/">
          <span className="brand-mark" aria-hidden="true">
            F
          </span>
          <span>Forksy</span>
        </Link>
        <nav className="primary-nav" aria-label="Main navigation">
          <Link
            aria-current={active === "home" ? "page" : undefined}
            className={active === "home" ? "nav-link is-active" : "nav-link"}
            href="/"
          >
            Home
          </Link>
          <Link
            aria-current={active === "explore" ? "page" : undefined}
            className={active === "explore" ? "nav-link is-active" : "nav-link"}
            href="/explore"
          >
            Explore
          </Link>
          <Link
            aria-current={active === "mine" ? "page" : undefined}
            className={active === "mine" ? "nav-link is-active" : "nav-link"}
            href="/conversations/mine"
          >
            My conversations
          </Link>
          <Link
            aria-current={active === "new" ? "page" : undefined}
            className={active === "new" ? "nav-link is-active" : "nav-link"}
            href="/conversations/new"
          >
            New conversation
          </Link>
        </nav>
        <AccountNav onSignedOut={returnHomeAfterSignOut} />
      </aside>
      <div className="app-content">
        {hasSignedOut ? (
          <main className="page-content" id="main-content" tabIndex={-1}>
            <p className="status-message" role="status">Signed out. Returning home…</p>
          </main>
        ) : (
          <>
            <header className="app-header">
              <p className="breadcrumb">{breadcrumb}</p>
              <div className="header-actions">{actions}</div>
            </header>
            <main className="page-content" id="main-content" tabIndex={-1}>{children}</main>
          </>
        )}
      </div>
    </div>
  );
}
