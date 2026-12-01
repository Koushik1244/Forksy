# Forksy end-to-end functional audit

## December 1, 2026 follow-up

The Playwright suite checks the main pages with axe at 390px and 1440px, verifies that neither viewport overflows horizontally, and tests the keyboard shortcut from the first focusable link to the main content. All eight browser tests passed against a production frontend build and a disposable PostgreSQL database.

The table records a local Chromium baseline at 390px. Each value is the median of three fresh browser contexts on loopback without throttling. A route was ready when its primary content became visible. Transfer size counts browser-reported bytes up to that point.

| Route | Ready content | Transfer |
|---|---:|---:|
| Home | 93 ms | 206 KiB |
| Explore | 172 ms | 251 KiB |
| Public transcript | 173 ms | 294 KiB |
| Draft editor | 153 ms | 237 KiB |
| My conversations | 169 ms | 239 KiB |

## Scope and evidence

The running local applications, PostgreSQL, frontend routes, API behavior, migrations, and automated tests were checked. Live tests used temporary accounts and conversations; those records were removed after verification.

## Phase 5 follow-up

The public-discovery gap recorded in this earlier audit has since been implemented. `GET /api/v1/conversations` now returns database-paginated public-only cards and facets, with search, category/tag filters, and newest/most-forked sorting. The responsive `/explore` page uses live API results. PostgreSQL integration tests verify visibility enforcement, metadata-only responses, filtering, sorting, and pagination; the current backend suite passes 12 tests.

## 1. Features that passed

- **Authentication:** Registration and login succeeded for two temporary users. Logout invalidated the session (`/api/v1/auth/me` returned 401). Unauthenticated access to the protected new-conversation page redirected to login.
- **Draft privacy:** A second authenticated user could not read the owner's private draft (404). The backend authorization tests also cover owner access and unauthorized edit attempts.
- **Conversation management:** A draft with user and assistant messages was created, edited, and published. Message positions and roles were preserved. The public conversation remained readable without authentication.
- **Persistence:** After restarting the backend and recreating the PostgreSQL container with its named volume, the published record, message order, and an unlisted record were still readable. Temporary test records were then removed and their absence verified.
- **Publishing:** Anonymous reads of public and unlisted conversations succeeded. Draft/private visibility, archived visibility, and edit restrictions are covered by backend integration tests.
- **Forking:** Backend tests verify ordered message copying, independent fork edits, attribution, unchanged source content, nested parent lineage, and restrictions on forking drafts/private conversations.
- **Backend/database at the time of this audit:** All 9 backend tests passed. Flyway migrations V1 and V2 applied in PostgreSQL Testcontainers. Database health reported `UP`; schema checks cover status, visibility, message roles, ordering, and content constraints.
- **Frontend:** Home, login, and registration routes loaded. Protected navigation redirected correctly, and an unavailable conversation displayed a user-facing error. Responsive checks at 320, 390, 768, 1024, and 1440 px found no horizontal overflow on the home, login, or registration routes.
- **Validation:** `npm run lint`, `npm run build`, `.\mvnw.cmd test`, and `docker compose config --quiet` passed.

## 2. Failed or not verifiable

- **At the time of this audit, public discovery/listing was not implemented.** `GET /api/v1/conversations` returned 401 and the controller had no collection GET handler. This gap is addressed in the Phase 5 follow-up above.
- **Exhaustive frontend coverage is not available.** The current repository has no automated browser E2E suite. Responsive checks covered the primary public/auth pages; every possible loading, empty, and network-failure state was not exhaustively exercised.

## 3. Bugs discovered

- **P1 - Local services listened on all network interfaces (fixed).** PostgreSQL was published on `0.0.0.0:5432`, and the backend listener was not restricted to loopback. The Compose port is now bound to `127.0.0.1`, and the backend defaults to `SERVER_ADDRESS=127.0.0.1`. After restart, both listeners were verified on `127.0.0.1` only. See [compose.yaml](./compose.yaml) and [application.yml](./backend/src/main/resources/application.yml).
- **Resolved in Phase 5:** The collection route now allows anonymous public-only discovery requests.

No critical or high-severity authorization bypass was found in the tested flows.

## 4. Security issues

- **Fixed:** Local PostgreSQL and backend listeners are now loopback-only by default. Remote/container deployments must set `SERVER_ADDRESS` deliberately and restrict network access; PostgreSQL should not be exposed publicly.
- **P2 - Authentication hardening before public deployment:** Login/register rate limiting, email verification, password recovery, and production HTTPS/cookie settings are not implemented. These are also documented as future work in [README.md](./README.md).
- **P2 - Account enumeration:** Duplicate registration returns a distinct 409 response stating that the email is already registered. Consider a generic response or an email-verification flow before public launch.
- **Credentials:** No production credentials were found in the reviewed source/configuration. `.env` is ignored by Git; its contents were not read. The source search only found test-fixture values.

## 5. Missing functionality

- Email verification, password reset, login throttling, and production cookie/HTTPS configuration.
- A repeatable browser E2E suite for authentication, authoring, publishing, forking, error states, and responsive navigation.

## 6. Recommended fixes, by priority

1. **P1 - Complete:** Restrict local service listeners to loopback. Verified after restart; deployment exposure must be configured explicitly.
2. **Complete in Phase 5:** Add public-only listing/search, category and tag filters, database pagination, and tests proving drafts, private, archived, and unlisted records are excluded.
3. **P2 - Before public launch:** Add rate limiting to authentication endpoints and reduce duplicate-email account enumeration.
4. **P2 - Before public launch:** Configure HTTPS and secure cookie attributes, then implement email verification and password recovery.
5. **P3 - Quality:** Add automated browser E2E coverage, including controlled loading/network failures and empty states. The current Impeccable detector returned no findings; its installed CLI did not support the `audit` command, so responsive behavior was checked directly in the browser.
