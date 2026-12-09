package com.uniccomj.jivana.data.repository

import com.uniccomj.jivana.data.local.database.JivanaDatabase
import com.uniccomj.jivana.data.local.entity.FailureEffectEntity
import com.uniccomj.jivana.data.local.entity.FailureReconciliationEntity
import com.uniccomj.jivana.data.mapper.toDomain
import com.uniccomj.jivana.domain.model.FailureEffectEvent
import com.uniccomj.jivana.domain.model.FailureEffectKind
import com.uniccomj.jivana.domain.model.FailureEpisode
import com.uniccomj.jivana.domain.model.FailureReconciliation
import com.uniccomj.jivana.domain.model.FailureRecoveryPolicy
import com.uniccomj.jivana.domain.model.FailureRecoveryProjection
import com.uniccomj.jivana.domain.model.FailureRecoverySnapshot
import com.uniccomj.jivana.domain.model.FailureSourceRevision
import com.uniccomj.jivana.domain.model.HabitPeriod
import com.uniccomj.jivana.domain.model.HabitPeriodId
import com.uniccomj.jivana.domain.model.HabitPeriodOutcome
import com.uniccomj.jivana.domain.usecase.CalculateFailureRecoveryUseCase
import java.security.MessageDigest
import java.time.Instant
import java.time.LocalDate
import org.json.JSONArray

/** Reconciles business effects within the source settlement transaction. */
internal class FailureRecoveryPersistence(private val database: JivanaDatabase) {
    private val dao get() = database.failureRecoveryDao()
    private val policy = FailureRecoveryPolicy()

    suspend fun synchronize(cycleId: String, createdAt: Instant): FailureRecoverySnapshot {
        val periods = database.habitPeriodDao().periods(cycleId).map { it.toDomain() }
        val projection = CalculateFailureRecoveryUseCase(policy)(periods)
        val sourceHistory = JSONArray(
            periods.map {
                JSONArray(listOf<Any>(it.id.startDate.toString(), it.revision, it.outcome.name))
            }
        ).toString()
        val signature = fingerprint(sourceHistory)
        var reconciliation = dao.reconciliation(cycleId, signature)
        if (reconciliation == null) {
            val active = reconcileEffects(cycleId, projection, createdAt)
            reconciliation = FailureReconciliationEntity(
                cycleId = cycleId,
                signature = signature,
                sourceHistory = sourceHistory,
                createdAtEpochMillis = createdAt.toEpochMilli(),
                consecutiveFailures = projection.consecutiveFailures,
                hidden = projection.hidden,
                activeEffectIds = JSONArray(active.toList()).toString()
            )
            dao.insertReconciliation(reconciliation)
        }
        val activeIds = effectIds(reconciliation.activeEffectIds)
        return FailureRecoverySnapshot(
            cycleId,
            projection,
            dao.effects(cycleId).map { effect ->
                FailureEffectEvent(
                    effect.id,
                    effect.kind,
                    HabitPeriodId(cycleId, LocalDate.ofEpochDay(effect.triggerEpochDay)),
                    effect.sourceRevision,
                    Instant.ofEpochMilli(effect.createdAtEpochMillis),
                    effect.id in activeIds,
                    "reset/failure/${effect.id}".takeIf {
                        effect.kind ==
                            FailureEffectKind.RESET_POINTS
                    }
                )
            },
            dao.reconciliations(cycleId).map {
                FailureReconciliation(
                    it.signature,
                    Instant.ofEpochMilli(it.createdAtEpochMillis),
                    it.consecutiveFailures,
                    it.hidden,
                    effectIds(it.activeEffectIds),
                    sourceRevisions(cycleId, it.sourceHistory)
                )
            }
        )
    }

    private suspend fun reconcileEffects(
        cycleId: String,
        projection: FailureRecoveryProjection,
        createdAt: Instant
    ): Set<String> {
        val active = mutableSetOf<String>()
        for (episode in projection.episodes) {
            for ((kind, trigger) in episodeTriggers(episode)) {
                val effect = recordEffect(cycleId, episode, kind, trigger, createdAt)
                active += effect.id
                if (kind == FailureEffectKind.RESET_POINTS) {
                    CyclePointsPersistence(database).reset(
                        cycleId,
                        "failure/${effect.id}",
                        checkNotNull(trigger.settledOn).toEpochDay(),
                        createdAt
                    )
                }
            }
        }
        return active
    }

    private fun episodeTriggers(
        episode: FailureEpisode
    ): List<Pair<FailureEffectKind, HabitPeriod>> = listOfNotNull(
        episode.failures.getOrNull(policy.resetAfter - 1)?.let {
            FailureEffectKind.RESET_POINTS to
                it
        },
        episode.failures.getOrNull(policy.hideAfter - 1)?.let { FailureEffectKind.HIDE to it },
        episode.recoveredBy?.takeIf { episode.failures.size >= policy.hideAfter }
            ?.let { FailureEffectKind.RESTORE to it }
    )

    private suspend fun recordEffect(
        cycleId: String,
        episode: FailureEpisode,
        kind: FailureEffectKind,
        trigger: HabitPeriod,
        createdAt: Instant
    ): FailureEffectEntity {
        val first = episode.failures.first().id.startDate.toEpochDay()
        val last = episode.failures.last().id.startDate.toEpochDay()
        val existing = dao.effects(cycleId).firstOrNull {
            it.kind == kind && if (kind == FailureEffectKind.RESTORE) {
                it.triggerEpochDay == trigger.id.startDate.toEpochDay()
            } else {
                it.firstFailureEpochDay <= last && it.lastFailureEpochDay >= first
            }
        }
        val effect = existing?.copy(
            firstFailureEpochDay = minOf(first, existing.firstFailureEpochDay),
            lastFailureEpochDay = maxOf(last, existing.lastFailureEpochDay)
        ) ?: FailureEffectEntity(
            id = "$cycleId/$kind/${trigger.id.startDate}",
            cycleId = cycleId,
            kind = kind,
            triggerEpochDay = trigger.id.startDate.toEpochDay(),
            sourceRevision = trigger.revision,
            createdAtEpochMillis = createdAt.toEpochMilli(),
            firstFailureEpochDay = first,
            lastFailureEpochDay = last
        )
        when {
            existing == null -> dao.insertEffect(effect)
            existing != effect -> dao.updateCoverage(effect)
        }
        return effect
    }

    private fun fingerprint(source: String): String =
        MessageDigest.getInstance("SHA-256").digest(source.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    private fun sourceRevisions(cycleId: String, json: String): List<FailureSourceRevision> {
        val array = JSONArray(json)
        return (0 until array.length()).map {
            val row = array.getJSONArray(it)
            FailureSourceRevision(
                HabitPeriodId(cycleId, LocalDate.parse(row.getString(0))),
                row.getInt(1),
                HabitPeriodOutcome.valueOf(row.getString(2))
            )
        }
    }

    private fun effectIds(json: String): Set<String> {
        val array = JSONArray(json)
        return (0 until array.length()).map { array.getString(it) }.toSet()
    }
}
