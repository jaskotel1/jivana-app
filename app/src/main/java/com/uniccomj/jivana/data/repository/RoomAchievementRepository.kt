package com.uniccomj.jivana.data.repository

import com.uniccomj.jivana.data.local.database.JivanaDatabase
import com.uniccomj.jivana.data.local.entity.AchievementClosureEntity
import com.uniccomj.jivana.data.local.entity.AchievementHomePresentationEntity
import com.uniccomj.jivana.data.local.entity.AchievementRecordEntity
import com.uniccomj.jivana.data.local.entity.LocalProfileId
import com.uniccomj.jivana.domain.model.AchievementBadge
import com.uniccomj.jivana.domain.model.AchievementCollection
import com.uniccomj.jivana.domain.model.AchievementKey
import com.uniccomj.jivana.domain.model.AchievementOrigin
import com.uniccomj.jivana.domain.model.AchievementProof
import com.uniccomj.jivana.domain.model.AchievementRecord
import com.uniccomj.jivana.domain.repository.AchievementRepository
import com.uniccomj.jivana.domain.time.BusinessTime
import com.uniccomj.jivana.domain.usecase.AchievementDecision
import com.uniccomj.jivana.domain.usecase.AchievementEvaluation
import com.uniccomj.jivana.domain.usecase.EvaluateAchievements
import com.uniccomj.jivana.domain.usecase.readyAt
import com.uniccomj.jivana.domain.usecase.resolveAchievement
import java.time.Instant
import java.time.LocalDate
import java.time.ZonedDateTime
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch

@Singleton
@OptIn(ExperimentalCoroutinesApi::class)
internal class RoomAchievementRepository @Inject constructor(
    private val database: JivanaDatabase,
    private val time: BusinessTime,
    private val evaluate: EvaluateAchievements
) : AchievementRepository {
    private val dao get() = database.achievementDao()
    private val reader = AchievementHistoryReader(database)

    override fun observe() = flow {
        coroutineScope {
            val signals = Channel<Unit>(Channel.CONFLATED)
            launch {
                merge(
                    database.invalidationTracker.createFlow(
                        "habits", "habit_cycles", "habit_cycle_pauses", "habit_schedules",
                        "habit_completions", "cycle_completions", "habit_periods",
                        "cycle_finalizations", "achievement_sources", "achievement_records"
                    ).map { },
                    time.changes.map { }
                ).collect { signals.send(Unit) }
            }
            signals.receive()
            while (true) {
                val evaluatedAt = time.clock.instant().atZone(time.clock.zone)
                val snapshot = database.withBusinessTime(time) {
                    reconcile(time.clock.instant().atZone(time.clock.zone))
                }
                emit(snapshot.collection)
                time.clock.awaitHomeSnapshotRefresh(evaluatedAt, snapshot.refreshAt, signals)
            }
        }
    }.distinctUntilChanged()

    private suspend fun reconcile(now: ZonedDateTime): TimedCollection {
        val today = now.toLocalDate()
        val previousClosure = dao.closure(LocalProfileId)
        val profileClosure = database.habitCapacityDao().profile(
            LocalProfileId
        )?.closedThroughEpochDay
        val closed = maxOf(
            today.toEpochDay() - 1,
            previousClosure?.throughEpochDay ?: Long.MIN_VALUE,
            profileClosure ?: Long.MIN_VALUE
        )
        if (previousClosure?.throughEpochDay != closed) {
            dao.saveClosure(
                AchievementClosureEntity(
                    LocalProfileId,
                    closed,
                    previousClosure?.historyThroughEpochDay ?: closed
                )
            )
        }
        val history = reader.read(today, LocalDate.ofEpochDay(closed))
        val before = dao.records(LocalProfileId).mapNotNull { row ->
            row.key()?.let { it to row }
        }.toMap()
        val candidates = before.filterValues { it.earnedAt == null }
        val evaluation = evaluate(history, candidates.mapValues { it.value.proofKeys.split('\n') })
        val result = evaluateRecords(evaluation, before, now, history.closedThrough)
        for ((key, _) in candidates) {
            if (key !in result.rows) dao.discardCandidate(LocalProfileId, key.badge.id, key.scope)
        }
        val changed = result.rows.filter { (key, value) -> before[key] != value }.values
        if (changed.isNotEmpty()) dao.save(changed.toList())
        val records = result.rows.map { (key, row) ->
            AchievementRecord(
                key,
                history.names[key.scope],
                row.earnedAt?.let(Instant::ofEpochMilli),
                row.homeNotice,
                row.newGrant
            )
        }
        return TimedCollection(
            AchievementCollection(records, evaluation.map { it.progress }, today),
            result.refreshAt
        )
    }

    private suspend fun evaluateRecords(
        evaluations: List<AchievementEvaluation>,
        before: Map<AchievementKey, AchievementRecordEntity>,
        now: ZonedDateTime,
        closed: LocalDate
    ): RecordUpdates {
        val rows = before.filterValues { it.earnedAt != null }.toMutableMap()
        val timestamp = now.toInstant()
        var refresh = now.toLocalDate().plusDays(1).atStartOfDay(now.zone).toInstant()
        val presented = dao.homePresentations(LocalProfileId).mapTo(hashSetOf()) {
            it.badgeId to
                it.scopeKey
        }
        for (evaluation in evaluations.filterNot { it.progress.key in rows }) {
            val key = evaluation.progress.key
            val proof = evaluation.proof ?: continue
            val existing = before[key]
            val stable = existing?.takeIf { it.proofKeys == proof.keys.joinToString("\n") }
            val decision =
                resolveAchievement(
                    key.badge.metric,
                    proof,
                    stable?.candidateAt?.let(Instant::ofEpochMilli),
                    timestamp,
                    closed
                )
            val row = decision.toEntity(
                key,
                proof,
                stable,
                (key.badge.id to key.scope) in presented
            )
            rows[key] = row
            if (decision.earnedAt == null && proof.lastDate <= closed) {
                refresh = minOf(refresh, proof.readyAt(decision.candidateAt))
            }
        }
        return RecordUpdates(rows, refresh)
    }

    override suspend fun acknowledgeHomeNotice(keys: List<AchievementKey>) =
        database.withBusinessTime(time) {
            for (key in keys) {
                dao.markHomePresented(
                    AchievementHomePresentationEntity(LocalProfileId, key.badge.id, key.scope)
                )
                dao.acknowledgeHome(LocalProfileId, key.badge.id, key.scope)
            }
        }

    override suspend fun acknowledgeCollection(keys: List<AchievementKey>) =
        database.withBusinessTime(time) {
            for (key in keys) dao.acknowledgeCollection(LocalProfileId, key.badge.id, key.scope)
        }

    override fun observeCelebrations() = dao.observeCelebrations(LocalProfileId)
        .map { rows -> rows.mapNotNull { it.key() } }.distinctUntilChanged()

    override suspend fun acknowledgeCelebration(key: AchievementKey) {
        dao.acknowledgeCelebration(LocalProfileId, key.badge.id, key.scope)
    }

    private data class TimedCollection(
        val collection: AchievementCollection,
        val refreshAt: Instant
    )
    private data class RecordUpdates(
        val rows: Map<AchievementKey, AchievementRecordEntity>,
        val refreshAt: Instant
    )
}

private fun AchievementRecordEntity.key(): AchievementKey? =
    AchievementBadge.entries.find { it.id == badgeId }?.let { AchievementKey(it, scopeKey) }

private fun AchievementDecision.toEntity(
    key: AchievementKey,
    proof: AchievementProof,
    stable: AchievementRecordEntity?,
    homePresented: Boolean
): AchievementRecordEntity {
    val live = origin == AchievementOrigin.LIVE
    val earnedNow = earnedAt != null
    val announce =
        earnedNow && origin in setOf(AchievementOrigin.LIVE, AchievementOrigin.SETTLEMENT)
    return AchievementRecordEntity(
        LocalProfileId, key.badge.id, key.scope, 1, proof.keys.joinToString("\n"),
        proof.facts.joinToString("\n") {
            listOf(
                it.date,
                it.detail,
                it.source?.recordedAt ?: "",
                it.source?.origin ?: AchievementOrigin.HISTORY
            ).joinToString("\t")
        },
        origin.name, candidateAt.toEpochMilli(), earnedAt?.toEpochMilli(),
        !homePresented && (stable?.homeNotice == true || (live && !earnedNow)),
        announce, announce
    )
}
