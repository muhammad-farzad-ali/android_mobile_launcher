package com.still.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Test

class BrainDumpCodecTest {
    @Test
    fun encodeDecode_roundTripsNewlinesTabsUnicodeAndPunctuation() {
        val notes = listOf(
            BrainDumpNote(3L, "Line one\nLine two\twith a tab", 300L),
            BrainDumpNote(2L, "Écrire à Sam — “soon”", 200L),
            BrainDumpNote(1L, "emoji 🌿 and symbols = + /", 100L),
        )

        val encoded = BrainDumpCodec.encode(notes)
        val decoded = BrainDumpCodec.decode(encoded)

        assertEquals(notes, decoded)
        assertEquals(3, encoded.lines().size)
    }

    @Test
    fun encode_emptyListProducesEmptyString() {
        assertEquals("", BrainDumpCodec.encode(emptyList()))
        assertEquals(emptyList<BrainDumpNote>(), BrainDumpCodec.decode(""))
        assertEquals(emptyList<BrainDumpNote>(), BrainDumpCodec.decode(null))
    }

    @Test
    fun decode_skipsCorruptRecordsWithoutLosingGoodOnes() {
        val good = BrainDumpCodec.encode(listOf(BrainDumpNote(7L, "keep me", 700L)))
        val raw = listOf(
            "",
            "not-a-record",
            "abc\t123\taGk=",
            "8\tbad-time\taGk=",
            "9\t900\t!!!not-base64!!!",
            "10\t1000\t",
            good,
        ).joinToString("\n")

        assertEquals(listOf(BrainDumpNote(7L, "keep me", 700L)), BrainDumpCodec.decode(raw))
    }
}
