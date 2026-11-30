---
version: 1
slug: "feature-today"
primary_target: "feature/today"
related_targets: []
---

# Today screen

Mode: Operate. Code-led (native app screen). Owner-pinned direction: editorial
minimalism after the owner's sample stats screen. Inferred without an interview;
the owner asked for unattended work on 2026-11-13.

Audience and job: a student or office worker glancing at the day: what now, how
long is left, what's next, and fixing the day in one tap when it slips (PRD F2, F4).

Constraints: only the engine changes block times; scheduling proposals have
a plain-language, non-AI summary. Rebuilds require approval by default and follow
the saved auto-apply preference. Validated Start/Done use status-only repository
updates; successful Skip/Make fixed may apply directly. Changes remain undoable.
Skipping is neutral, never red. 48 dp targets, 200% font scale, colour never the
only signal. Bundled fonts only.

## Direction contract

THESIS: The day read like a well-set timetable page: one enormous crimson numeral
says how long is left of what you are doing now; everything else is quiet ink on
paper. Refuses the category's pastel card stack with an icon on every block.

OWN-WORLD: Warm paper ground, near-black warm ink, one crimson for "now" and the
primary action only. Source Serif 4 (display cut for numerals and headings, text
cut for titles), the platform sans for body and labels, tabular figures for clock
times. Hairline rules instead of cards; vertical hairlines split stat columns.
Corners are small (4 dp) and rare.

STORY: The person sees the minutes left and what's next, sees progress without
scrolling, scans the rest of the day in Morning/Afternoon/Evening with free gaps
written as time available, and, when late, taps one button, reads what changes
and why, applies, and can undo.

FIRST VIEWPORT: Top: serif "Wend" wordmark, date at right. Hairline. Hero: the
crimson display numeral (112 sp) with "min left" beside its baseline, the
current activity in serif below, then "Next: Lunch with Sam at 12:30". Hairline.
Three stat columns, Done / Skipped / Left, serif numerals, vertical hairlines.
Hairline. "Schedule" heading and the first timeline rows. Pinned bottom bar: a
filled crimson "I'm running late" button and a text "Rebuild my day" button.

FORM: Owner-pinned editorial stats page (sample screen), translated to a planner;
position 1. concept-seed ran after the build (operate mode); its assignment was not
adopted because the owner pinned the world, which overrides the roll. seed:22b0b40a26e1757e

Signature interaction: the rebuild proposal sheet sets each change as an
editorial before/after line, old time struck through, new time in crimson, with
the reason beneath; Apply, then a snackbar with Undo.

FINISH: unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance

## Implemented extension: real Today

The app's completed-setup route observes the encrypted saved day and settings.
The local clock supplies the date, current activity, countdown and next item;
the view refreshes every 15 seconds. This route is not labelled as a sample.
Loading, storage failure with Retry, routine selection and generation review
are explicit states. Overnight days stay active until their saved boundary;
expired days roll over through the repository.

The portrait timetable composition remains intact. On a wide, short window
(width at least 600 dp and height below 500 dp), the hero and progress stats
share a row in a 1.5:1 width ratio, separated by whitespace. Progress stays
visible beside the hero before the schedule. This is a local composition
adaptation using the existing serif, warm paper/night schemes and hairlines;
it adds no system tokens or new visual world. Large text retains scrolling,
widened clock columns and stacked bottom actions.

Rebuild uses the saved approval preference (off for auto-apply by default).
Review presents before/after times and reasons; conflicts cannot be applied.
Applied actions offer snackbar Undo, and Undo last change remains available in
the header while the saved day permits it, including after reopening the app.
Undo and status changes use repository revision checks and exact saved history.

The block-action sheet lists only eligible actions. Start requires a planned
block and no other in-progress block; Done requires planned or in-progress.
Overrun belongs to in-progress blocks. Move later is limited to movable planned,
missed, dropped or unplaced blocks; Make fixed requires a movable planned block.
Skip is offered for planned, missed, dropped or unplaced blocks. Historical
states show a written explanation when no action applies. Selection and status
remain communicated in words, with skipped work in neutral ink.

## Review evidence and limits

The native finish review disposition is ship for this extension, after resolving
default rebuild approval, landscape progress visibility and action eligibility.
Emulator captures in `.impeccable/review/` cover Today light, dark, dark at 200%
text and dark landscape (`real-today-{light,dark,dark-200,dark-landscape}.png`).
Together with the five setup captures, all nine were reopened in the finish
review. No browser detector applies to this native surface and no shipping
raster assets were produced. DESIGN.md and `.impeccable/design.json` are
preserved. This evidence does not establish physical-device performance,
TalkBack behavior or completion of every Phase 1 acceptance criterion.
