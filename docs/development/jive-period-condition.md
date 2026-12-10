# Period outcomes and Jive condition

JIV-79 connects JIV-78 to the existing condition pipeline. The owner approved
aggregation and mood ceilings on 2026-12-10; the decision is also recorded in
[JIV-79](https://linear.app/jivana/issue/JIV-79/integrate-period-outcomes-with-jive-condition-scoring).

## Data flow and sources of truth

Previously, `ObserveJiveConditionUseCase` ensured schedules, observed an optimized
list of daily performance, and passed it to `JiveConditionScorer`. The controller
published the resulting condition to Home and the existing visual resolver.
That daily list could not represent a pending weekly obligation or retain a
failure series independently of activity-history truncation.

```mermaid
flowchart TD
  Write[SetHabitCompletionUseCase] --> Transaction[Room source transaction]
  Transaction --> Periods[Canonical period revisions]
  Periods --> Ledger[JIV-76 points and JIV-78 effect audit]
  Transaction --> Event[Live completion notification after commit]
  Event --> Reactions[Existing controller reaction flow]
  Refresh[EnsureHabitSchedulesUseCase] --> Snapshot[Atomic scoring snapshot]
  Periods --> Snapshot
  Activity[Actual activity and daily obligations] --> Snapshot
  Snapshot --> Scorer[Existing energy and sleepiness scorer]
  Snapshot --> Adapter[Period mood and visibility adapter]
  Scorer --> Adapter
  Adapter --> Controller[JiveConditionController]
  Controller --> Home[Home visibility and existing renderer]
  Reactions --> Home
```

`HabitHistoryRepository.observeJiveScoringSnapshot` is the production read contract.
Room refreshes period results, points, and failure effects, reads cycle calendars,
and reads both the optimized activity boundary and its rows inside one transaction.
Concurrent corrections therefore cannot combine activity from one revision with
period mood or visibility from another. Invalidation includes definitions, pauses,
Skip, completions, schedules, interactions, and canonical periods. The existing
late-creation schedule catch-up/reload protection remains in the observation use case.

The immutable snapshot contains activity plus per-cycle JIV-78 projections. It
does not introduce another stored Jive state. Room remains version 8; no migration
or change to ledger/reset semantics is required.

## Mood ceilings and aggregation

The adapter uses the existing rolling mood window and thresholds over closed
periods: FULL_SUCCESS contributes 1, FAILURE contributes 0. Pending, conditional,
and neutral results do not contribute a mood scoring observation. A weekly result
is one mood observation, with no synthetic physical activity. Empty period history
has the existing NEUTRAL default.

The approved ceiling hierarchy uses existing domain states:

`DEVASTATED → VERY_SAD → SAD → NEUTRAL → HAPPY → VERY_HAPPY → ECSTATIC`.

- F1 limits the ceiling to SAD; F2 to VERY_SAD; F3+ to DEVASTATED.
- A deterioration directive can only lower the existing ceiling. It cannot improve
  a worse result. In particular, an already low rolling score can remain below SAD at F1.
- Each closed FULL_SUCCESS raises the ceiling by one existing level, capped at
  ECSTATIC. The effective mood is the lower of that ceiling and the existing
  rolling scoring result. After F4, six full successes can traverse all six levels
  back from DEVASTATED to ECSTATIC if the rolling score permits it.
- CONDITIONAL_SUCCESS, neutral Skip, Pause, Resume, and PENDING leave the ceiling
  unchanged. Weekly individual executions cannot raise the ceiling before settlement.
- Replaying the current canonical history recomputes the ceiling from scratch;
  repeated observation never adds recovery steps. Corrections use JIV-78's current
  chronological projection and retain its reset reconciliation semantics.

Cycles qualify only while ACTIVE or PAUSED according to `HabitCycleCalendar` and
`progressOn`. Archived, completed, and future cycles do not participate. Paused
cycles retain their old series and ceiling, including across restart or long pauses.
The most restrictive qualifying mood wins without adding penalties. Any qualifying
F4+ hides Jive; a full success restores only its own cycle. Visibility returns when
no qualifying cycle remains hidden. Results are independent of cycle read order.
With no qualifying cycle the original activity-based condition passes through,
without automatically maximizing mood, energy, or sleepiness.

Multiple-source aggregation supports coherent reads and historical/imported data;
the existing limit of one active habit is unchanged.

## Activity, optimization, reactions, and presentation

Energy and sleepiness retain the existing scorer, thresholds, recovery windows,
and semantic hierarchy. Daily and legacy obligations retain their existing query
semantics, excluding paused and neutral skipped dates. Actual WEEKLY_TARGET
completion dates now enter the same activity query once per habit/date. Days with
no assigned weekly obligation do not become daily failures, and weekly settlement
does not create another activity row. A long pause causes neither deterioration
nor regeneration by itself.

The same normalized activity CTE is used in the optimization boundary and row
query. The historical `observeDailyPerformance` API retains its original contract;
weekly executions are enabled explicitly for the new scoring snapshot. The proven
recovery/saturation sequence boundaries remain; there is no
calendar window of the last N days. Complete canonical period projections are
read independently, so truncating old activity cannot lose F1/F2 before a long
pause. Each cycle has at most 60 active-day periods (or its weekly equivalents).
The retained activity suffix is unchanged for legacy-only histories. The SQL
boundary still examines the eligible source history, as before.

Only a newly inserted real completion emits the existing live reaction after
commit. Duplicate writes, undo, Skip, Pause, Resume, catch-up, and observation
emit none. Undo followed by a new completion follows the existing reaction rule.
Room settlement and scoring never emit animation events or modify points directly.

`JiveCondition.hidden` reaches Home through the existing ViewModel/controller.
Home renders the existing localized hidden-state text in the character container
and removes the character while hidden. Returning uses the existing renderer.
There is no reaction collector while the character is absent, and the live
notification flow has no replay. Assets, visual resolver, animator, timing, and
transitions are unchanged.

The existing locally observed settlement boundary remains authoritative. Handling
incorrect future device dates is still a separate product decision.
