package com.uniccomj.jivana.presentation.achievements

import android.database.sqlite.SQLiteException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.uniccomj.jivana.domain.model.AchievementCollection
import com.uniccomj.jivana.domain.model.AchievementKey
import com.uniccomj.jivana.domain.model.AchievementRecord
import com.uniccomj.jivana.domain.repository.AchievementRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class AchievementUiState(
    val collection: AchievementCollection? = null,
    val failed: Boolean = false
) {
    val pending get() = collection?.records.orEmpty().filter { it.earnedAt == null }
    val earned get() = collection?.records.orEmpty()
        .filter { it.earnedAt != null }.sortedByDescending { it.earnedAt }
}

@HiltViewModel
internal class AchievementViewModel @Inject constructor(
    private val repository: AchievementRepository
) : ViewModel() {
    private val mutableState = MutableStateFlow(AchievementUiState())
    val state = mutableState.asStateFlow()
    private val retries = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    suspend fun refreshWhileResumed() {
        retries.flatMapLatest {
            repository.observe().catch { error ->
                if (error !is SQLiteException && error !is IOException) throw error
                mutableState.update { it.copy(failed = true) }
            }
        }.collect { mutableState.value = AchievementUiState(it) }
    }

    fun retry() {
        mutableState.update { it.copy(failed = false) }
        retries.update { it + 1 }
    }

    fun acknowledgeHome(records: List<AchievementRecord>) {
        acknowledge { repository.acknowledgeHomeNotice(records.map { it.key }) }
    }

    fun acknowledgeCollection(keys: List<AchievementKey>) {
        acknowledge { repository.acknowledgeCollection(keys) }
    }

    private fun acknowledge(action: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                action()
            } catch (_: SQLiteException) {
                mutableState.update { it.copy(failed = true) }
            } catch (_: IOException) {
                mutableState.update { it.copy(failed = true) }
            }
        }
    }
}
