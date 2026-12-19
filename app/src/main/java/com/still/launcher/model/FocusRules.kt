package com.still.launcher.model

import com.still.launcher.data.FocusSession

sealed interface RestoredFocus {
    data class Active(val session: FocusSession) : RestoredFocus
    data class Completed(val session: FocusSession) : RestoredFocus
    data object Expired : RestoredFocus
}

/**
 * A quiet timer. It keeps wall-clock time, never counts seconds on screen and never blocks or
 * closes another app.
 */
object FocusRules {
    const val EXTENSION_MINUTES = 5
    const val MAX_TASK_LENGTH = 80
    const val COMPLETION_GRACE_MILLIS = 6 * 60 * 60 * 1000L

    fun cleanTask(raw: String): String = raw.trim().take(MAX_TASK_LENGTH)

    fun newSession(nowMillis: Long, minutes: Int, task: String): FocusSession {
        val safeMinutes = minutes.coerceIn(1, 180)
        return FocusSession(
            startedAtMillis = nowMillis,
            endsAtMillis = nowMillis + safeMinutes * 60_000L,
            plannedMinutes = safeMinutes,
            task = cleanTask(task),
        )
    }

    fun remainingMillis(session: FocusSession, nowMillis: Long): Long =
        (session.endsAtMillis - nowMillis).coerceAtLeast(0L)

    /** Whole minutes left, rounded up: a 25 minute block reads "25 min" for its first minute. */
    fun remainingMinutes(session: FocusSession, nowMillis: Long): Int {
        val remaining = remainingMillis(session, nowMillis)
        if (remaining == 0L) return 0
        return ((remaining + 59_999L) / 60_000L).toInt()
    }

    fun remainingLabel(session: FocusSession, nowMillis: Long): String {
        val minutes = remainingMinutes(session, nowMillis)
        return if (minutes > 0) "$minutes min" else "Done"
    }

    fun progress(session: FocusSession, nowMillis: Long): Float {
        val total = (session.endsAtMillis - session.startedAtMillis).coerceAtLeast(1L)
        val elapsed = (nowMillis - session.startedAtMillis).coerceIn(0L, total)
        return elapsed.toFloat() / total.toFloat()
    }

    /**
     * Decides what an active session from storage means now. A session that ended within the
     * grace window still gets its completion note; an older one is quietly discarded.
     */
    fun restore(
        session: FocusSession,
        nowMillis: Long,
        graceMillis: Long = COMPLETION_GRACE_MILLIS,
    ): RestoredFocus = when {
        nowMillis < session.endsAtMillis -> RestoredFocus.Active(session)
        nowMillis - session.endsAtMillis <= graceMillis -> RestoredFocus.Completed(session)
        else -> RestoredFocus.Expired
    }

    fun extension(nowMillis: Long, task: String): FocusSession =
        newSession(nowMillis, EXTENSION_MINUTES, task)
}
