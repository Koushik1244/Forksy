"use client";

import Link from "next/link";
import { GitFork } from "lucide-react";
import { useState, type ReactNode } from "react";

import { AccountNav } from "@/components/account-nav";

type AppSection = "home" | "explore" | "mine" | "new" | "account";

interface AppShellProps {
  active?: AppSection;
  breadcrumb?: string;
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
    <div className={active === "home" ? "app-shell is-home" : "app-shell"}>
      <a className="skip-link" href="#main-content">Skip to content</a>
      <aside className="site-nav" aria-label="Forksy">
        <div className="site-nav-inner">
          <Link className="brand" href="/">
            <span className="brand-mark" aria-hidden="true">
              <GitFork size={18} strokeWidth={2.3} />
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
              aria-label="New conversation"
              className={active === "new" ? "nav-link is-active" : "nav-link"}
              href="/conversations/new"
            >
              <span className="nav-new-full">New conversation</span>
              <span className="nav-new-short">New</span>
            </Link>
          </nav>
          <AccountNav onSignedOut={returnHomeAfterSignOut} />
        </div>
      </aside>
      <div className="app-content">
        {hasSignedOut ? (
          <main className="page-content" id="main-content" tabIndex={-1}>
            <p className="status-message" role="status">Signed out. Returning home…</p>
          </main>
        ) : (
          <>
            {(breadcrumb || actions) && (
              <header className="app-header">
                {breadcrumb && <p className="breadcrumb">{breadcrumb}</p>}
                {actions && <div className="header-actions">{actions}</div>}
              </header>
            )}
            <main className="page-content" id="main-content" tabIndex={-1}>{children}</main>
          </>
        )}
      </div>
    </div>
  );
}
