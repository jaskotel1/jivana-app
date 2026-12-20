# Home Stage 2 data contract

JIV-88 exposes `HomeHabitSnapshotRepository` for JIV-85 Stage 2. `observe()` emits completed Room transactions. Supply refresh signals on resume, date changes and timezone changes. Each refresh uses one local date and reads the selected card's possible inputs alongside all other non-archived habits, capacity and global Jive condition. Errors propagate as errors. An empty list means the transaction completed and there are no available habits.

Store the selected habit ID in the Home integration. Resolve it with `HomeHabitSnapshot.resolveSelection`, then use the selected item's habit ID and current cycle ID for commands. On losing the selected habit the first remaining item wins. Room 12 stores creation order independently of dates and cycle continuation. Migration orders old records by their original start date and ID because those versions did not record creation order.

The cycle card exposes real completion dates, current and settled periods, progress, the ledger balance, finalization and Pause/Skip caps and permissions. Completion eligibility is available for a requested date. Continue to validate commands in the write transaction, including corrections and stale context. Profile capacity and pending grants come from the same observation. Acknowledge only grants actually presented. `HabitCapacityAvailability` remains disabled for multiple habits in the app.

## Condition and RETURN

JIV-79 still determines global condition. A routine settlement compares the canonical hidden cycles before writing periods, after applying results with their prior eligibility, and after finalization. A single previously hiding cycle must have a newly inserted FULL_SUCCESS linked to its active RESTORE. If two cycles both need to recover in the same commit, the snapshot contains the resulting visibility without a proof. A change caused by correction or archival cannot create a proof. Older audit entries survive migration without being backfilled as new RETURN events.

Keep one `HomeJiveReturnSession` per Home visit. Its first snapshot establishes the baseline and later snapshots can yield a fresh proof once. Keep the chosen text in the presentation until the next eligible message, context change, HIDDEN or departure. Stage 2 gives global HIDDEN and verified RETURN priority in the single bubble. A final success may produce RETURN while its card shows the finalized 60/60 result. The selected habit may differ from the source of the global proof.

JIV-81 uses the selected cycle's schedule, completion dates, current period and failure series. JIV-83 uses the semantic event, source IDs, proof sequence and global condition for deterministic localized text. The existing Home screen, Jive renderer, animations and localization are outside this data contract.
