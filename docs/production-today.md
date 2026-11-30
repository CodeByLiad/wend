# First-day setup and saved Today

This integration replaces the app shell's synthetic day/clock with production
repositories and the local system clock. It implements a first-day subset of F1
and the saved-data/approval/undo parts of F2/F4. It does not claim all of Phase 1:
permission and battery flows, reminders, the full routine/activity editor,
trackers, reports and settings screens are subsequent work.

## Setup and persistence

The short first-run form asks wake time, bedtime (with an explicit after-midnight
option), whether today is a workday and accountability style. Defaults can be
chosen in one action; workday defaults follow the local weekday. All form state
lives in its ViewModel and survives Activity recreation. Times use explicit
24-hour entry; wake may be off-grid, bedtime must use five-minute steps.

Workday/weekend starter templates use fresh UUIDs and resource-backed names.
The initial whole-day plan is generated from the entered wake time, including
earlier planned activities rather than pretending the user completed them.
An infeasible or missed starter draft needs explicit acceptance. No model,
account or permission is required for this implemented first-day path.

OnboardingRepository commits routines, their first dated day and completed user
settings in one Room transaction. Cancellation/rejection writes no partial setup;
a late save conflict rolls everything back. Existing data is preserved. The
production app uses Hilt and the lazy SQLCipher factory; database errors show a
retry path and never replace or delete an unreadable database automatically.

## Today and command approval

Today observes the saved day and settings. The clock refreshes presentation;
it does not rewrite planned times. Missing dates use a single matching routine,
or ask for an explicit choice when there is not a unique match. A routine edit
never silently regenerates a date that already exists.

All planned-time changes go through ScheduleRepository previews and the pure
engine. Rebuilds wait for approval by default even when only one block or only
wake/bedtime changes. Structured summaries show block effects/reasons and day
bounds, without AI. Auto-apply is honored only for OK proposals; infeasible
attempts still need review. Explicit direct Skip/Make fixed and status-only
Start/Done do not add a second confirmation.

Reviewed requests keep their captured command, now and engine settings so Apply
means the concrete plan shown. Revision/snapshot checks reject stale data and
recompute the original request inside the transaction. Start/Done change status
only. Persistent header Undo remains available after transient feedback and after
a process restart, restoring the exact previous Day.

Menus follow engine preconditions: fixed planned blocks cannot use Move;
Overrun remains available for every in-progress kind. Dormant fixed rows offer
Options rather than an invalid retry. A second Start is hidden while another
activity is in progress. Historical blocks do not offer unsupported mutations.

## Overnight boundary

Rollover is a logged status-only transaction. A previous date stays active until
the later of its bedtime and the last PLANNED/IN_PROGRESS interval's end, so an
explicitly approved overnight extension is not discarded at the original bedtime.
Dormant display intervals and already completed activities do not extend this
boundary. Once the boundary is reached, unfinished blocks become MISSED without
changing any planned field. The app then selects the current calendar date.
This is an application-level implementation choice; the engine still reads no
clock and changes no schedule outside commands.

## Manual verification steps

Use an isolated emulator with synthetic data, not a personal profile:

1. Install the FOSS debug APK. Enter times or choose Use defaults. Confirm a
   filled Today with the actual date/time and no Sample day label.
2. Tap an activity. Confirm Done/remaining counts update and header Undo appears.
   Force-stop and reopen: completion and Undo must remain. Undo must restore the
   original count and intervals.
3. Choose running late, then a delay. Confirm the proposal shows old/new intervals
   and any wake/bedtime change. Keep current plan must retain the saved intervals;
   Apply must save the displayed attempt and offer persistent Undo.
4. Check fixed planned/dormant and in-progress action eligibility against the
   engine table; specifically no fixed Move/retry and no in-progress Skip.
5. Inspect setup and Today in light/dark, 200% text and phone landscape. Setup
   actions remain reachable by scrolling. Landscape Today places progress beside
   the hero; portrait hierarchy and the existing design system remain intact.

Automated tests cover recurrence, setup validation, atomic persistence/rollback,
exact history/undo, stale approvals, overnight boundaries, default approval and
menu eligibility. Exact commands/results and the UI review verdict are recorded
in HANDOFF.md when this integration is committed. Emulator results do not qualify
phone startup/rendering performance, reminders, model tiers or TalkBack behavior.
