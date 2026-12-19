package com.still.launcher.model

import com.still.launcher.data.BrainDumpNote

/**
 * A brain dump is a place to put a thought down, not a task system. Notes are newest first,
 * have no completion state, and never create reminders.
 */
object BrainDumpRules {
    const val MAX_TEXT_LENGTH = 1000

    fun cleanText(raw: String): String = raw.trim().take(MAX_TEXT_LENGTH)

    /**
     * Adds a note at the top of the list. If [nowMillis] collides with an existing id, the id is
     * nudged forward so every row keeps a stable Compose key.
     */
    fun addNote(
        notes: List<BrainDumpNote>,
        rawText: String,
        nowMillis: Long,
    ): List<BrainDumpNote> {
        val text = cleanText(rawText)
        if (text.isEmpty()) return notes

        val usedIds = notes.asSequence().map { it.id }.toHashSet()
        var id = nowMillis.coerceAtLeast(1L)
        while (id in usedIds) id++

        return listOf(
            BrainDumpNote(
                id = id,
                text = text,
                createdAtMillis = nowMillis.coerceAtLeast(1L),
            ),
        ) + notes
    }

    fun deleteNote(notes: List<BrainDumpNote>, id: Long): List<BrainDumpNote> =
        notes.filterNot { it.id == id }
}
