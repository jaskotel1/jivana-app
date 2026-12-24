package com.uniccomj.jivana.presentation.avatar

import com.uniccomj.jivana.domain.model.JiveCondition

internal data class JiveScreenState(
    val condition: JiveCondition? = null,
    val hasHistory: Boolean = false,
    val loading: Boolean = condition == null,
    val refreshFailed: Boolean = false
)
