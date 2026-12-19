# Cycle points ledger

JIV-76 consumes the saved period results and revisions introduced by JIV-58.
`CyclePointsPolicy` holds the approved MVP v2.3 configuration.

| Result | Reward |
| --- | --- |
| DAILY full success | 10 |
| LEGACY_WEEKDAYS full success on a planned day | 10 |
| WEEKLY_TARGET full success | 50 |
| Conditional success, failure, pending, or no active obligation | 0 |

The weekly rate is fixed for targets 1–7, partial weeks, and overachievement.
A period captures its full-success rate on first processing, including when its
initial outcome is neutral. Later revisions use that captured rate. A future
balance configuration applies to newly processed periods.

## Storage and atomic updates

Room 6 to 7 adds three tables.

- `cycle_points_events` is an append-only event ledger with stable IDs,
  operation type, signed delta, cycle ID, optional period and source revision,
  source outcome, reset epoch, and creation timestamp.
- `cycle_points_periods` tracks the latest consumed revision, captured full
  reward, credited contribution, and reset epoch for each period.
- `cycle_points_epochs` stores the latest reset epoch and its settlement cutoff.

The current balance is the sum of ledger deltas for that cycle. Events are ordered
by their insertion sequence, including when the device clock moves backward.
Unique event IDs and a unique cycle/period/revision key prevent duplicate processing.
Equal revisions are idempotent, and older revisions are ignored.

`HabitPeriodPersistence` synchronizes ledger events in the same transaction as
saved results. Completion and Skip corrections therefore commit their source
revision, cursor, and point adjustment together. A neutral source revision can
produce a zero-delta ADJUSTMENT, recording that it has been consumed.

## Reset semantics

A reset first synchronizes known closed results, appends a RESET event equal to
the negative balance, and starts a new epoch. Its request ID remains idempotent
after later awards. IDs reused for another cycle are rejected.

The cutoff is the latest observed local date of the cycle. Periods settled on or
before that date stay suppressed in subsequent epochs. Their later corrections
are recorded with zero contribution and cannot recreate points removed by reset.
Periods that settle after the cutoff can earn points, including a period that
was still pending when reset occurred.

Reset updates the points ledger and epoch. Source completions, Skip changes,
pauses, period outcomes, and revisions retain their history.

JIV-78 also uses this reset operation for F3, with the triggering settlement date
as cutoff. Later awards survive historical catch-up. The shared helper advances
cursors into the new epoch while preserving contributions after that cutoff.
See [failure recovery](failure-recovery.md) for receipt and reconciliation rules.

## Existing cycles and presentation

The migration creates empty ledger tables. First source refresh or an explicit
ledger read reconstructs points from canonical saved settlements in period order.
The same revision keys protect reconstruction from retries, concurrent reads,
and database reopen.

`ManageCyclePointsUseCase` exposes per-cycle observation, synchronization, and
explicit reset. Its snapshot contains balance, ordered history, last update,
epoch, and reset cutoff. The existing Home source refresh also synchronizes
points. Future presentation can consume the snapshot through the domain use case.

The ledger follows the locally persisted settlement boundary from JIV-58.
Incorrect future device dates can advance that boundary. Recovery or trusted
time requires a separate product decision.

## Profile currency and multiple cycles

JIV-76 continues to settle and reset the ledger identified by cycleId. A new
cycle for the same habit starts with its own ledger. Historical events, epochs
and reset cutoffs remain tied to their original cycle.

The future Jive Coins wallet and purchased items belong to the profile.
Durable achievements and profile ownership remain independent of cycle points
and failures. See [ADR 0002](../decisions/0002-separate-points-coins-and-environments.md)
for purchase boundaries and the separate economy approval gate.
