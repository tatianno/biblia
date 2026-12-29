package io.github.tatianno.biblia

import io.github.tatianno.biblia.data.bible.BookEntity
import io.github.tatianno.biblia.data.bible.ChapterRef
import io.github.tatianno.biblia.data.bible.VerseEntity
import io.github.tatianno.biblia.ui.image.VerseImageContent
import io.github.tatianno.biblia.ui.image.verseImageContent
import org.junit.Assert.assertEquals
import org.junit.Test

class VerseImageContentTest {
    private val psalms = BookEntity(19, "PSA", "Salmos", "Sl", "AT", 150)

    private fun content(chapter: Int, vararg verses: Pair<Int, String>) = verseImageContent(
        ChapterRef(psalms, chapter),
        verses.map { (number, text) -> VerseEntity(number, "blivre", 19, chapter, number, text) },
        "Bíblia Livre",
    )

    @Test
    fun joinsConsecutiveVersesAndMarksGaps() {
        assertEquals(
            VerseImageContent("Um. Dois. […] Quatro.", "Salmos 23:1–2, 4", "Bíblia Livre", 1),
            content(23, 1 to "Um.", 2 to "Dois.", 4 to "Quatro."),
        )
    }

    @Test
    fun dropsStanzaTitlesOnlyInPsalm119() {
        assertEquals("Tua palavra é lâmpada", content(119, 105 to "Nun: Tua palavra é lâmpada").text)
        assertEquals("Disse: jurei", content(119, 106 to "Disse: jurei").text)
        assertEquals("Disse: jurei", content(118, 105 to "Disse: jurei").text)
    }
}
