# Product

<!-- impeccable:product-schema 1 -->

## Platform

web

## Users

People who want to publish, discover, read, and fork AI conversations. Their
specific roles, industries, and usage situations have not yet been established.

## Product Purpose

Forksy lets people share AI conversations and build on conversations published
by others.

## Positioning

The product treats AI conversations as publishable, forkable work, with lineage
between a fork and its source. The project brief compares it to GitHub for AI
conversations; no further competitive or market claims are confirmed.

## Operating Context

Forksy is a web application with separate frontend and backend applications
communicating through versioned REST APIs. Conversation management is separate
from AI-provider integrations. Any provider API used must have a usable free
tier; no provider has been selected.

## Capabilities and Constraints

- The intended product supports publishing, discovering, reading, and forking
  AI conversations.
- The frontend uses Next.js, TypeScript, Tailwind CSS, and shadcn/ui. The
  backend uses Java, Spring Boot, and Spring Security. PostgreSQL is the
  database.
- Provider integrations must remain separate from conversation management.
- Provider credentials must not be hardcoded, and paid API usage is out of
  scope unless the user changes the free-API constraint.
- Audience details and the first AI-provider integration remain undecided.

## Brand Commitments

The product name is Forksy. The GitHub analogy is a product-positioning
reference. Dialogue Score is the visual direction for Forksy's web app. The home page gives discovery priority and shows how a fork keeps a link to its source.

## Evidence on Hand

The project has an early technical foundation and API contracts. No customer
quotes, testimonials, adoption figures, or performance claims have been
provided; future surfaces must not invent them.

## Product Principles

These working principles are derived from the brief and should not be treated
as user research:

- Preserve conversation message order and source attribution.
- Make fork lineage explicit so work can be traced to its source.
- Keep provider integrations replaceable and avoid paid API calls.
- Enforce account ownership and conversation visibility at API boundaries.
