package com.still.launcher.data

import java.nio.charset.StandardCharsets
import java.util.Base64

/**
 * Line-based encoding for the local brain dump: id, timestamp and base64url text separated by
 * tabs. Base64 keeps newlines and tabs inside a thought from breaking the record boundaries.
 */
object BrainDumpCodec {
    private const val RECORD_SEPARATOR = "\n"
    private const val FIELD_SEPARATOR = "\t"

    fun encode(notes: List<BrainDumpNote>): String = notes.joinToString(RECORD_SEPARATOR) { note ->
        val encodedText = Base64.getUrlEncoder()
            .withoutPadding()
            .encodeToString(note.text.toByteArray(StandardCharsets.UTF_8))
        "${note.id}$FIELD_SEPARATOR${note.createdAtMillis}$FIELD_SEPARATOR$encodedText"
    }

    fun decode(raw: String?): List<BrainDumpNote> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.lineSequence().mapNotNull(::decodeRecord).toList()
    }

    private fun decodeRecord(line: String): BrainDumpNote? {
        if (line.isBlank()) return null
        val fields = line.split(FIELD_SEPARATOR)
        if (fields.size != 3) return null

        val id = fields[0].toLongOrNull() ?: return null
        val createdAt = fields[1].toLongOrNull() ?: return null
        val text = runCatching {
            String(Base64.getUrlDecoder().decode(fields[2]), StandardCharsets.UTF_8)
        }.getOrNull() ?: return null
        if (text.isBlank()) return null

        return BrainDumpNote(id = id, text = text, createdAtMillis = createdAt)
    }
}
