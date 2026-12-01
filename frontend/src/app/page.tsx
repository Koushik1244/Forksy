import Link from "next/link";
import { ArrowRight } from "lucide-react";

import { AppShell } from "@/components/app-shell";
import { ConversationSample } from "@/components/conversation-sample";

export default function Home() {
  return (
    <AppShell active="home">
      <div className="home-layout">
        <section className="home-intro">
          <h1 className="display-title">
            A conversation can go further.
          </h1>
          <p className="intro-copy">
            Find a public AI conversation you want to build on. Fork it into a
            draft and take it in your own direction.
          </p>
          <div className="intro-actions">
            <Link className="button button-primary" href="/explore">
              Explore conversations <ArrowRight aria-hidden="true" size={17} />
            </Link>
            <Link className="text-link" href="/conversations/new">
              Create a conversation
            </Link>
          </div>
        </section>
        <ConversationSample />
      </div>
    </AppShell>
  );
}
