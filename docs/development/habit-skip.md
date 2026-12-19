# Cycle Skip and Pause allowances

JIV-58 records a neutral allowance independently of habit completions.
JIV-132 snapshots the Skip and Pause limits when a cycle is created.

## Changing limits for future cycles

Edit `HabitCyclePolicyDefaults.newCycle` in
[`HabitCyclePolicySnapshot.kt`](../../app/src/main/java/com/uniccomj/jivana/domain/model/HabitCyclePolicySnapshot.kt).
The initial configuration is three neutral Skip units and two pause starts.
Both limits accept zero and reject negative values.

`HabitModule` supplies the configuration to habit creation and explicit first-cycle
creation. Both paths use the same insert and store the two values in `habit_cycles`
with the cycle ID. A retry returns the saved cycle with its original limits.
An existing habit without a cycle captures the current configuration when the
user explicitly starts its first cycle. Pause and resume update pause rows.
Archiving updates only the cycle's archive date.

Room migration 8 to 9 adds the two non-null columns and pins the historical SQL
defaults to Skip 3 and Pause 2 for every existing cycle. These defaults belong
to the migration and schema. New inserts explicitly supply the effective values.
The migration leaves existing IDs, histories, revisions, observation dates,
point events and failure records intact.

## Units and corrections

A daily or legacy weekday obligation has one unit. A weekly period has units
from one through its prorated effective target. Each unit has a stable identity
formed from the cycle ID, period start date, and unit number.

Weekly targets use the JIV-57 active calendar and round up before applying Skip.
Actual completions reaching that target produce full success. Reaching only the
reduced target produces conditional success after settlement. An open period is
pending. Paused and unplanned dates have no applicable obligation.

The append-only `habit_skip_changes` table records enabled and disabled states
with globally unique request IDs. The last event for a unit determines whether
it consumes allowance. Retrying an earlier request after undo leaves the undo
intact. Undo frees one unit. Full success keeps an existing Skip until explicit
undo. Room transactions serialize allowance checks, events, and result changes.

The Home panel acts on the current eligible period and lists active Skips for
undo. The repository also accepts explicit corrections for earlier eligible
periods while the same cycle is active. Archived and completed cycles reject
changes. New uses during a pause are rejected. A pause that would invalidate an
existing Skip is rejected until the user undoes that Skip.

The UI reads the full allowance, usage, remaining units and action permissions
from the cycle state. Both actions reject new uses at the limit. An eligible
undo releases a Skip unit, including during a pause and with an exhausted
allowance. Resume closes the existing pause, including when all starts have
been used. A same-day resume still counts as a used pause start.
The repositories re-evaluate the same permissions in the write transaction.

## Settlement and time

`habit_periods` stores closed daily and weekly results under stable period keys.
Reads insert missing settlements and retain existing ones. Explicit completion
or Skip corrections update the affected period and increment its revision.
`habit_cycle_observations` retains the latest observed local date. Rolling the
device clock back retains closed results, used allowance, and cycle completion
restrictions. Pause and resume also respect this recorded date.

This is a local safeguard based on dates the app has observed. A future device
date can advance the saved boundary. A trusted clock and recovery from an
incorrect future boundary require separate product decisions.

## Room and scoring

Migration 5 to 6 adds the three tables and keeps existing habits, cycles, pauses,
plans, completions, and interactions. Empty Skip history is migrated without
inventing prior uses or prior settlement events.

Daily and legacy neutral skips remove the missed obligation from the existing
Jive performance input. A real completion for that date still contributes its
actual performance. Weekly outcomes expose conditional success separately.
Skip changes emit no completion reactions. Period settlement reads saved Skip
events and the same cycle snapshot used by validation. Full success rewards,
point revisions, historical RESET and Jive recovery keep their existing rules.

## Product regularity streak

The [approved regularity rules](../product/JIVANA_MVP_EXPANSION_SPEC.md#seria-regularności)
apply to Progress, achievements and the future streak ranking. Full success adds
one unit. Neutral Skip and conditional success preserve the current streak
without adding a unit. Pause freezes the streak and failure breaks it. A Skip
creates no points or actual completions. A completion the user separately logs
still counts as actual work.
