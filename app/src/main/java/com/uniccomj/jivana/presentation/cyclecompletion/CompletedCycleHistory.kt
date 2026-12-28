package com.uniccomj.jivana.presentation.cyclecompletion

import android.database.sqlite.SQLiteException
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.uniccomj.jivana.R
import com.uniccomj.jivana.core.ui.components.CardHeading
import com.uniccomj.jivana.core.ui.components.CozyCard
import com.uniccomj.jivana.core.ui.components.LoadingState
import com.uniccomj.jivana.core.ui.components.SecondaryButton
import com.uniccomj.jivana.domain.model.CompletedCycleEntry
import com.uniccomj.jivana.domain.usecase.ManageCompletedCycleUseCase
import com.uniccomj.jivana.presentation.home.HabitSubtitle
import com.uniccomj.jivana.presentation.home.homeDate
import com.uniccomj.jivana.presentation.navigation.SectionEntryScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

internal data class CompletedCycleHistoryState(
    val cycles: List<CompletedCycleEntry>? = null,
    val failed: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
internal class CompletedCycleHistoryViewModel @Inject constructor(
    completion: ManageCompletedCycleUseCase
) : ViewModel() {
    private val request = MutableStateFlow(0)
    val history = request.flatMapLatest {
        completion.observeHistory().map { CompletedCycleHistoryState(it) }.catch {
            if (it !is IOException && it !is SQLiteException) throw it
            emit(CompletedCycleHistoryState(failed = true))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CompletedCycleHistoryState())

    fun retry() = request.update { it + 1 }
}

@Composable
internal fun CompletedCycleHistory(
    model: CompletedCycleHistoryViewModel,
    onOpenSummary: (String) -> Unit
) {
    val state by model.history.collectAsStateWithLifecycle()
    SectionEntryScreen(R.string.navigation_progress_intro) {
        CardHeading(stringResource(R.string.cycle_history_list))
        val cycles = state.cycles
        when {
            state.failed -> CycleActionError(R.string.cycle_read_failed, model::retry)

            cycles == null -> LoadingState(stringResource(R.string.habit_loading))

            cycles.isEmpty() -> Text(stringResource(R.string.cycle_history_empty))

            else -> cycles.forEach { cycle ->
                CozyCard {
                    CardHeading(cycle.habitName)
                    HabitSubtitle(
                        stringResource(
                            R.string.cycle_history_range,
                            homeDate(cycle.startDate),
                            homeDate(cycle.endDate)
                        )
                    )
                    SecondaryButton(
                        stringResource(R.string.cycle_view_summary),
                        { onOpenSummary(cycle.cycleId) },
                        Modifier.fillMaxWidth().testTag("cycle_history_${cycle.cycleId}")
                    )
                }
            }
        }
    }
}
