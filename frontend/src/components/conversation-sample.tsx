"use client";

import { useState } from "react";
import { GitFork } from "lucide-react";

const opening = "Why does the sky look blue on a clear day?";

export function ConversationSample() {
  const [highlightFork, setHighlightFork] = useState(false);

  return (
    <section className="home-example" aria-labelledby="example-heading">
      <header className="example-header">
        <h2 id="example-heading">Why the sky looks blue</h2>
        <p className="example-caption">An example of a conversation and its fork.</p>
      </header>
      <div className="sample-parts">
        <section className="sample-part" aria-labelledby="original-sample-heading">
          <div className="sample-part-heading">
            <h3 id="original-sample-heading">Original conversation</h3>
          </div>
          <div className="example-turn">
            <p className="sample-role">User</p>
            <p>{opening}</p>
          </div>
          <div className="example-turn">
            <p className="sample-role">Assistant</p>
            <p>Air molecules scatter shorter blue wavelengths more strongly than longer red wavelengths.</p>
          </div>
        </section>
        <section className="sample-part sample-fork" aria-labelledby="fork-sample-heading">
          <div className="sample-part-heading">
            <h3 id="fork-sample-heading"><GitFork aria-hidden="true" size={15} /> Fork example</h3>
            <button
              aria-pressed={highlightFork}
              className="sample-highlight"
              onClick={() => setHighlightFork(!highlightFork)}
              type="button"
            >
              Highlight change
            </button>
          </div>
          <div className="example-turn">
            <p className="sample-role">User</p>
            <p>{opening}</p>
          </div>
          <div className={highlightFork ? "example-turn example-turn-highlighted" : "example-turn"}>
            <p className="sample-role">Assistant · Revised</p>
            <p>Air scatters blue light, which makes the sky look blue. At sunset, sunlight travels through more air, scattering blue away and leaving more red and orange.</p>
          </div>
        </section>
      </div>
      <p className="example-footnote">Every fork starts as an editable draft and keeps a link to its source.</p>
    </section>
  );
}
