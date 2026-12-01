---
version: 1
slug: "frontend-src-app-explore-page-tsx"
primary_target: "frontend/src/app/explore/page.tsx"
related_targets: ["frontend/src/components/explore-page.tsx"]
---

# Explore conversations

## Scope

Mode: Operate. Readers search and open published public conversations. The listing excludes private, unlisted, draft, and archived records.

## Direction contract

THESIS: Help a reader find a conversation they can build on.

OWN-WORLD: Dialogue Score uses an indigo header, lavender canvas, and white conversation records. Violet marks links and filter selections. Categories and tags stay close to their record titles.

STORY: Search a title or subject, refine with public category and tag facets, and open the record to read or fork it. Filter changes reset pagination. Keep results, loading, and error states explicit.

FIRST VIEWPORT: Place the title and search before the sort and results. Desktop puts category and tags beside the records. Mobile reveals them through the Filters button and presents records in one column.

FORM: Dialogue Score, shared design direction, seed:5e722807ef30505f.

FINISH: unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance
