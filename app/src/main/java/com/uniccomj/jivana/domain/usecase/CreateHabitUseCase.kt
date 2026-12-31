package com.uniccomj.jivana.domain.usecase

import com.uniccomj.jivana.domain.model.Habit
import com.uniccomj.jivana.domain.model.HabitSchedule
import com.uniccomj.jivana.domain.repository.HabitOperationException
import com.uniccomj.jivana.domain.repository.HabitRepository
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.UUID

enum class HabitValidationError {
    NAME_REQUIRED,
    NAME_TOO_LONG,
    DAYS_REQUIRED,
    START_DATE_IN_PAST,
    CLOSED_START_DATE
}

class HabitValidationException(val error: HabitValidationError) :
    IllegalArgumentException(error.name)

class CreateHabitUseCase(private val repository: HabitRepository, private val clock: Clock) {
    fun today(): LocalDate = LocalDate.now(clock)

    suspend fun findSaved(requestToken: String): Habit? = repository.getById(habitId(requestToken))

    suspend operator fun invoke(
        name: String,
        description: String,
        scheduledDays: Set<DayOfWeek>,
        requestToken: String = UUID.randomUUID().toString()
    ): Habit = create(name, description, requestToken) {
        if (scheduledDays.isEmpty()) {
            throw HabitValidationException(HabitValidationError.DAYS_REQUIRED)
        }
        if (scheduledDays.size == DayOfWeek.entries.size) {
            HabitSchedule.Daily
        } else {
            HabitSchedule.LegacyWeekdays(scheduledDays.toSet())
        }
    }

    suspend fun createWithSchedule(
        name: String,
        description: String,
        schedule: HabitSchedule,
        requestToken: String = UUID.randomUUID().toString(),
        startDate: LocalDate? = null
    ): Habit {
        val saved = create(name, description, requestToken, startDate) { schedule }
        // An implicit start can resolve to a different local date when retried after midnight.
        if (startDate != null && saved.startDate != startDate) {
            throw HabitOperationException.RequestTokenConflict()
        }
        return saved
    }

    private suspend fun create(
        name: String,
        description: String,
        requestToken: String,
        startDate: LocalDate? = null,
        resolveSchedule: () -> HabitSchedule
    ): Habit {
        val normalizedName = name.trim().replace(Whitespace, " ")
        if (normalizedName.isBlank()) {
            throw HabitValidationException(
                HabitValidationError.NAME_REQUIRED
            )
        }
        if (normalizedName.length > MaxNameLength) {
            throw HabitValidationException(HabitValidationError.NAME_TOO_LONG)
        }
        val schedule = resolveSchedule()
        require(requestToken.isNotBlank())
        val today = today()
        val firstDay = startDate ?: today
        val id = habitId(requestToken)
        validateStartDate(id, firstDay, today)
        val habit = Habit(
            id = id,
            name = normalizedName,
            description = description.trim().takeIf(String::isNotEmpty),
            schedule = schedule,
            startDate = firstDay
        )
        val initialDates = if (schedule.isPlannedOn(firstDay.dayOfWeek)) {
            setOf(firstDay)
        } else {
            emptySet()
        }
        return repository.createForDate(habit, initialDates, today, startDate)
    }

    private suspend fun validateStartDate(id: String, start: LocalDate, today: LocalDate) {
        // A confirmed request remains recoverable even when its explicit date has passed.
        if (start < today && repository.getById(id) == null) {
            throw HabitValidationException(HabitValidationError.START_DATE_IN_PAST)
        }
    }

    companion object {
        const val MaxNameLength = 100
        private val Whitespace = Regex("\\s+")

        private fun habitId(token: String) =
            UUID.nameUUIDFromBytes(token.toByteArray(Charsets.UTF_8)).toString()
    }
}
