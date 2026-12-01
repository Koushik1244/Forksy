import Link from "next/link";
import { ArrowRight } from "lucide-react";

import { AppShell } from "@/components/app-shell";

export default function Home() {
  return (
    <AppShell
      active="home"
      breadcrumb="Conversations / Home"
      actions={
        <Link className="button button-outline" href="/login">
          Sign in
        </Link>
      }
    >
      <div className="home-layout">
        <section className="home-intro">
          <h1 className="display-title">
            Keep the exchange.
            <br />
            Share what matters.
          </h1>
          <p className="intro-copy">
            Give a conversation a title, keep every turn in order, and publish
            it when you are ready. Source details stay attached to the record.
          </p>
          <div className="intro-actions">
            <Link className="button button-primary" href="/conversations/new">
              Create a conversation <ArrowRight aria-hidden="true" size={16} />
            </Link>
            <Link className="text-link" href="/register">
              Create an account
            </Link>
          </div>
        </section>
        <section className="home-example" aria-labelledby="example-heading">
          <div className="example-header">
            <div>
              <h2 id="example-heading">A clear answer to why the sky is blue</h2>
              <p className="example-caption">Synthetic example</p>
            </div>
            <span className="record-mark">DRAFT</span>
          </div>
          <article className="example-turn">
            <div className="turn-index">
              <span className="role-label role-user">USER</span>
              <span className="turn-time">00:01</span>
            </div>
            <p>Why does the sky look blue on a clear day?</p>
          </article>
          <article className="example-turn">
            <div className="turn-index">
              <span className="role-label role-assistant">ASSISTANT</span>
              <span className="turn-time">00:05</span>
            </div>
            <p>
              Air molecules scatter shorter blue wavelengths more than longer
              red wavelengths, so blue light reaches your eyes from across the
              sky.
            </p>
          </article>
          <div className="example-footer">
            <span>2 ordered messages</span>
            <span>Source: not specified</span>
          </div>
        </section>
      </div>
    </AppShell>
  );
}
