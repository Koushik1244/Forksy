---
name: Forksy
description: A reference catalogue for AI conversations
colors:
  catalogue-green: "#18352e"
  catalogue-green-light: "#315447"
  catalogue-paper: "#f2efe3"
  catalogue-white: "#fbf9f2"
  catalogue-ink: "#203b33"
  catalogue-muted: "#526057"
  catalogue-line: "#c9c7b9"
  catalogue-ochre: "#765d20"
  catalogue-error: "#8d3029"
  catalogue-focus: "#9c7622"
typography:
  display:
    fontFamily: "Geist, Arial, sans-serif"
    fontSize: "clamp(42px, 5vw, 68px)"
    fontWeight: 650
    lineHeight: 1.02
    letterSpacing: "-0.04em"
  title:
    fontFamily: "Geist, Arial, sans-serif"
    fontSize: "clamp(28px, 3vw, 38px)"
    fontWeight: 670
    lineHeight: 1.12
  body:
    fontFamily: "Geist, Arial, sans-serif"
    fontSize: "15px"
    fontWeight: 400
    lineHeight: 1.72
  label:
    fontFamily: "Geist, Arial, sans-serif"
    fontSize: "12px"
    fontWeight: 640
    lineHeight: 1.4
  code:
    fontFamily: "Geist Mono, ui-monospace, monospace"
    fontSize: "12px"
    fontWeight: 400
    lineHeight: 1.6
rounded:
  flat: "1px"
  control: "2px"
spacing:
  xs: "8px"
  sm: "12px"
  md: "16px"
  lg: "24px"
  xl: "40px"
components:
  button-primary:
    backgroundColor: "{colors.catalogue-green-light}"
    textColor: "#fffdf5"
    rounded: "{rounded.control}"
    padding: "9px 14px"
    size: "13px"
  button-outline:
    backgroundColor: "{colors.catalogue-white}"
    textColor: "{colors.catalogue-green}"
    rounded: "{rounded.control}"
    padding: "9px 14px"
    size: "13px"
  text-field:
    backgroundColor: "{colors.catalogue-white}"
    textColor: "{colors.catalogue-ink}"
    rounded: "{rounded.flat}"
    padding: "8px 10px"
    height: "43px"
---

# Design System: Forksy

## Overview

**Creative North Star: "The Reference Library Catalogue"**

Forksy presents conversations as records worth keeping and returning to. Its
deep-green navigation rail, pale paper workspace, and ochre indexing marks
borrow the calm order of a reference catalogue without making the interface
feel archival or difficult to operate. The conversation remains the main
content; source details support it rather than competing for attention.

Controls stay familiar and direct. Surfaces are flat, borders are quiet, and
small typographic labels help index content rather than decorate it.

**Key Characteristics:**
- Deep green rail against a warm paper workspace.
- Transcript-first reading and authoring with role and time indexes.
- Compact source metadata and restrained catalogue marks.

## Colors

The palette pairs a stable green identity with warm paper neutrals and a
measured ochre accent.

### Primary
- **Catalogue Green** (`catalogue-green`): Navigation rail and the strongest
  brand surface.
- **Reading Green** (`catalogue-green-light`): Primary actions and emphasized
  navigation states.

### Secondary
- **Index Ochre** (`catalogue-ochre`): Message positions, small labels, and
  focused indexing marks.
- **Focus Ochre** (`catalogue-focus`): Visible keyboard focus.

### Neutral
- **Catalogue Paper** (`catalogue-paper`): Main application canvas.
- **Warm White** (`catalogue-white`): Text-entry surfaces.
- **Record Ink** (`catalogue-ink`): Primary text.
- **Muted Record** (`catalogue-muted`): Supporting text and timestamps.
- **Catalogue Rule** (`catalogue-line`): Dividers and quiet boundaries.

### Named Rules
**The Index Accent Rule.** Reserve ochre for small indexing cues and focus; do
not use it as a large decorative field.

## Typography

**Display Font:** Geist (with Arial and sans-serif fallbacks)  
**Body Font:** Geist (with Arial and sans-serif fallbacks)  
**Label/Mono Font:** Geist Mono for code and measured content

**Character:** Geist keeps the catalogue crisp and contemporary. A compact
scale and restrained tracking give titles weight while leaving transcripts
comfortable to read.

### Hierarchy
- **Display:** Bold, tightly tracked, and fluid; reserved for the homepage
  statement.
- **Title:** Strong and balanced; used for page and conversation titles.
- **Body:** Regular weight with relaxed leading and a readable measure up to
  about 72ch.
- **Label:** Compact, medium-to-bold, and occasionally uppercase for role and
  status indexing.
- **Code:** Monospaced and smaller than body copy, with comfortable line
  spacing and horizontal overflow contained within code blocks.

### Named Rules
**The Transcript Measure Rule.** Let long-form message text breathe; keep
metadata and labels compact rather than shrinking the conversation.

## Layout

Desktop application pages use a persistent left navigation rail beside a
flexible workspace. A shallow top bar carries the breadcrumb and current
primary action. Authoring and reading views reserve a wide transcript column
and a narrower catalogue-record panel.

At medium widths, the rail becomes a horizontal navigation band. On small
screens, the transcript remains full width and record metadata moves below it.
Inputs and transcript content do not become compressed side-by-side columns.
Spacing is most compact within a message and more generous between major
sections.

## Elevation & Depth

The system is flat by default and does not use drop shadows. Depth comes from
the green rail, paper surfaces, full-width rules, and restrained changes in
surface color. The homepage's sample record uses one brief, soft entrance;
other content stays visible without motion.

### Named Rules
**The Flat Record Rule.** Separate content with space, tonal changes, and
complete dividers instead of floating card shadows.

## Shapes

The form language is nearly square: fields use a minimal corner, and buttons
use a slightly more open corner. Borders are thin and complete around controls.
Transcript entries and catalogue records are structured with dividers rather
than rounded card containers.

## Components

### Buttons
- **Shape:** Nearly square corners, consistent across variants.
- **Primary:** Reading Green with warm-white text; use for the page's main
  action.
- **Outline:** Warm-white surface with a quiet full border.
- **Hover / Focus:** A modest tonal shift on hover; a clearly visible ochre
  focus ring for keyboard navigation.
- **Disabled:** Keep the control legible while reducing emphasis and preventing
  interaction.

### Inputs / Fields
- **Style:** Warm-white fill, dark record text, and a quiet full border.
- **Focus:** A distinct ochre outline with offset, visible for keyboard users.
- **Error:** Use a pale red surface with dark red text and an explicit message.

### Navigation
- **Style:** Deep green rail with light text and compact labels.
- **Active:** A restrained lighter-green fill identifies the current section.
- **Mobile:** Reflows into a horizontal band above the workspace.

### Transcript Entries
- **Index:** Role and optional timestamp sit beside the message, aligned as
  catalogue metadata.
- **Content:** Preserve authored order and readable line length. Markdown
  content is rendered without raw HTML.

### Catalogue Record
- **Style:** Supporting metadata in a narrow side panel with compact labels and
  full-width dividers.
- **Responsive:** Moves below the transcript on small screens.

## Do's and Don'ts

### Do:
- **Do** keep the conversation transcript more prominent than its metadata.
- **Do** use ochre for compact indexing and keyboard focus.
- **Do** preserve ordered turns and show available source attribution.
- **Do** keep controls familiar, labeled, and usable with a keyboard.

### Don't:
- **Don't** use shadows to create floating cards.
- **Don't** use raw HTML rendering for conversation Markdown.
- **Don't** compress the transcript to preserve a side panel on mobile.
- **Don't** use decorative icon glyphs or oversized accent fields.
