# Consecutive failure and recovery

JIV-78 derives each cycle's failure series from canonical, closed `habit_periods`.
`CalculateFailureRecoveryUseCase` keeps the highest revision per period and orders
periods by start date. DAILY and LEGACY_WEEKDAYS count planned active days;
WEEKLY_TARGET counts a failed closed week once. Existing settlement rules exclude
paused, unplanned, and out-of-cycle dates. Pending and neutral outcomes do not
advance or break a series. Only FULL_SUCCESS clears it and unhides Jive.

| Failure | Mood directive | Points | Hidden |
| --- | --- | --- | --- |
| F1 | Mild deterioration | 0 penalty | No |
| F2 | Further deterioration | 0 penalty | No |
| F3 | Minimum (`JiveMood.DEVASTATED`) | One RESET | No |
| F4 | Minimum | No additional penalty | Yes |
| F5+ | Minimum | No additional reset | Yes |
| Full success | Gradual recovery | Existing +10 / +50 reward | No |

`FailureRecoveryPolicy` centralizes the thresholds. There are no negative point
adjustments for F1/F2. Pause, neutral Skip, and CONDITIONAL_SUCCESS neither restore
a hidden Jive nor grant a full reward.

## Persistence and correction audit

Room 7 to 8 adds `failure_effects` and `failure_reconciliations`. These are needed
to keep reset, hide, and restore receipts idempotent across retries, source
corrections, concurrent reads, and reopening the database. Existing source and
points tables retain their data. Migration creates empty failure audit tables;
the next source refresh reconstructs the state from canonical periods.

The source correction, period revision, points synchronization, effect receipts,
and reconciliation commit in one Room transaction. Reconciliation stores the
ordered source period IDs, revisions, outcomes, derived count/visibility, and
active effect IDs. SHA-256 of that source history is its stable signature.

Effect receipts retain their original trigger and revision. Reset/hide receipts
are reused when a corrected failure episode overlaps an episode already covered
by that receipt. The covered interval may expand; this prevents moving F3/F4
within a corrected series from causing another effect. A disjoint episode after
a full success can trigger a new reset. Restore receipts are keyed by the
successful period. Replaying a revision does not append another receipt.

If a correction removes the cause of an existing reset, the new reconciliation
marks that receipt inactive. Its historic RESET remains in the JIV-76 ledger.
No automatic refund recreates points from before the reset. Reinstating the
failure history reuses the same receipt and reset request ID. `active` describes
support in the current history; use `projection.hidden` for current visibility.

## JIV-76 integration

Automatic F3 resets use the existing ledger's reset operation with an idempotent
request `failure/<effect-id>`. The receipt exposes the corresponding ledger ID.
The reset cutoff is the trigger period's settlement date, preserving later awards
when historical periods are processed together. The shared reset helper advances
cursor epochs, clears contributions through the cutoff, and carries later ones
forward. Corrections through any existing reset cutoff remain suppressed.
Explicit resets retain their latest-observed-date cutoff and zero the current
balance. Captured reward rates, revision handling, and +10/+50 rewards remain.

## Contract for JIV-79

`ObserveFailureRecoveryUseCase` accepts a date flow and exposes the derived series,
visibility, mood directives, effect receipts, and reconciliation history per cycle.
The existing condition scorer still consumes its existing inputs. JIV-79 must
combine these directives with that scorer and render domain visibility, retaining
gradual recovery rather than assigning maximum mood after one full success.
JIV-78 introduces no mood metric, energy/sleepiness scoring, or presentation change.
JIV-79 implements that integration as documented in
[period condition scoring](jive-period-condition.md).

The project has no persisted achievement or unlocked-inventory model yet. These
rules modify neither source habit history nor unrelated state and do not invent
an achievement/inventory subsystem. The existing locally observed settlement
boundary remains authoritative, including its device-clock limitations.
