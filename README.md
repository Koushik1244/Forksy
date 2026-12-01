# Forksy

[![CI](https://github.com/Koushik1244/Forksy/actions/workflows/ci.yml/badge.svg)](https://github.com/Koushik1244/Forksy/actions/workflows/ci.yml)

Forksy is a platform for publishing, discovering, reading, and forking AI conversations — like GitHub for conversations with AI.

> **Project status:** Phases 0–5 are complete. PostgreSQL 18 starts from Compose, Flyway initializes a fresh database, and the backend health endpoint reports `UP`. Users can register, publish and fork conversations, and discover public records through database-paginated search and filters. AI-provider integrations remain future work and must use a usable free tier.

## Technology

- **Frontend:** Next.js App Router, React, TypeScript, Tailwind CSS, shadcn/ui
- **Backend:** Java 21, Spring Boot, Spring Security, Spring JDBC, Flyway, REST
- **Database:** PostgreSQL

## Architecture

```text
Browser ── REST ──> Next.js frontend ── REST ──> Spring Boot backend ── JDBC ──> PostgreSQL
                                                           │
                                                           └── AI provider adapters (future)
```

The frontend and backend are separate applications. The backend keeps account/session security, conversation management, and future AI-provider integrations in separate modules. Spring JDBC provides database access without committing the project to an ORM yet.

## Project structure

```text
.
├── backend/
│   ├── src/main/java/com/forksy/backend/
│   │   ├── ForksyBackendApplication.java
│   │   ├── auth/                 # Account registration and session security
│   │   ├── config/SecurityConfig.java
│   │   └── conversation/         # Drafts, publishing, forking, and access-aware reads
│   ├── src/main/resources/
│   │   ├── application.yml
│   │   ├── openapi.yaml
│   │   └── db/migration/         # Versioned PostgreSQL schema
│   ├── src/test/java/com/forksy/backend/
│   └── pom.xml
├── frontend/
│   ├── src/app/                 # App Router pages and global styles
│   ├── src/components/ui/       # shadcn/ui components
│   ├── src/lib/                 # Frontend utilities
│   ├── package.json
│   └── components.json
├── compose.yaml                 # Local PostgreSQL service
├── .env.example
└── README.md
```

## Requirements

- Node.js 20.9 or newer and npm
- Java 21
- Docker with the Compose plugin

## Run locally

1. From the project root, copy the example environment file and set `POSTGRES_PASSWORD` and `DB_PASSWORD` to the same local-only password:

   ```powershell
   Copy-Item .env.example .env
   ```

2. Start PostgreSQL:

   ```powershell
   docker compose up -d
   ```

3. In one terminal, start the backend:

   ```powershell
   cd backend
   .\mvnw.cmd spring-boot:run
   ```

   The backend reads the root `.env` file when started from `backend/`. Flyway applies versioned database migrations during startup.

4. In a second terminal, start the frontend:

   ```powershell
   cd frontend
   npm run dev
   ```

   Open `http://localhost:3000`. To use a non-default backend URL, set `NEXT_PUBLIC_API_BASE_URL` in `frontend/.env.local`.

The local database port and backend listener are bound to loopback by default. For a containerized or remote deployment, set `SERVER_ADDRESS` to the required interface and explicitly configure network access; do not expose PostgreSQL publicly.

For a production-style build with local HTTPS, email verification, and a private database, see [Local staging](./ops/STAGING.md).

## Health check and account security

The backend exposes Spring Boot Actuator health at `http://localhost:8080/actuator/health`. The response includes database connectivity: expect HTTP 200 with `"status":"UP"` when PostgreSQL is available; otherwise the health status will be down.

Account endpoints are under `/api/v1/auth`: register with an email and password, log in to receive a server-side session cookie, read the current account, and log out. The frontend provides `/register` and `/login`. Passwords are stored as PBKDF2 hashes. Email is normalized to lowercase and unique.

Cookie-authenticated state-changing requests require a CSRF token. Fetch `GET /api/v1/auth/csrf`, preserve its `XSRF-TOKEN` cookie, and send the returned token in the `X-XSRF-TOKEN` header. The browser frontend sends requests with credentials enabled. Authenticated users can create conversations at `/conversations/new`; owners can edit drafts at `/conversations/{id}/edit` and publish them from the record page. A signed-in reader can fork a published public or unlisted conversation; forks are independent drafts with ordered message copies and a parent link. Transcript messages retain their order, Markdown renders without raw HTML, and provider, model, author, visibility, and available timestamps are shown. Public and unlisted published conversations are readable without an account; drafts, archived conversations, and private conversations are owner-only, and inaccessible conversations return 404.

The public Explore page is available at `/explore`. `GET /api/v1/conversations` returns lightweight cards only for published public conversations, with zero-based `page`, `size` (default 20, maximum 100), case-insensitive title/description search (`q`), category filtering, repeated `tag` filters (all selected tags must match), and `sort=newest|most_forked`. Facets are derived only from public records; popular sorting counts published public forks. Cards do not include transcript bodies.

Signed-in authors can reopen their drafts, publications, and forks from `/conversations/mine`. The corresponding `GET /api/v1/conversations/mine` endpoint pages through the current account's records, newest update first, without loading transcripts.

An owner can unpublish a conversation from its record page. It returns to an editable draft, disappears from Explore, and stays available to the owner. Existing forks retain their own copies.

Signed-in readers can report a published public or unlisted conversation. Verified moderators can review reports, dismiss them, or archive the conversation to remove it from public access. See [Local staging](./ops/STAGING.md#review-reports) for moderator access setup.

## Import a transcript

Open **New conversation**, select a JSON file under **Import transcript JSON**, then choose **Load into editor**. Review the imported fields and create the draft. Loading sets the visibility to Private and keeps message order, source details, and timestamp precision.

The importer accepts Forksy's normalized JSON format. Files may contain up to 1,000 messages and be up to 8 MiB. Each message needs a role (**system**, **user**, **assistant**, or **tool**) and content. Use **text/plain** or **text/markdown** for the format. Optional timestamps use ISO 8601 with a time zone and up to six fractional digits.

```json
{
  "title": "Questions for a book club",
  "description": "A discussion guide for the first chapter",
  "sourceProvider": "Example provider",
  "sourceModel": "Example model",
  "category": "Reading",
  "tags": ["book club"],
  "messages": [
    {
      "role": "user",
      "content": "What should the group discuss first?",
      "contentFormat": "text/plain",
      "authoredAt": "2026-12-01T10:25:30.125Z"
    },
    {
      "role": "assistant",
      "content": "Start with the narrator and the setting."
    }
  ]
}
```

Login, registration, and email requests are rate limited per client address and normalized email in 15-minute windows. A limited request returns HTTP 429 and a Retry-After header. Deploy behind a trusted proxy before enabling forwarded headers.

Enable email verification and password recovery with `FORKSY_ACCOUNT_EMAILS_ENABLED=true` and set `FORKSY_SMTP_HOST`, `FORKSY_SMTP_PORT`, `FORKSY_MAIL_FROM`, and `FORKSY_FRONTEND_ORIGIN` for the deployment. For an authenticated SMTP relay, set `FORKSY_SMTP_AUTH=true`, `FORKSY_SMTP_USERNAME`, and `FORKSY_SMTP_PASSWORD`. Set `FORKSY_SMTP_STARTTLS=true` to require STARTTLS. Provide credentials through the deployment's secret manager. With email enabled, registration returns the same response for new and existing addresses and users verify their email before signing in. Password reset links expire after 30 minutes and changing a password invalidates existing sessions. Local development defaults to immediate registration with email disabled.

## Checks

Run frontend lint and production build:

```powershell
cd frontend
npm run lint
npm run build
```

Run backend tests:

```powershell
cd backend
.\mvnw.cmd test
```

Run browser regression tests against a local stack with a disposable database. The tests create accounts and drafts in that database. With the backend and frontend running, use another terminal:

```powershell
cd frontend
npx playwright install chromium
npm run test:e2e
```

The tests default to `http://localhost:3000` for the frontend and `http://localhost:8080` for the backend. Use `FORKSY_E2E_ORIGIN` and `NEXT_PUBLIC_API_BASE_URL` for alternate URLs. GitHub Actions runs the suite against a production build and an isolated PostgreSQL service.

## Roadmap

See [ROADMAP.md](./ROADMAP.md) for the phased plan, exit criteria, and MVP scope.
