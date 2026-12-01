# Forksy Roadmap

This roadmap sequences Forksy from its current foundation to a usable platform. It focuses on outcomes and exit criteria rather than dates; scope and estimates can be added as product decisions are made.

## Phase 0 — Project foundation

**Status: Complete**

- Scaffold the Next.js frontend and Spring Boot backend.
- Configure PostgreSQL connectivity, local Compose setup, environment-based configuration, and the health endpoint.
- Establish frontend checks and backend tests.

**Exit criteria**

- Frontend and backend start locally.
- PostgreSQL starts from Compose and `/actuator/health` reports `UP`.
- No credentials are committed to the repository.

## Phase 1 — Domain and API contracts

**Status: Complete**

Initial decisions are captured in the database migrations and OpenAPI contract. The contract uses normalized JSON message arrays with plain text or Markdown content; source timestamps are optional. Public discovery uses zero-based page/size pagination (default size 20, maximum 100), ordered by publication time and ID descending for newest sort. Search and filters run in PostgreSQL and are restricted to published public records.

- Define conversation and ordered-message models, including authorship, timestamps, visibility, provider/model metadata, and fork ancestry.
- Decide which transcript formats and content types the first release supports.
- Specify REST request/response shapes, validation rules, pagination conventions, and error responses.
- Evolve the versioned schema migration as decisions are finalized and verify it against PostgreSQL.

**Exit criteria**

- Domain and API contracts are documented and covered by focused tests.
- A new PostgreSQL 18 database was initialized reproducibly from Flyway migrations; V1 applied successfully.

## Phase 2 — Accounts and access control

**Status: Complete**

- Use local email/password accounts with PBKDF2 password hashes and server-side session cookies; no paid or external identity API is required.
- Protect cookie-authenticated state-changing requests with CSRF tokens.
- Implement account registration, login, current-account, and logout endpoints.
- Implement minimal draft creation and detail-read endpoints to verify authorization at the API boundary.
- Enforce ownership and visibility rules for private, unlisted, and public conversations.
- Replace development-only security behavior with the chosen application authentication.

**Exit criteria**

- Users can authenticate and manage only the conversations they are authorized to access.
- Authorization behavior is tested for both allowed and denied access.

## Phase 3 — Publish and read conversations

**Status: Complete**

- Build the authoring or transcript-import workflow, preview, and browser publish flow.
- Complete frontend pages and conversation presentation for the existing create, publish, and detail-read APIs.
- Preserve message order and render supported text and code safely.
- Show available attribution such as author, source provider/model, and timestamps.

**Exit criteria**

- An authenticated user can create and publish a conversation and view its public page.
- Anonymous visitors and non-owners cannot access drafts or private conversations.
- Invalid content and unauthorized state changes are rejected clearly.

The frontend now includes registration and sign-in, a transcript authoring form,
an owner-readable draft preview, publishing controls, and a public detail page.
The create → publish → anonymous read flow was verified against the local
PostgreSQL-backed backend.

The fork → draft edit → publish → fork-again flow was verified through the
browser. Backend integration tests also verify source immutability, message
ordering, parent IDs, owner-only draft editing, and rejection of private or
unpublished fork sources.

## Phase 4 — Forking and conversation lineage

**Status: Complete**

- Create an independent draft from a published public or unlisted conversation, copying ordered messages and source attribution.
- Allow owners to edit draft metadata and messages without changing the source or its ancestry.
- Add fork actions, draft-edit controls, and parent links to conversation pages.

**Exit criteria**

- Forking never changes the source conversation.
- Users can navigate between a fork and its ancestors.
- Integration tests cover fork lineage, ordered copies, draft editing, and rejected unauthorized or unpublished sources.

## Phase 5 — Discovery

**Status: Complete**

- Add database-paginated public conversation listings with card metadata and no transcript bodies.
- Add case-insensitive title/description search, free-form category filters, and multi-tag filters.
- Add newest and most-public-forks sorting, with facets derived only from published public records.
- Build the responsive Explore page with loading, error, empty, and pagination states.
- Add PostgreSQL trigram/category/tag indexes and integration tests for visibility, search, filters, sorting, and pagination.

**Exit criteria**

- Visitors can find and open public conversations using search, category/tag filters, and sorting.
- Listings, search, and facets never expose private, unlisted, draft, or archived conversations.
- Database-level pagination and filtering are covered by PostgreSQL integration tests.

## Phase 6 — AI-provider integrations

**Status: Normalized JSON import implemented. Live-provider work is open.**

Authors can load a Forksy-format JSON file into the conversation editor, review the ordered transcript and source details, and create a private draft without provider credentials.

- Define a provider boundary that maps provider-specific data into Forksy's conversation model.
- Select an initial provider or import format based on product needs; any provider API must have a usable free tier, and its limits and terms must be checked before adoption.
- Implement provider-specific adapters without coupling them to conversation storage or APIs.
- Keep provider credentials in managed environment configuration, never source code.
- Avoid paid API calls; keep adapters replaceable because free-tier availability and quotas can change.

**Exit criteria**

- The first integration can import or create a conversation through the provider boundary.
- Provider behavior is covered by tests that do not require live credentials.

## Phase 7 — Production readiness and launch

**Status: Local staging verified. Hosted beta remains open.**

The local stack provides HTTPS, private PostgreSQL, test email delivery, verified moderation, and Prometheus monitoring. CI runs the browser suite. Database restoration and application rollback were rehearsed against staging fixtures.

- Configure the hosted beta with production email delivery and managed secrets.
- Set up backups and monitoring for the hosted environment, and assign responsibility for reviewing reports.
- Verify migrations, security, and performance against expected beta traffic.

**Exit criteria**

- Release and rollback procedures are documented and tested.
- Production monitoring, backups, and support workflows are operational.

## Cross-phase principles

- Keep frontend and backend separate and communicate through versioned REST APIs.
- Keep provider integrations independent of conversation management.
- Add dependencies only when a phase requires them.
- Protect user content and credentials; test permissions at API boundaries.
- Maintain automated checks as features are introduced.

## MVP scope

The first useful release should cover Phases 1–5: users can publish, read, discover, and fork conversations. Phase 6 adds direct AI-provider integration and can follow once the first supported provider or import path is chosen.
