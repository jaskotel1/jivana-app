package com.uniccomj.jivana.presentation.message

import com.uniccomj.jivana.domain.model.HabitMotivation
import com.uniccomj.jivana.domain.model.HabitSchedule
import com.uniccomj.jivana.domain.model.HomeHabit
import com.uniccomj.jivana.domain.model.HomeHabitSnapshot
import com.uniccomj.jivana.domain.model.JiveCondition
import com.uniccomj.jivana.domain.model.JiveReturnEvidence
import com.uniccomj.jivana.domain.model.JiveSleepiness
import com.uniccomj.jivana.domain.model.MotivationContext
import com.uniccomj.jivana.domain.model.MotivationEvent
import com.uniccomj.jivana.domain.model.MotivationIntensity
import java.time.DayOfWeek
import java.time.LocalDate

data class JiveMessageSelection(
    val family: JiveMessageFamily,
    val index: Int,
    val date: LocalDate? = null
) {
    val variantId: String get() = "${family.name}/${index + 1}"
    val resourceId: Int get() = family.resources[index]
}

/** Sequence is the consumer's durable, strictly increasing order of confirmed occurrences. */
data class ConfirmedJiveMessage(
    val context: MotivationContext,
    val id: String,
    val sequence: Long,
    val completedDays: Int? = null
) {
    init {
        require(id.isNotBlank() && sequence >= 0)
        require(context.habitId != null && context.cycleId != null)
        require(context.event in confirmedEvents)
    }

    private companion object {
        val confirmedEvents = setOf(
            MotivationEvent.RECORDED,
            MotivationEvent.SKIP,
            MotivationEvent.RESUME,
            MotivationEvent.FULL_SUCCESS,
            MotivationEvent.CONDITIONAL_SUCCESS,
            MotivationEvent.FAILURE
        )
    }
}

@ConsistentCopyVisibility
data class JiveMessageRequest internal constructor(
    val default: JiveMessageSelection,
    internal val firstAllowed: Int = 0,
    val occurrence: ConfirmedJiveMessage? = null
)

object JiveMessageCatalog {
    /** A fresh proof must come from the caller's HomeJiveReturnSession for this observation. */
    fun home(
        snapshot: HomeHabitSnapshot,
        selectedHabitId: String?,
        freshReturn: JiveReturnEvidence? = null,
        confirmed: ConfirmedJiveMessage? = null,
        dayOff: Boolean = false
    ): JiveMessageRequest {
        val habit = snapshot.resolveSelection(selectedHabitId)
        val motivation = snapshot.selectedMotivation(selectedHabitId)
        val event = motivation.context.event
        return when {
            snapshot.condition.hidden -> fixed(
                if (event == MotivationEvent.PAUSED) {
                    JiveMessageFamily.HIDDEN_PAUSED
                } else {
                    JiveMessageFamily.HIDDEN
                }
            )

            freshReturn != null && freshReturn == snapshot.returnEvidence ->
                fixed(JiveMessageFamily.RETURN)

            event in lifecycleEvents -> standing(motivation, habit, snapshot.date, dayOff)

            confirmed != null && habit?.cycleId == confirmed.context.cycleId &&
                habit?.habitId == confirmed.context.habitId ->
                confirmedRequest(motivation, habit, snapshot.date, confirmed, dayOff)

            else -> standing(motivation, habit, snapshot.date, dayOff)
        }
    }

    fun jive(
        condition: JiveCondition,
        explainHidden: Boolean = false,
        hasHistory: Boolean = true
    ): JiveMessageSelection = when {
        condition.hidden && explainHidden -> JiveMessageFamily.JIVE_HIDDEN_EXPLANATION
        condition.hidden -> JiveMessageFamily.HIDDEN
        condition.sleepiness == JiveSleepiness.SLEEPING -> JiveMessageFamily.JIVE_SLEEPING
        !hasHistory -> JiveMessageFamily.EMPTY
        else -> JiveMessageFamily.JIVE_VISIBLE
    }.let { JiveMessageSelection(it, 0) }

    /** The caller first validates the intended cycle, period and delivery instant. */
    fun reminder(
        habit: HomeHabit,
        motivation: HabitMotivation,
        date: LocalDate
    ): JiveMessageSelection? {
        val sameCycle = motivation.context.habitId == habit.habitId &&
            motivation.context.cycleId == habit.cycleId
        return if (sameCycle && motivation.canPromptForGoalToday &&
            motivation.context.event == MotivationEvent.READY
        ) {
            standing(motivation, habit, date, false).default
        } else {
            null
        }
    }

    private fun confirmedRequest(
        motivation: HabitMotivation,
        habit: HomeHabit?,
        date: LocalDate,
        confirmed: ConfirmedJiveMessage,
        dayOff: Boolean
    ): JiveMessageRequest {
        val event = motivation.context.event
        val reachesTarget = confirmed.context.event == MotivationEvent.RECORDED &&
            event in reachedEvents && motivation.context.periodId == confirmed.context.periodId
        val context = if (reachesTarget) motivation.context else confirmed.context
        val selected = standing(motivation.copy(context = context), habit, date, dayOff)
        val withRecordedSteps = context.event == MotivationEvent.CONDITIONAL_SUCCESS &&
            (confirmed.completedDays ?: 0) > 0
        return selected.copy(
            firstAllowed = if (withRecordedSteps) 0 else selected.firstAllowed,
            occurrence = confirmed
        )
    }

    private fun standing(
        motivation: HabitMotivation,
        habit: HomeHabit?,
        date: LocalDate,
        dayOff: Boolean
    ): JiveMessageRequest {
        val context = motivation.context
        val cycle = habit?.currentCycle
        val schedule = cycle?.cycle?.schedule
        val startsOn = cycle?.cycle?.startDate ?: habit?.habit?.startDate
        val family = when (context.event) {
            MotivationEvent.READY -> readyFamily(
                context.intensity,
                date in cycle?.completedDates.orEmpty()
            )

            MotivationEvent.TARGET_REACHED -> targetFamily(schedule)

            MotivationEvent.SCHEDULED -> if (startsOn == null) {
                JiveMessageFamily.SCHEDULED
            } else {
                JiveMessageFamily.SCHEDULED_DATE
            }

            MotivationEvent.NO_OBLIGATION -> if (dayOff) {
                JiveMessageFamily.DAY_OFF
            } else {
                JiveMessageFamily.NO_OBLIGATION
            }

            else -> fixedFamilies.getValue(context.event)
        }
        val canActToday = habit != null && habit.completionRejection(date) == null &&
            date !in cycle?.completedDates.orEmpty()
        val firstAllowed = firstAllowedIndex(family, motivation, canActToday)
        val offset = periodOffset(context.periodId?.startDate, schedule)
        val seed = (context.cycleId ?: context.habitId).hashCode().toLong() + offset
        val index =
            firstAllowed +
                Math.floorMod(seed, (family.resources.size - firstAllowed).toLong()).toInt()
        val argument = startsOn.takeIf { family == JiveMessageFamily.SCHEDULED_DATE }
        return JiveMessageRequest(JiveMessageSelection(family, index, argument), firstAllowed)
    }

    fun fallback(family: JiveMessageFamily): JiveMessageSelection = JiveMessageSelection(
        when (family) {
            JiveMessageFamily.HIDDEN_PAUSED, JiveMessageFamily.JIVE_HIDDEN_EXPLANATION ->
                JiveMessageFamily.HIDDEN

            JiveMessageFamily.SCHEDULED_DATE -> JiveMessageFamily.SCHEDULED

            JiveMessageFamily.TARGET_DAILY,
            JiveMessageFamily.TARGET_WEEKLY -> JiveMessageFamily.TARGET

            JiveMessageFamily.DAY_OFF -> JiveMessageFamily.NO_OBLIGATION

            else -> family
        },
        if (family == JiveMessageFamily.UNREACHABLE ||
            family == JiveMessageFamily.CONDITIONAL_SUCCESS
        ) {
            1
        } else {
            0
        }
    )

    private fun periodOffset(period: LocalDate?, schedule: HabitSchedule?): Long {
        val day = period?.toEpochDay() ?: return 0L
        return if (schedule is HabitSchedule.WeeklyTarget) Math.floorDiv(day, DaysPerWeek) else day
    }

    private fun firstAllowedIndex(
        family: JiveMessageFamily,
        motivation: HabitMotivation,
        canActToday: Boolean
    ): Int = when (family) {
        JiveMessageFamily.TARGET_WEEKLY ->
            if (motivation.progress?.period?.endDate?.dayOfWeek == DayOfWeek.SUNDAY) 0 else 1

        JiveMessageFamily.UNREACHABLE -> if (canActToday) 0 else 1

        JiveMessageFamily.CONDITIONAL_SUCCESS -> 1

        else -> 0
    }

    private fun readyFamily(
        intensity: MotivationIntensity,
        recordedToday: Boolean
    ): JiveMessageFamily =
        if (recordedToday) JiveMessageFamily.TODAY_RECORDED else readyFamilies.getValue(intensity)

    private fun targetFamily(schedule: HabitSchedule?): JiveMessageFamily = when (schedule) {
        is HabitSchedule.WeeklyTarget -> JiveMessageFamily.TARGET_WEEKLY
        null -> JiveMessageFamily.TARGET
        else -> JiveMessageFamily.TARGET_DAILY
    }

    private fun fixed(family: JiveMessageFamily) =
        JiveMessageRequest(JiveMessageSelection(family, 0))

    private val lifecycleEvents = setOf(
        MotivationEvent.PAUSED,
        MotivationEvent.COMPLETED,
        MotivationEvent.EMPTY,
        MotivationEvent.SCHEDULED,
        MotivationEvent.NO_CYCLE
    )
    private val reachedEvents =
        setOf(MotivationEvent.TARGET_REACHED, MotivationEvent.SKIP_THRESHOLD_REACHED)
    private val readyFamilies = mapOf(
        MotivationIntensity.CALM to JiveMessageFamily.CALM,
        MotivationIntensity.WATCHFUL to JiveMessageFamily.WATCHFUL,
        MotivationIntensity.PUSHY to JiveMessageFamily.PUSHY,
        MotivationIntensity.ALARM to JiveMessageFamily.CALM
    )
    private val fixedFamilies = mapOf(
        MotivationEvent.EMPTY to JiveMessageFamily.EMPTY,
        MotivationEvent.NO_CYCLE to JiveMessageFamily.NO_CYCLE,
        MotivationEvent.PAUSED to JiveMessageFamily.PAUSED,
        MotivationEvent.COMPLETED to JiveMessageFamily.COMPLETED,
        MotivationEvent.SKIP_THRESHOLD_REACHED to JiveMessageFamily.SKIP_THRESHOLD,
        MotivationEvent.DAILY_SKIPPED to JiveMessageFamily.DAILY_SKIPPED,
        MotivationEvent.THRESHOLD_UNREACHABLE to JiveMessageFamily.UNREACHABLE,
        MotivationEvent.RECORDED to JiveMessageFamily.RECORDED,
        MotivationEvent.SKIP to JiveMessageFamily.SKIP,
        MotivationEvent.RESUME to JiveMessageFamily.RESUME,
        MotivationEvent.FULL_SUCCESS to JiveMessageFamily.FULL_SUCCESS,
        MotivationEvent.CONDITIONAL_SUCCESS to JiveMessageFamily.CONDITIONAL_SUCCESS,
        MotivationEvent.FAILURE to JiveMessageFamily.FAILURE
    )

    private const val DaysPerWeek = 7L
}
