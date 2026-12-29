package io.github.tatianno.biblia

import io.github.tatianno.biblia.data.bible.BookEntity
import io.github.tatianno.biblia.data.bible.ChapterRef
import io.github.tatianno.biblia.data.bible.VerseEntity
import io.github.tatianno.biblia.ui.reader.formatReference
import io.github.tatianno.biblia.ui.reader.formatVersesForCopy
import org.junit.Assert.assertEquals
import org.junit.Test

class VerseSharingTest {
    private val john3 = ChapterRef(BookEntity(43, "JHN", "João", "Jo", "NT", 21), 3)

    private fun verse(number: Int, text: String) = VerseEntity(number, "blivre", 43, 3, number, text)

    @Test
    fun groupsConsecutiveVerses() {
        assertEquals("João 3:16", formatReference(john3, setOf(16)))
        assertEquals("João 3:16–18", formatReference(john3, setOf(18, 16, 17)))
        assertEquals("João 3:2, 16–17, 21", formatReference(john3, setOf(21, 17, 2, 16)))
    }

    @Test
    fun copiesTextWithReference() {
        assertEquals(
            "Um\nJoão 3:1 (Bíblia Livre)",
            formatVersesForCopy(john3, listOf(verse(1, "Um")), "Bíblia Livre"),
        )
        assertEquals(
            "1 Um 2 Dois\nJoão 3:1–2 (Bíblia Livre)",
            formatVersesForCopy(john3, listOf(verse(1, "Um"), verse(2, "Dois")), "Bíblia Livre"),
        )
    }
}
