---
version: 1
slug: "feature-planner"
primary_target: "feature/planner"
related_targets: ["app"]
---

# Planner and first day

Mode: Operate. Native code-led extension of the owner-pinned Wend world.
The owner authorized unattended implementation; preserve DESIGN.md and Today.
No new aesthetic or approval round is introduced for the PRD-specified form.

## Direction contract

THESIS: A short, readable first-day form, not a promotional tour. Ask times and
workday, make a useful editable starter, and keep an easy defaults path.
OWN-WORLD: Existing warm paper, Source Serif headings, plain sans fields,
hairlines and Material controls; one crimson primary action.
STORY: Enter wake/bedtime, choose a style, build a real encrypted plan. Review an
infeasible draft explicitly. No account, model download or fake permission step.
FIRST VIEWPORT: Serif heading and brief privacy sentence; hairline; clearly
labelled wake/bedtime fields. A single scrolling column holds day type/style and
Build my day with Use defaults. Safe insets, 48dp actions and 200% text support.
FORM: Functional extension; structure follows F1 and existing Wend components.
Signature: the first filled Today is persisted, using the actual clock.
FINISH: unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance

## Implemented extension: saved first day

The app opens this form while saved settings report onboarding incomplete,
then opens the persisted Today route after completion. Loading and storage
failure have explicit app states; storage failure offers Retry.

The editable defaults are wake 07:00, bedtime 23:00, same-day bedtime and
Balanced style. Workday initially follows the local weekday. Use defaults
restores these values before building. The next-day checkbox permits overnight
bedtime. Invalid time input stays in the form with a written error; saving
disables edits and actions and changes the primary label.

The form remains one scrolling column in portrait, landscape and large text,
with safe-drawing insets. Material outlined fields, checkbox rows and radio rows
use quiet ink; crimson remains the single primary action. Checkbox and radio
rows are at least 48 dp and expose their selection roles.

Starter routines and the selected first day are saved through the encrypted
repository. An infeasible proposal or unplaced starter items produces a review
with named unplaced items, Keep draft and Change times. No silent acceptance of
that draft. The successful path hands off to Today using the real local clock.

## Review evidence and limits

The native finish review disposition is ship for this extension. Emulator
captures in `.impeccable/review/` cover setup light, dark, dark at 200% text
(top and bottom), and dark landscape (`real-today-setup-*.png`). These are review
evidence, not shipping raster assets. No new raster assets or global tokens
were introduced; DESIGN.md and `.impeccable/design.json` remain the pinned world.
This review does not establish physical-device performance, TalkBack behavior
or completion of every Phase 1 acceptance criterion.
