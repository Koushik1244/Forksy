# Forksy Project Status

_Status as of December 1, 2026_

## What is Forksy?

Forksy is a platform for publishing, reading, discovering, and forking AI conversations - like GitHub for conversations. A conversation keeps its ordered messages, author, source/provider metadata, visibility, and fork ancestry together.

## How much is done?

**Six of eight roadmap phases are complete.** Phase 6 has JSON transcript import. Phase 7 has a verified local staging stack and the account, moderation, and recovery features needed to rehearse a beta.

## What has been built?

- Separate frontend and backend applications connected through REST APIs.
- PostgreSQL storage, Docker Compose for local development, Flyway migrations, and a database-aware health endpoint.
- Account registration, login, logout, server-side sessions, PBKDF2 password hashing, and CSRF protection.
- Private conversation drafts with ordered messages, editing, validation, and persistence.
- Public and unlisted publishing, anonymous direct reads, and owner-only access to drafts/private records.
- Forking of published conversations, with copied messages, attribution, independent edits, and parent/ancestor links.
- Public Explore page with database-paginated public-only listings, case-insensitive search, category/tag filters, newest/popular sorting, and loading/error/empty states.
- Markdown conversation display without enabling raw HTML.
- Local-development services are bound to loopback by default.
- My Conversations gives authors access to drafts, publications, and forks. Owners can unpublish a conversation and return it to a draft.
- JSON transcript import previews the messages and source details before saving. It preserves message order and timestamp precision.
- The Dialogue Score redesign makes Explore the home page's main action and demonstrates how a fork relates to its source.

## Technology stack

| Area | Technologies |
|---|---|
| Frontend | Next.js App Router, React, TypeScript, Tailwind CSS, shadcn/ui |
| Backend | Java 21, Spring Boot, Spring Security, Spring JDBC, Flyway, REST APIs |
| Database | PostgreSQL 18 |
| Local development | Docker Compose, npm, Maven wrapper |

The backend owns authentication, access control, and conversation management. A future live provider must offer a usable free tier, and its adapter will stay separate from conversation storage and APIs.

## What remains?

### Phase 6 - AI-provider integrations

Use beta feedback to decide which live provider, if any, users need. Verify free-tier limits and terms before implementing a provider adapter.

### Phase 7 - Production readiness

- Local staging verifies HTTPS, secure cookies, a private database, and mail delivery through Mailpit.
- Authentication now has rate limits, email verification, password reset, and generic email-enabled registration responses. Verified moderators can review reports and archive published conversations.
- GitHub Actions runs backend tests, frontend lint and build, and Playwright. Staging has structured logs, Prometheus metrics, and tested restore and rollback procedures.
- A hosted beta still needs a deployment target, production email delivery, and checks against expected traffic.

## Verification completed

- Backend automated tests: **18 passed**.
- Browser tests: **10 passed**, including the desktop and mobile accessibility checks.
- Frontend lint and production build: **passed**.
- Discovery integration tests cover public-only listing and search, category/tag filtering, sorting, pagination, card metadata, and transcript omission.
- Browser checks verified Explore search, sorting, empty/error/retry states, public conversation navigation, and the mobile filter toggle. Desktop and 390px mobile layouts were checked without horizontal overflow.
- Live frontend, discovery API, and backend health checks each returned HTTP 200.
- Live checks covered registration/login/logout, private-draft isolation, create/edit/publish, public and unlisted direct reads, message order, and persistence after backend restart and PostgreSQL container recreation.
- HTTPS staging was checked with a separate fixture database. A restore preserved transcripts and report records, and the previous app images started successfully against the migrated schema.

See [the roadmap](./ROADMAP.md), [the local staging guide](./ops/STAGING.md), and [the performance baseline](./AUDIT_REPORT.md).
