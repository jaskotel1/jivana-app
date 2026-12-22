package com.uniccomj.jivana.presentation.home

import com.uniccomj.jivana.presentation.message.ConfirmedJiveMessage
import com.uniccomj.jivana.presentation.message.JiveMessageCatalog
import com.uniccomj.jivana.presentation.message.JiveMessageChannel
import com.uniccomj.jivana.presentation.message.JiveMessageHistory
import com.uniccomj.jivana.presentation.message.JiveMessageRequest
import com.uniccomj.jivana.presentation.message.JiveMessageSelection
import com.uniccomj.jivana.presentation.message.MessageHistoryState
import com.uniccomj.jivana.presentation.message.accept
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal class HomeMessagePresenter(
    private val scope: CoroutineScope,
    private val history: JiveMessageHistory,
    private val lab: Boolean
) {
    private var session: HomeMessageSession? = null
    private var current: JiveMessageRequest? = null
    private var choosing: Job? = null
    private var labHistory = MessageHistoryState()
    private val mutableSelection = MutableStateFlow<JiveMessageSelection?>(null)
    val selection = mutableSelection.asStateFlow()

    fun visit(isHome: Boolean, state: HomeUiState) {
        if (isHome == (session != null)) return
        session = if (isHome) HomeMessageSession() else null
        update(state)
    }

    fun update(state: HomeUiState, action: ConfirmedJiveMessage? = null) {
        val visit = session
        val request = visit?.accept(state, action)
        if (current == request) return
        choosing?.cancel()
        current = request
        val occurrence = request?.occurrence
        if (request == null || occurrence == null) {
            mutableSelection.value = request?.default
        } else if (lab) {
            val ordered = request.copy(
                occurrence = occurrence.copy(
                    sequence =
                        labHistory.sequence + 1
                )
            )
            val accepted = ordered.accept(labHistory)
            if (accepted != null) labHistory = accepted.second
            mutableSelection.value = accepted?.first ?: standing(state)
        } else {
            choosing = scope.launch {
                val selected = try {
                    history.acceptNext(JiveMessageChannel.HOME, request)
                } catch (_: IOException) {
                    null
                }
                if (session === visit && current === request) {
                    mutableSelection.value = selected ?: standing(state)
                }
            }
        }
    }

    private fun standing(state: HomeUiState) = state.snapshot?.let {
        JiveMessageCatalog.home(
            it,
            state.selectedHabitId
        ).default
    }
}
