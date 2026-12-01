---
version: 1
slug: "frontend-src-app-conversations-new-page-tsx"
primary_target: "frontend/src/app/conversations/new/page.tsx"
related_targets: ["frontend/src/components/conversation-form.tsx"]
---

# Conversation authoring

## Scope

Mode: Operate. Authors create and edit ordered conversation drafts, with optional source details and JSON import for new drafts.

## Direction contract

THESIS: Make ordering, reviewing, and saving a transcript straightforward.

OWN-WORLD: Dialogue Score uses a lavender workspace, violet controls, and a white details panel. Consistent role and time labels make the message order easy to scan.

STORY: Enter messages or load a JSON transcript into the editor. Review the content and source details, save a draft, then publish from the record page.

FIRST VIEWPORT: Keep the shared indigo navigation and the save action above the editor. The title and transcript use the wide column, with conversation details alongside it. On mobile, details follow the transcript in reading order.

FORM: Dialogue Score, shared design direction, seed:5e722807ef30505f.

FINISH: unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance
