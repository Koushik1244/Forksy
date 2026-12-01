---
version: 1
slug: "frontend-src-app-explore-page-tsx"
primary_target: "frontend/src/app/explore/page.tsx"
related_targets: []
---

# Explore conversations

## Scope

Mode: Operate. Target: `frontend/src/app/explore/page.tsx`.

## Audience and task

Visitors scan public AI conversations, search titles and descriptions, narrow results by category and tags, compare recent and popular records, and open a conversation. The page uses live API data only; private, draft, and unlisted records and their metadata stay out of listings and facets.

## Direction contract

THESIS: Make discovery feel like refining a real catalogue record set, not browsing a promotional feed or two competing streams.

OWN-WORLD: Inherit the Reference Library Catalogue: deep-green navigation, warm paper workspace, quiet full rules, compact ochre classification marks, familiar controls, and flat conversation records.

STORY: Search identifies a subject; category and tag facets narrow it; sort compares recent publication with publicly forked work; the visitor opens the record. Facet changes reset pagination, and the result count, loading, error, and empty states remain explicit.

FIRST VIEWPORT: Keep the existing app rail and shallow header. Place the Explore title and search first. Below them, use a narrow category/tag rail beside a two-column catalogue of conversation records with creator, source, message/fork counts, tags, and publication date. Collapse filters above the records on mobile; keep the search and primary controls full-width.

FORM: Faceted catalogue, first in the dealt surface-structure hand; seed: a62e81008ffee41a. The assigned lead sketch is `.impeccable/mocks/decision/explore-faceted.html`. The user did not select a card, so this assigned lead is the default.

FINISH: unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance

## Unresolved decisions

No category taxonomy was supplied; categories remain free-form and facets come from public records. Multiple selected tags use AND matching. “Most forked” counts published public child conversations only, avoiding disclosure of private or unlisted forks. Page indexes are zero-based in the API and one-based in the interface.
