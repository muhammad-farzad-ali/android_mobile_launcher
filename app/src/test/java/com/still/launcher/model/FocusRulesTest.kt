package com.still.launcher.model

import com.still.launcher.data.FocusSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusRulesTest {
    private val minute = 60_000L
    private val now = 1_000_000L

    @Test
    fun newSession_setsWallClockEndAndCleansTask() {
        val session = FocusRules.newSession(now, 25, "  Write the report  ")

        assertEquals(now, session.startedAtMillis)
        assertEquals(now + 25 * minute, session.endsAtMillis)
        assertEquals(25, session.plannedMinutes)
        assertEquals("Write the report", session.task)
    }

    @Test
    fun newSession_clampsDurationAndTaskLength() {
        assertEquals(1, FocusRules.newSession(now, 0, "").plannedMinutes)
        assertEquals(180, FocusRules.newSession(now, 999, "").plannedMinutes)
        assertEquals(
            FocusRules.MAX_TASK_LENGTH,
            FocusRules.newSession(now, 25, "a".repeat(200)).task.length,
        )
    }

    @Test
    fun remainingMinutes_roundsUpAndNeverGoesNegative() {
        val session = FocusRules.newSession(now, 10, "")

        assertEquals(10, FocusRules.remainingMinutes(session, now))
        assertEquals(10, FocusRules.remainingMinutes(session, now + 1))
        assertEquals(9, FocusRules.remainingMinutes(session, now + 1 * minute))
        assertEquals(1, FocusRules.remainingMinutes(session, session.endsAtMillis - 1))
        assertEquals(0, FocusRules.remainingMinutes(session, session.endsAtMillis))
        assertEquals(0, FocusRules.remainingMinutes(session, session.endsAtMillis + 999))
        assertEquals("Done", FocusRules.remainingLabel(session, session.endsAtMillis))
        assertEquals("1 min", FocusRules.remainingLabel(session, session.endsAtMillis - 1))
    }

    @Test
    fun progress_staysBetweenZeroAndOne() {
        val session = FocusRules.newSession(now, 10, "")

        assertEquals(0f, FocusRules.progress(session, now - 100), 0.0001f)
        assertEquals(0.5f, FocusRules.progress(session, now + 5 * minute), 0.0001f)
        assertEquals(1f, FocusRules.progress(session, session.endsAtMillis + 5 * minute), 0.0001f)
    }

    @Test
    fun restore_distinguishesActiveCompletedAndOldSessions() {
        val session = FocusRules.newSession(now, 25, "task")

        assertTrue(FocusRules.restore(session, session.endsAtMillis - 1) is RestoredFocus.Active)
        assertTrue(FocusRules.restore(session, session.endsAtMillis) is RestoredFocus.Completed)
        assertTrue(
            FocusRules.restore(session, session.endsAtMillis + FocusRules.COMPLETION_GRACE_MILLIS)
                is RestoredFocus.Completed,
        )
        assertEquals(
            RestoredFocus.Expired,
            FocusRules.restore(session, session.endsAtMillis + FocusRules.COMPLETION_GRACE_MILLIS + 1),
        )
    }

    @Test
    fun extension_isAFreshFiveMinuteSessionWithTheSameTask() {
        val session = FocusRules.extension(now, "task")
        assertEquals(now, session.startedAtMillis)
        assertEquals(now + 5 * minute, session.endsAtMillis)
        assertEquals(5, session.plannedMinutes)
        assertEquals(FocusSession(now, now + 5 * minute, 5, "task"), session)
    }
}
