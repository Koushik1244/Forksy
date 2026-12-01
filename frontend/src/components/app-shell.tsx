import Link from "next/link";
import type { ReactNode } from "react";

import { AccountNav } from "@/components/account-nav";

type AppSection = "home" | "explore" | "new" | "account";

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
  return (
    <div className="app-shell">
      <aside className="app-sidebar">
        <Link className="brand" href="/" aria-label="Forksy home">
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
            Conversations
          </Link>
          <Link
            aria-current={active === "explore" ? "page" : undefined}
            className={active === "explore" ? "nav-link is-active" : "nav-link"}
            href="/explore"
          >
            Explore
          </Link>
          <Link
            aria-current={active === "new" ? "page" : undefined}
            className={active === "new" ? "nav-link is-active" : "nav-link"}
            href="/conversations/new"
          >
            New conversation
          </Link>
        </nav>
        <AccountNav />
      </aside>
      <div className="app-content">
        <header className="app-header">
          <p className="breadcrumb">{breadcrumb}</p>
          <div className="header-actions">{actions}</div>
        </header>
        <main className="page-content">{children}</main>
      </div>
    </div>
  );
}
