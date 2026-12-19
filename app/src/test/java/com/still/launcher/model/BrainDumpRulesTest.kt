package com.still.launcher.model

import com.still.launcher.data.BrainDumpNote
import org.junit.Assert.assertEquals
import org.junit.Test

class BrainDumpRulesTest {
    @Test
    fun addNote_trimsAndPlacesNewestFirst() {
        val old = listOf(BrainDumpNote(1L, "older", 1L))

        val notes = BrainDumpRules.addNote(old, "  call the dentist  ", 50L)

        assertEquals(listOf("call the dentist", "older"), notes.map { it.text })
        assertEquals(listOf(50L, 1L), notes.map { it.id })
        assertEquals(50L, notes.first().createdAtMillis)
    }

    @Test
    fun addNote_ignoresBlankText() {
        val old = listOf(BrainDumpNote(1L, "older", 1L))
        assertEquals(old, BrainDumpRules.addNote(old, "  \n \t ", 50L))
    }

    @Test
    fun addNote_capsVeryLongText() {
        val notes = BrainDumpRules.addNote(emptyList(), "x".repeat(1200), 9L)
        assertEquals(BrainDumpRules.MAX_TEXT_LENGTH, notes.single().text.length)
    }

    @Test
    fun addNote_nudgesIdOnSameMillisecondCollision() {
        val old = listOf(BrainDumpNote(50L, "first", 50L), BrainDumpNote(51L, "second", 51L))

        val notes = BrainDumpRules.addNote(old, "third", 50L)

        assertEquals(listOf(52L, 50L, 51L), notes.map { it.id })
    }

    @Test
    fun deleteNote_onlyRemovesMatchingId() {
        val notes = listOf(BrainDumpNote(1L, "a", 1L), BrainDumpNote(2L, "b", 2L))
        assertEquals(listOf(2L), BrainDumpRules.deleteNote(notes, 1L).map { it.id })
        assertEquals(notes, BrainDumpRules.deleteNote(notes, 99L))
    }
}
