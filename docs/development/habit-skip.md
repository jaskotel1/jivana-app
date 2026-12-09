# Cycle Skip

JIV-58 records a neutral allowance independently of habit completions.
The default policy allows three units per cycle and rejects excess use.
`HabitSkipPolicy` configures this allowance and explicitly names the excess policy.
The default rejection is an MVP choice that can be reviewed as the product evolves.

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
Skip changes emit no completion reactions. Future cycle points and period-based
Jive integrations can consume the persisted results and revisions.
