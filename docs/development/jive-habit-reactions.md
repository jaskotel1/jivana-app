# Habit completion reactions

## Existing write and observation paths

Habit completion and corrections use the same desired-state command.
`SetHabitCompletionUseCase` calls `HabitHistoryRepository.setHabitCompletedWithSchedule`
to materialize matching day-based plans through the requested date when needed.
The existing `setHabitCompleted` entry point requires a materialized plan for
day-based schedules and keeps its `UNSCHEDULED` result for a missing plan.

`RoomHabitHistoryRepository` reads the habit, cycle, pauses, schedule and observation
boundary inside the write transaction. Domain validation reuses the cycle calendar
and weekday rules. The 60th active day is inclusive. A pause excludes dates from
its start through the day before resume and shifts the date of the 60th active day. Earlier
eligible dates remain editable during an open pause, including settled daily and
weekly periods. Weekly targets allow one completion on each eligible active day.

`COMPLETED` and `ARCHIVED` reject both addition and removal. Cycle status uses the
later of today and the persisted observation date. Future dates use the current
local date, even after a clock or time-zone change. Legacy plans without a habit
definition and migrated habits without a cycle retain their existing eligibility
rules. Once a cycle exists, a plan or completion predating its actual start
remains readable and cannot be changed through the completion command.

Validation precedes schedule generation, cursor advancement, cycle observation
and settlement. All changes commit in one Room transaction. A failure during
materialization, write or settlement rolls back the transaction. Existing
settlement, point revisions and failure reconciliation handle accepted
corrections, including historical RESET without refund. A Skip and a completion
can coexist on the same eligible date. A completion counts toward success and
leaves the Skip and its allowance usage in place. Undo exposes the retained Skip
again. JIV-131 uses the existing Room version 8 schema.

Room history flows through `ObserveJiveConditionUseCase` and `JiveConditionScorer`
to `JiveConditionViewModel`, then `JiveConditionController.condition`.
`MainActivity` passes the condition through navigation to Home.
`JiveVisualStateResolver` maps Mood, Energy and Sleepiness into visual targets and
continues to ignore the legacy `JiveCondition.reaction` field.

## Event path

The DAO reports whether the requested state changed. The composite habit/date
key and `INSERT IGNORE` distinguish a new completion from an idempotent repeat,
including concurrent writes. After the transaction returns successfully,
the existing repository publishes a notification on the shared, in-memory
`HabitCompletionEvents` instance. Failed or rolled-back writes, duplicate writes,
undo, scheduling, check-ins and history reads do not emit completion events.
Undo followed by completion is a new completion and celebrates again.

`HabitCompletionEvents` uses `SharedFlow<Unit>` with `replay = 0`, one extra buffer
slot and `DROP_OLDEST`. Notifications do not suspend database writes, survive a
process restart, or accumulate while there is no collector. A slow collector can
coalesce a burst to the most recent notification.

`JiveConditionController.reactions` maps live completions to the existing
`JiveReaction.CELEBRATING`. `JiveConditionViewModel` exposes that separate flow;
Activity and navigation pass it through Home to `JiveHomeCharacter`. No reaction
is written to `StateFlow<JiveCondition>`, Room, or saved UI state.

The character collects only while its navigation entry is RESUMED. Notifications
received while Home is absent/inactive are discarded, with no replay on navigation,
recreation or resume. An already running animation pauses with the existing clock
and continues when the same composition resumes.

## Playback

`JiveAnimator.react(CELEBRATING)` starts the existing HAPPY jump (1.1 seconds).
A second completion restarts from the displayed pose, without a playback queue.
The jump envelope temporarily blends toward the positive, awake celebration pose,
so severe sadness, exhaustion or sleep cannot hide the reaction. Its influence
fades back to zero at the end. Condition targets keep updating throughout playback;
the existing automatic transition to IDLE reveals the latest condition.

`JiveAnimationClock` remains the only playback clock. No wall-clock delays, extra
frame loops or changes to condition scoring are needed. When system animations
are disabled, new reactions are ignored and a running reaction is cleared to its
resting condition; enabling animations does not replay it.

## Verification

Unit tests cover successful versus failed/duplicate writes, repeated events,
condition independence, no replay, positive playback in extreme conditions,
condition updates during playback, smooth restart and disabled animations.
Room instrumentation verifies actual insert/undo/duplicate behavior. Compose
instrumentation connects Room events to the character and verifies visible
celebration, return to condition, inactivity, resume and absence of replay.
