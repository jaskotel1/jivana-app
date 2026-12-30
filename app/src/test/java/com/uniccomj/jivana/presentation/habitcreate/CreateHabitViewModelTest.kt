package com.uniccomj.jivana.presentation.habitcreate

import androidx.lifecycle.SavedStateHandle
import com.uniccomj.jivana.domain.model.Habit
import com.uniccomj.jivana.domain.model.HabitCapacity
import com.uniccomj.jivana.domain.model.HabitCreationBlock
import com.uniccomj.jivana.domain.model.HabitSchedule
import com.uniccomj.jivana.domain.repository.HabitCapacityRepository
import com.uniccomj.jivana.domain.repository.HabitOperationException
import com.uniccomj.jivana.domain.usecase.CreateHabitUseCase
import com.uniccomj.jivana.domain.usecase.HabitValidationError
import com.uniccomj.jivana.domain.usecase.HabitValidationException
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CreateHabitViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val create = mockk<CreateHabitUseCase>()
    private val capacity = mockk<HabitCapacityRepository>()

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `rapid save clicks and edits while saving produce one request`() = runTest(dispatcher) {
        val gate = CompletableDeferred<Habit>()
        coEvery {
            create.createWithSchedule(any(), any(), any(), any(), null)
        } coAnswers { gate.await() }
        val vm = CreateHabitViewModel(create, SavedStateHandle(), capacity).apply { openForm() }
        vm.updateName("Water")
        vm.save()
        vm.save()
        vm.updateName("Other")
        runCurrent()
        assertTrue(vm.state.value.saving)
        assertEquals("Water", vm.state.value.name)
        gate.complete(habit())
        advanceUntilIdle()
        vm.save()
        assertTrue(vm.state.value.saved)
        coVerify(exactly = 1) {
            create.createWithSchedule("Water", "", HabitSchedule.Daily, any(), null)
        }
    }

    @Test
    fun `write errors preserve the form and allow retry with the same token`() =
        runTest(dispatcher) {
            val tokens = mutableListOf<String>()
            coEvery {
                create.createWithSchedule(any(), any(), any(), capture(tokens), null)
            } throws IOException("Disk full")
            val vm = CreateHabitViewModel(create, SavedStateHandle(), capacity).apply { openForm() }
            vm.updateName("Water")
            vm.updateDescription("Notes")
            vm.selectWeekly(true)
            vm.selectWeeklyTarget(7)
            vm.save()
            advanceUntilIdle()
            assertEquals(HabitSaveFailure.STORAGE, vm.state.value.saveFailure)
            assertFalse(vm.state.value.saving)
            assertEquals("Notes", vm.state.value.description)
            assertEquals(7, vm.state.value.weeklyTarget)
            coEvery {
                create.createWithSchedule(
                    "Water",
                    "Notes",
                    HabitSchedule.WeeklyTarget(7),
                    capture(tokens),
                    null
                )
            } returns habit()
            vm.save()
            advanceUntilIdle()
            assertEquals(tokens.first(), tokens.last())
            assertTrue(vm.state.value.saved)
        }

    @Test
    fun `habit limit and token conflicts show distinct errors`() = runTest(dispatcher) {
        val vm = CreateHabitViewModel(create, SavedStateHandle(), capacity).apply { openForm() }
        vm.updateName("Water")
        coEvery { create.createWithSchedule(any(), any(), any(), any(), null) } throws
            HabitOperationException.ActiveHabitLimitReached()
        vm.save()
        advanceUntilIdle()
        assertEquals(HabitSaveFailure.ACTIVE_HABIT, vm.state.value.saveFailure)
        coEvery { capacity.refresh() } returns availability(free = true)
        vm.checkAvailability()
        advanceUntilIdle()
        coEvery { create.createWithSchedule(any(), any(), any(), any(), null) } throws
            HabitOperationException.RequestTokenConflict()
        vm.save()
        advanceUntilIdle()
        assertEquals(HabitSaveFailure.REQUEST_TOKEN, vm.state.value.saveFailure)
        assertEquals("Water", vm.state.value.name)
    }

    @Test
    fun `saved handle restores draft frequency target date and request identity`() =
        runTest(dispatcher) {
            val handle = SavedStateHandle()
            val vm = CreateHabitViewModel(create, handle, capacity).apply { openForm() }
            vm.updateName("Read")
            vm.updateDescription("Ten pages")
            vm.selectWeekly(true)
            vm.selectWeeklyTarget(2)
            vm.updateStartDate(LocalDate.of(2026, 11, 12))
            val restoredHandle =
                SavedStateHandle(handle.keys().associateWith { handle.get<Any?>(it) })
            val restored = CreateHabitViewModel(create, restoredHandle, capacity)
            assertEquals(vm.state.value, restored.state.value)
            assertEquals(
                handle.get<String>("habit.request"),
                restoredHandle.get<String>("habit.request")
            )
        }

    @Test
    fun `validation errors are shown and do not clear input`() = runTest(dispatcher) {
        coEvery { create.createWithSchedule(any(), any(), any(), any(), null) } throws
            HabitValidationException(HabitValidationError.NAME_REQUIRED)
        val vm = CreateHabitViewModel(create, SavedStateHandle(), capacity).apply { openForm() }
        vm.updateName("   ")
        vm.save()
        advanceUntilIdle()
        assertEquals(HabitValidationError.NAME_REQUIRED, vm.state.value.validationError)
        vm.updateName("Water")
        assertEquals(null, vm.state.value.validationError)
        coEvery { create.createWithSchedule(any(), any(), any(), any(), null) } throws
            HabitValidationException(HabitValidationError.NAME_TOO_LONG)
        vm.save()
        advanceUntilIdle()
        assertEquals(HabitValidationError.NAME_TOO_LONG, vm.state.value.validationError)
    }

    @Test
    fun `selecting and reselecting a template preserves edits and never saves by itself`() =
        runTest(dispatcher) {
            val vm = CreateHabitViewModel(create, SavedStateHandle(), capacity)
            val template = HabitCatalog.flatMap { it.templates }.first { it.id == "workout" }
            vm.openForm(template, "Work out", "Exercise")
            assertEquals("Work out", vm.state.value.name)
            assertEquals("Exercise", vm.state.value.description)
            assertTrue(vm.state.value.weekly)
            assertEquals(3, vm.state.value.weeklyTarget)
            vm.updateName("My training")
            vm.updateDescription("My notes")
            vm.selectWeeklyTarget(6)
            vm.selectWeekly(false)
            vm.selectWeekly(true)
            vm.selectWeeklyTarget(0)
            vm.selectWeeklyTarget(8)
            vm.returnToCatalog()
            vm.openForm(template, "Trening", "Ćwiczenia")
            assertEquals("My training", vm.state.value.name)
            assertEquals("My notes", vm.state.value.description)
            assertEquals(6, vm.state.value.weeklyTarget)
            coVerify(exactly = 0) { create.createWithSchedule(any(), any(), any(), any(), null) }
        }

    @Test
    fun `discard clears saved draft and remains terminal after restoration`() {
        val handle = SavedStateHandle()
        val vm = CreateHabitViewModel(create, handle, capacity).apply { openForm() }
        vm.updateName("Discard me")
        vm.returnToCatalog()
        assertTrue(vm.state.value.hasDraft)
        vm.discard()
        val restored = CreateHabitViewModel(create, copyHandle(handle), capacity)
        restored.openForm()
        restored.save()
        assertTrue(restored.state.value.discarded)
        assertFalse(restored.state.value.hasDraft)
        assertEquals("", restored.state.value.name)
        assertFalse(handle.keys().contains("habit.choice"))
        coVerify(exactly = 0) { create.createWithSchedule(any(), any(), any(), any(), null) }
    }

    @Test
    fun `successful save clears draft and restored entry cannot write again`() =
        runTest(dispatcher) {
            coEvery { create.createWithSchedule(any(), any(), any(), any(), null) } returns habit()
            val handle = SavedStateHandle()
            val vm = CreateHabitViewModel(create, handle, capacity).apply { openForm() }
            vm.updateName("Water")
            vm.save()
            advanceUntilIdle()
            val restored = CreateHabitViewModel(create, copyHandle(handle), capacity)
            restored.openForm()
            restored.save()
            advanceUntilIdle()
            assertTrue(restored.state.value.saved)
            assertFalse(restored.state.value.hasDraft)
            assertEquals("", restored.state.value.name)
            coVerify(exactly = 1) { create.createWithSchedule(any(), any(), any(), any(), null) }
        }

    @Test
    fun `discard during a commit cannot erase or cancel its successful result`() =
        runTest(dispatcher) {
            val gate = CompletableDeferred<Habit>()
            coEvery { create.createWithSchedule(any(), any(), any(), any(), null) } coAnswers
                { gate.await() }
            val vm = CreateHabitViewModel(create, SavedStateHandle(), capacity).apply { openForm() }
            vm.updateName("Water")
            vm.save()
            runCurrent()
            vm.discard()
            assertTrue(vm.state.value.saving)
            assertEquals("Water", vm.state.value.name)
            gate.complete(habit())
            advanceUntilIdle()
            assertTrue(vm.state.value.saved)
            assertFalse(vm.state.value.discarded)
        }

    @Test
    fun `capacity conflict persists across restoration and reading availability never writes`() =
        runTest(dispatcher) {
            val handle = SavedStateHandle()
            val draft = CreateHabitViewModel(create, handle, capacity).apply { openForm() }
            val start = LocalDate.of(2026, 12, 31)
            draft.updateName("Read")
            draft.updateDescription("Chapter one")
            draft.selectWeekly(true)
            draft.selectWeeklyTarget(1)
            draft.updateStartDate(start)
            coEvery { create.createWithSchedule(any(), any(), any(), any(), start) } throws
                HabitOperationException.ActiveHabitLimitReached()
            coEvery { create.findSaved(any()) } returns null
            draft.save()
            advanceUntilIdle()

            val restored = CreateHabitViewModel(create, copyHandle(handle), capacity)
            advanceUntilIdle()
            coEvery { capacity.refresh() } returnsMany
                listOf(availability(false), availability(true))
            restored.save()
            restored.checkAvailability()
            advanceUntilIdle()
            assertEquals(HabitSaveFailure.ACTIVE_HABIT, restored.state.value.saveFailure)
            restored.checkAvailability()
            advanceUntilIdle()
            assertEquals(null, restored.state.value.saveFailure)
            assertEquals("Chapter one", restored.state.value.description)
            assertEquals(1, restored.state.value.weeklyTarget)
            assertEquals(start, restored.state.value.startDate)
            coVerify(exactly = 1) { create.createWithSchedule(any(), any(), any(), any(), start) }

            coEvery {
                create.createWithSchedule(
                    "Read",
                    "Chapter one",
                    HabitSchedule.WeeklyTarget(1),
                    any(),
                    start
                )
            } returns habit()
            restored.save()
            advanceUntilIdle()
            assertTrue(restored.state.value.saved)
        }

    @Test
    fun `replacement only requires confirmation when the original fields differ`() {
        val handle = SavedStateHandle()
        val vm = CreateHabitViewModel(create, handle, capacity)
        val water = HabitCatalog.first().templates.first()
        vm.openForm(water, "Water", "A glass")
        assertFalse(vm.requiresReplacement(null))
        vm.updateDescription("More water")
        assertFalse(vm.requiresReplacement(water))
        assertTrue(vm.requiresReplacement(null))
        val restored = CreateHabitViewModel(create, copyHandle(handle), capacity)
        assertTrue(restored.requiresReplacement(null))
        restored.updateDescription("A glass")
        assertFalse(restored.requiresReplacement(null))
    }

    @Test
    fun `restoration resolves the interrupted request without writing`() = runTest(dispatcher) {
        val gate = CompletableDeferred<Habit>()
        val handle = SavedStateHandle()
        coEvery {
            create.createWithSchedule(any(), any(), any(), any(), null)
        } coAnswers { gate.await() }
        val vm = CreateHabitViewModel(create, handle, capacity).apply { openForm() }
        vm.updateName("Water")
        vm.save()
        runCurrent()
        coEvery { create.findSaved(handle.get<String>("habit.request")!!) } returns habit()
        val restored = CreateHabitViewModel(create, copyHandle(handle), capacity)
        advanceUntilIdle()
        assertEquals("id", restored.state.value.savedHabitId)
        restored.save()
        coVerify(exactly = 1) { create.createWithSchedule(any(), any(), any(), any(), null) }
        gate.complete(habit())
    }

    private fun availability(free: Boolean) = HabitCapacity(
        grantedSlots = 1,
        occupiedSlots = if (free) 0 else 1,
        qualifyingDays = 0,
        nextThreshold = null,
        nextGrantSlots = null,
        pendingGrants = emptyList(),
        creationBlock = if (free) null else HabitCreationBlock.FULL
    )

    private fun copyHandle(handle: SavedStateHandle) =
        SavedStateHandle(handle.keys().associateWith { handle.get<Any?>(it) })

    private fun habit() = Habit("id", "Water", null, HabitSchedule.Daily, LocalDate.of(2026, 11, 5))
}
