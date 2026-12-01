# Forksy Project Status

_Status as of November 29, 2026_

## What is Forksy?

Forksy is a platform for publishing, reading, discovering, and forking AI conversations - like GitHub for conversations. A conversation keeps its ordered messages, author, source/provider metadata, visibility, and fork ancestry together.

## How much is done?

The roadmap has **8 phases**. **Phases 0-5 are complete (6 of 8, 75% by phase count)**. Phases 6-7 remain. This is a phase-count estimate, not a measure of time or effort; the phases are different sizes.

The MVP workflow for publishing, discovering, reading, and forking conversations is implemented. Forksy is not production-ready; provider integrations and launch hardening remain.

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

## Technology stack

| Area | Technologies |
|---|---|
| Frontend | Next.js App Router, React, TypeScript, Tailwind CSS, shadcn/ui |
| Backend | Java 21, Spring Boot, Spring Security, Spring JDBC, Flyway, REST APIs |
| Database | PostgreSQL 18 |
| Local development | Docker Compose, npm, Maven wrapper |

The backend owns authentication, access control, and conversation management. Future AI-provider adapters will remain separate from conversation storage and APIs. **No AI provider is integrated yet**; a provider should only be selected if it offers a usable free tier, as planned.

## What remains?

### Phase 5 - Discovery

**Complete.** `GET /api/v1/conversations` filters and paginates in PostgreSQL and returns lightweight cards and public-only facets, without transcripts. Search is case-insensitive across titles and descriptions; category and repeated tags filter records; sorting supports newest and most publicly forked. The responsive `/explore` page uses live API data, with loading, empty, and recoverable error states.

The local database used for the latest browser check had one public conversation and no public category or tag facets. The UI showed those empty facets honestly; integration tests cover populated filters, pagination, sorting, search, and enforcement that private and unlisted conversations never appear.

### Phase 6 - AI-provider integrations

- Choose an initial import/provider route with a usable free tier.
- Build provider adapters behind a provider boundary.
- Keep credentials in environment/managed secret configuration and test adapters without live credentials.

### Phase 7 - Production readiness

- Add login/register rate limiting, email verification, password recovery, and production HTTPS/cookie settings.
- Address duplicate-email account enumeration.
- Add content reporting/moderation, operational logging/metrics, backups, and recovery procedures.
- Add CI/deployment practices, repeatable browser E2E tests, and accessibility/performance checks.

## Verification completed

- Backend automated tests: **12 passed**.
- Frontend lint and production build: **passed**.
- Discovery integration tests cover public-only listing and search, category/tag filtering, sorting, pagination, card metadata, and transcript omission.
- Browser checks verified Explore search, sorting, empty/error/retry states, public conversation navigation, and the mobile filter toggle. Desktop and 390px mobile layouts were checked without horizontal overflow.
- Live frontend, discovery API, and backend health checks each returned HTTP 200.
- Live checks covered registration/login/logout, private-draft isolation, create/edit/publish, public and unlisted direct reads, message order, and persistence after backend restart and PostgreSQL container recreation.
- Temporary audit accounts and conversations were removed.

Phase 6 provider integration and Phase 7 production readiness remain. See [ROADMAP.md](./ROADMAP.md) for phase details and [AUDIT_REPORT.md](./AUDIT_REPORT.md) for the functional audit and its Phase 5 follow-up.
