package com.uniccomj.jivana.presentation.onboarding

import com.uniccomj.jivana.domain.model.OnboardingProgress.Finished
import com.uniccomj.jivana.domain.model.OnboardingProgress.Reading
import com.uniccomj.jivana.domain.model.OnboardingStep
import com.uniccomj.jivana.domain.repository.HabitCapacityRepository
import com.uniccomj.jivana.domain.repository.OnboardingRepository
import com.uniccomj.jivana.domain.usecase.OnboardingJourney
import com.uniccomj.jivana.presentation.onboarding.OnboardingUiState.Guide
import com.uniccomj.jivana.presentation.onboarding.OnboardingUiState.Home
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.io.IOException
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
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val repository = mockk<OnboardingRepository>()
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
    fun `read failure never presents a fresh introduction and retries the stored step`() =
        runTest(dispatcher) {
            coEvery { repository.initialize() } throws IOException()
            val vm = viewModel()
            advanceUntilIdle()
            assertEquals(OnboardingUiState.ReadError, vm.state.value)
            coEvery { repository.initialize() } returns Reading(OnboardingStep.SUPPORT)
            vm.retry()
            advanceUntilIdle()
            assertEquals(Guide(OnboardingStep.SUPPORT), vm.state.value)
        }

    @Test
    fun `back requires a durable write and a retry repeats the failed transition`() =
        runTest(dispatcher) {
            val current = Reading(OnboardingStep.SUPPORT)
            val previous = Reading(OnboardingStep.RHYTHM)
            coEvery { repository.initialize() } returns current
            coEvery { repository.save(current, previous) } throws IOException()
            val vm = viewModel()
            advanceUntilIdle()
            vm.back(current.step)
            advanceUntilIdle()
            assertEquals(Guide(current.step, failedTarget = previous), vm.state.value)
            coEvery { repository.save(current, previous) } returns previous
            vm.retry()
            advanceUntilIdle()
            assertEquals(Guide(previous.step), vm.state.value)
        }

    @Test
    fun `completion waits for one confirmed write before checking capacity`() =
        runTest(dispatcher) {
            val current = Reading(OnboardingStep.FIRST_HABIT)
            val commit = CompletableDeferred<Finished>()
            coEvery { repository.initialize() } returns current
            coEvery { repository.save(current, Finished.VIEWED) } coAnswers { commit.await() }
            coEvery { capacity.refresh() } returns mockk { coEvery { canCreate } returns true }
            val vm = viewModel()
            advanceUntilIdle()
            vm.next(current.step)
            vm.next(current.step)
            vm.skip(current.step)
            runCurrent()
            assertEquals(Guide(current.step, saving = true), vm.state.value)
            coVerify(exactly = 0) { capacity.refresh() }
            commit.complete(Finished.VIEWED)
            advanceUntilIdle()
            assertEquals(Home(OnboardingHandoff.OPEN_CATALOG), vm.state.value)
            coVerify(exactly = 1) { repository.save(any(), any()) }
            coEvery { repository.initialize() } returns Finished.VIEWED
            val coldStart = viewModel()
            advanceUntilIdle()
            assertEquals(Home(), coldStart.state.value)
        }

    @Test
    fun `a failed final write keeps step four and cannot open the catalog`() = runTest(dispatcher) {
        val current = Reading(OnboardingStep.FIRST_HABIT)
        coEvery { repository.initialize() } returns current
        coEvery { repository.save(current, Finished.VIEWED) } throws IOException()
        val vm = viewModel()
        advanceUntilIdle()
        vm.next(current.step)
        advanceUntilIdle()
        assertEquals(Guide(current.step, failedTarget = Finished.VIEWED), vm.state.value)
        coVerify(exactly = 0) { capacity.refresh() }
    }

    @Test
    fun `capacity retry does not repeat the successful completion write`() = runTest(dispatcher) {
        val current = Reading(OnboardingStep.FIRST_HABIT)
        coEvery { repository.initialize() } returns current
        coEvery { repository.save(current, Finished.VIEWED) } returns Finished.VIEWED
        coEvery { capacity.refresh() } throws IOException()
        val vm = viewModel()
        advanceUntilIdle()
        vm.next(current.step)
        advanceUntilIdle()
        assertEquals(OnboardingUiState.CapacityError, vm.state.value)
        coEvery { capacity.refresh() } returns mockk { coEvery { canCreate } returns false }
        vm.retry()
        advanceUntilIdle()
        assertEquals(Home(OnboardingHandoff.NO_FREE_SLOT), vm.state.value)
        coVerify(exactly = 1) { repository.save(current, Finished.VIEWED) }
    }

    @Test
    fun `skip persists its own terminal outcome independently of capacity`() = runTest(dispatcher) {
        val current = Reading(OnboardingStep.SUPPORT)
        coEvery { repository.initialize() } returns current
        coEvery { repository.save(current, Finished.SKIPPED) } returns Finished.SKIPPED
        val vm = viewModel()
        advanceUntilIdle()
        vm.skip(current.step)
        advanceUntilIdle()
        assertEquals(Home(), vm.state.value)
        coVerify(exactly = 1) { repository.save(current, Finished.SKIPPED) }
        coVerify(exactly = 0) { capacity.refresh() }
    }

    private fun viewModel() = OnboardingViewModel(OnboardingJourney(repository, capacity))
}
