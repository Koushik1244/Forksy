---
version: 1
slug: "frontend-src-app-conversations-new-page-tsx"
primary_target: "frontend/src/app/conversations/new/page.tsx"
related_targets: []
---

# Conversation authoring

## Scope

Mode: Operate. Target: `frontend/src/app/conversations/new/page.tsx`.

## Audience and task

People publishing an AI conversation need to give it a title, preserve the
ordered turns, identify any known provider or model, and choose its visibility.
The first release accepts manually entered messages and saves a private draft
before publication. The selected HTML sketch is
`.impeccable/mocks/decision/catalog-index.html`.

## Direction contract

THESIS: Make each conversation easy to identify and return to, while keeping
the transcript more prominent than its catalogue metadata.

OWN-WORLD: Use the Reference Library Catalogue as a working system: deep green
navigation, pale catalogue-paper workspace, ochre index marks, restrained
record density, and a consistent role/time index beside each ordered message.
Navigation and controls remain familiar web-app components.

STORY: The visitor names a conversation, adds or orders its turns, records
optional source details, saves a draft, then publishes it from its detail page.
The transcript remains the main work; provider, model, visibility, and dates
stay available as supporting record data.

FIRST VIEWPORT: A deep-green left rail contains Conversations, New conversation,
and Published. A compact top bar carries Save draft and the primary create
action. The pale main workspace places title and ordered message entries in
the wide center, with role and optional time aligned as catalogue indexes. A
narrow right panel holds provider, model, and visibility. At mobile widths,
navigation and record details move below the transcript without shrinking text.

FORM: Reference Library Catalogue, second in the safer-hand grounded lineup;
SEED REFERENCE: seed:d73a6c5fdd634ffb. The selected sketch is
`.impeccable/mocks/decision/catalog-index.html`.

FINISH: unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance

## Unresolved decisions

The public conversation listing and discovery filters belong to Phase 5. The
audience's specific roles and industries remain unknown. No AI provider or
transcript-import format has been selected.
