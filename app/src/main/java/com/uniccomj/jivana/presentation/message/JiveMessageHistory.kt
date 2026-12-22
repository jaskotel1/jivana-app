package com.uniccomj.jivana.presentation.message

import android.content.Context
import com.uniccomj.jivana.di.AppEnvironment
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

enum class JiveMessageChannel { HOME, JIVE, REMINDER }

internal data class MessageHistoryState(
    val sequence: Long = -1,
    val occurrenceId: String? = null,
    val lastFamily: JiveMessageFamily? = null,
    val variants: Map<JiveMessageFamily, Int> = emptyMap()
)

internal fun JiveMessageRequest.accept(
    history: MessageHistoryState
): Pair<JiveMessageSelection, MessageHistoryState>? {
    val event = checkNotNull(occurrence)
    val family = default.family
    val allowed = firstAllowed until family.resources.size
    val previous = history.variants[family]?.takeIf { it in allowed }
    if (event.sequence <= history.sequence || event.id == history.occurrenceId) {
        val sameOccurrence = event.sequence == history.sequence && event.id == history.occurrenceId
        return if (sameOccurrence && family == history.lastFamily && previous != null) {
            default.copy(index = previous) to history
        } else {
            null
        }
    }

    val start = Math.floorMod(event.id.hashCode(), allowed.count())
    val index = allowed.drop(start).plus(allowed.take(start)).firstOrNull { it != previous }
        ?: allowed.first
    return default.copy(index = index) to MessageHistoryState(
        event.sequence,
        event.id,
        family,
        history.variants + (family to index)
    )
}

/** Production presentation history. LAB previews use the pure catalog without this store. */
@Singleton
internal class JiveMessageHistory @Inject constructor(
    @ApplicationContext context: Context,
    private val environment: AppEnvironment
) {
    private val preferences by lazy {
        context.getSharedPreferences("jive_message_variants", Context.MODE_PRIVATE)
    }

    suspend fun accept(
        channel: JiveMessageChannel,
        request: JiveMessageRequest
    ): JiveMessageSelection? = if (request.occurrence ==
        null
    ) {
        request.default
    } else {
        withContext(Dispatchers.IO) {
            check(!environment.isLab)
            synchronized(this@JiveMessageHistory) { acceptLocked(channel, request) }
        }
    }

    /** Orders occurrences at presentation time in the same commit that remembers the variant. */
    suspend fun acceptNext(
        channel: JiveMessageChannel,
        request: JiveMessageRequest
    ): JiveMessageSelection? = withContext(Dispatchers.IO) {
        check(!environment.isLab)
        synchronized(this@JiveMessageHistory) {
            ensureActive()
            val prefix = channel.name
            val occurrence = checkNotNull(request.occurrence)
            val last = preferences.getLong("$prefix.sequence", -1)
            val sequence = if (occurrence.id == preferences.getString("$prefix.id", null)) {
                last
            } else {
                last + 1
            }
            acceptLocked(channel, request.copy(occurrence = occurrence.copy(sequence = sequence)))
        }
    }

    private fun acceptLocked(
        channel: JiveMessageChannel,
        request: JiveMessageRequest
    ): JiveMessageSelection? {
        val prefix = channel.name
        val id = preferences.getString("$prefix.id", null)
        val family = JiveMessageFamily.entries.firstOrNull {
            it.name == preferences.getString("$prefix.family", null)
        }
        val state = MessageHistoryState(
            preferences.getLong("$prefix.sequence", -1),
            id,
            family,
            JiveMessageFamily.entries.mapNotNull {
                val index = preferences.getInt("$prefix.${it.name}", -1)
                if (index >= 0) it to index else null
            }.toMap()
        )
        val (selected, next) = request.accept(state) ?: return null
        if (next != state) {
            val committed = preferences.edit()
                .putLong("$prefix.sequence", next.sequence)
                .putString("$prefix.id", next.occurrenceId)
                .putString("$prefix.family", selected.family.name)
                .putInt("$prefix.${selected.family.name}", selected.index)
                .commit()
            if (!committed) throw IOException("Could not save Jive message history")
        }
        return selected
    }
}
