---
name: Forksy
description: Dialogue Score for conversations, sources, and forks
colors:
  primary: "#5443be"
  indigo-shell: "#26274e"
  indigo-active: "#3e416f"
  violet-ink: "#5443a0"
  violet-focus: "#6350dc"
  lavender-focus: "#c5b9ff"
  fork-teal: "#0a766b"
  fork-tint: "#e1f5f0"
  error-rose: "#962e4d"
  canvas: "#f6f7fe"
  surface: "#fff"
  ink: "#262745"
  muted-ink: "#525575"
  lavender: "#eaedff"
  divider: "#d8dcf0"
  control-border: "#7881a8"
  shell-text: "#eef0ff"
typography:
  display:
    fontFamily: "Bricolage Grotesque, sans-serif"
    fontWeight: 720
    lineHeight: 0.98
    letterSpacing: "-0.035em"
  headline:
    fontFamily: "Bricolage Grotesque, sans-serif"
    fontWeight: 700
    lineHeight: 1.12
    letterSpacing: "-0.035em"
  title:
    fontFamily: "Geist, sans-serif"
    fontSize: "18px"
    fontWeight: 660
    lineHeight: 1.3
  sample-title:
    fontFamily: "Bricolage Grotesque, sans-serif"
    fontSize: "26px"
    fontWeight: 690
    lineHeight: 1.28
    letterSpacing: "-0.02em"
  body:
    fontFamily: "Geist, sans-serif"
    fontSize: "15px"
    fontWeight: 400
    lineHeight: 1.72
  label:
    fontFamily: "Geist, sans-serif"
    fontSize: "13px"
    fontWeight: 640
  role:
    fontFamily: "Geist, sans-serif"
    fontSize: "10px"
    fontWeight: 750
    letterSpacing: "0.07em"
  control:
    fontFamily: "Geist, sans-serif"
    fontSize: "13px"
    fontWeight: 620
    lineHeight: 1.2
  code:
    fontFamily: "Geist Mono, ui-monospace, monospace"
    fontSize: "12px"
    fontWeight: 400
    lineHeight: 1.6
rounded:
  classification: "4px"
  status: "6px"
  field: "7px"
  button: "8px"
  brand-mark: "10px"
  panel: "14px"
  comparison: "16px"
spacing:
  micro: "6px"
  compact: "8px"
  control: "10px"
  inset: "14px"
  section: "18px"
  panel: "20px"
  header: "24px"
components:
  button-primary:
    backgroundColor: "{colors.primary}"
    textColor: "{colors.surface}"
    typography: "{typography.control}"
    rounded: "{rounded.button}"
    padding: "9px 14px"
  button-primary-hover:
    backgroundColor: "{colors.indigo-shell}"
  button-outline:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.indigo-shell}"
    typography: "{typography.control}"
    rounded: "{rounded.button}"
    padding: "9px 14px"
  button-outline-hover:
    backgroundColor: "{colors.lavender}"
  highlight-toggle:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.violet-ink}"
    rounded: "{rounded.button}"
    padding: "6px 10px"
  highlight-toggle-pressed:
    backgroundColor: "{colors.fork-tint}"
    textColor: "{colors.fork-teal}"
  text-field:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.ink}"
    rounded: "{rounded.field}"
    padding: "8px 10px"
  site-navigation:
    backgroundColor: "{colors.indigo-shell}"
    textColor: "{colors.shell-text}"
  nav-link-current:
    backgroundColor: "{colors.indigo-active}"
    textColor: "{colors.surface}"
    rounded: "{rounded.field}"
    padding: "10px 12px"
  status-published:
    backgroundColor: "{colors.fork-tint}"
    textColor: "{colors.fork-teal}"
    rounded: "{rounded.status}"
    padding: "4px 8px"
  status-draft:
    backgroundColor: "{colors.lavender}"
    textColor: "{colors.violet-ink}"
    rounded: "{rounded.status}"
    padding: "4px 8px"
  record-card:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.ink}"
    rounded: "{rounded.panel}"
    padding: "{spacing.section}"
  conversation-comparison:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.ink}"
    rounded: "{rounded.comparison}"
---

# Design System: Forksy

## Overview

**Dialogue Score**

Forksy takes its visual structure from the paired parts of a chamber score.
Original and forked turns follow the same reading order. Shared dividers and
aligned role labels make the point of departure easy to see.

Deep indigo gives navigation a clear boundary. Light lavender surrounds white
reading surfaces. Compact controls leave room for conversation text, while
violet and teal mark the relationship between versions.

- Indigo navigation above a cool lavender and white workspace.
- Explicit labels and paired accents for the original and the fork.
- Flat panels, fine dividers, and short color transitions for feedback.

## Colors

### Primary

- **Action Violet** drives primary buttons and text links.
- **Shell Indigo** anchors navigation, headings, and the strongest dividers.
- **Active Indigo** fills the current or hovered navigation item.
- **Violet Ink** marks the original side of the comparison and draft status.
- **Violet Focus** outlines controls on light surfaces. **Lavender Focus** provides the corresponding outline over indigo navigation.

### Secondary

- **Fork Teal** marks the fork side of a comparison and the published status.
- **Teal Tint** fills the fork heading and the changed turn while highlighting is active.

### Tertiary

- **Error Rose** gives form errors and destructive hover states their own signal.

### Neutral

- **Canvas** supports the workspace and the comparison’s resting final turns.
- **Surface White** holds form fields, records, and the shared comparison panel.
- **Ink** carries message and interface text. **Muted Ink** is used for helper text, captions, and metadata.
- **Lavender** fills the home background, original heading, and inline transcript code.
- **Divider** separates related surfaces with a fine cool rule. **Control Border** defines input and outline-button edges.
- **Shell Text** supplies the default text color against indigo.

**The Original and Fork Rule.** Pair violet and teal with written labels so each conversation version is identifiable by name.

## Typography

Bricolage Grotesque gives display headings and the wordmark their compact
shape. Geist carries the interface, records, and transcripts. Geist Mono
marks inline and fenced code inside messages.

- **Display** uses tight leading and a balanced wrap. The desktop size is `clamp(44px, 4.2vw, 60px)`. At 620px and below, it changes to `clamp(40px, 10.5vw, 58px)`.
- **Headline** is the page or conversation title. It uses `clamp(30px, 3vw, 43px)`, changing to `clamp(28px, 8vw, 34px)` at 620px and below.
- **Title** introduces records at 18px. The comparison title uses the display family at 26px, dropping to 22px at 620px and below.
- **Body** sets transcript text at 15px with 1.72 leading and a 72ch maximum. The comparison uses tighter 1.55 leading.
- **Labels** use 13px for form fields. Transcript roles use tracked, uppercase 10px text. The paired comparison uses sentence-case roles at 12px.
- **Code** sets fenced blocks at 12px with 1.6 leading and horizontal scrolling when needed. Inline code scales with the surrounding text.

**The Transcript Measure Rule.** Keep long-form messages within 72ch and set nearby role and time metadata as compact labels.

## Layout

The shell and workspace align within a 1440px maximum width. Shared gutters
use `clamp(18px, 5.6vw, 84px)`. Close labels and controls use compact spacing,
while panel padding and section gaps provide more room between related groups.

Wide reading and editing layouts put the transcript beside a narrower
metadata panel. At 1050px and below, the home introduction moves above the
comparison and the editor's sidebar narrows. At 820px and below, navigation
wraps beneath the brand and account row, and reading and editing layouts
stack. At 620px and below, the workspace uses 18px side
padding. Transcript metadata moves above each message, comparison parts
stack in original-to-fork order, and the navigation label “New conversation”
shortens visually to “New” with its full accessible name.

## Elevation & Depth

The shared surfaces sit flat. An indigo shell, tinted section headers, white
panels, and 1px dividers establish depth. Strong indigo rules (2px) mark major
workspace or transcript boundaries.

**The Flat Surfaces Rule.** Use surface color and fine borders to group related content within the workspace.

## Shapes

Small classifications use a compact 4px radius and status tags use 6px.
Fields and navigation items use 7px corners, buttons use 8px, and the
wordmark icon sits in a 10px rounded square. Records and form panels use
14px corners. The 16px comparison frame clips its fills to one outer edge.

## Components

### Buttons

Primary buttons use violet with white text and turn indigo on hover. Outline
buttons use white and gain a lavender fill and violet border on hover. Both
use a 42px minimum height, 8px corners, and 9px by 14px padding. The homepage
Explore action uses a 49px minimum height. Buttons transition background,
border, and text color over 150ms. The shared disabled state dims and uses a
waiting cursor. Text links retain an underline.

### Chips

The 6px status tag keeps its written label alongside color. Published uses
teal ink and tint. Draft uses violet ink and lavender. Archived uses muted
ink and an outline. Explore classifications are smaller lavender labels
with 4px corners.

### Cards and containers

White record cards use 14px corners, a 1px divider border, and 18px desktop
padding. Use the title link to open the record, with an underline on hover
and a visible keyboard focus outline. Metadata panels share the radius and
border with 20px desktop padding.

### Inputs and fields

Text inputs and selects use white fills, a 1px control border, 7px corners,
and a 43px minimum height. Search inputs use a 46px minimum height. The 3px focus
outline sits 3px outside the field. Muted placeholders support a visible
label. Form errors appear in a separate rose-tinted message.

### Navigation

The horizontal indigo band groups the Forksy wordmark, primary routes, and
account links. The current route uses the same indigo fill as hover and is
marked with `aria-current="page"`. Background and text transitions use 140ms
ease-out. A lavender focus outline stays distinct on indigo.

### Conversation comparison

One rounded panel holds the original and the fork. Tinted headers name each
side, and successive turns keep their role labels in order. The fork control
exposes its pressed state with `aria-pressed` and highlights only the revised assistant
reply using a 220ms background transition. Reduced-motion preferences shorten
that transition along with the shared control transitions.

## Do's and Don'ts

- **Do** name both conversation versions and preserve their reading order as the layout stacks.
- **Do** pair tinted surfaces with readable text and a clear keyboard focus outline.
- **Do** keep the primary action violet and use teal for the fork comparison or published state.
- **Don't** rely on color alone to identify a conversation version or status.
- **Don't** use shadows to separate turns or lift the shared reading panels.
