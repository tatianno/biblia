package io.github.tatianno.biblia

import io.github.tatianno.biblia.data.bible.BookEntity
import io.github.tatianno.biblia.data.bible.ChapterNavigation
import io.github.tatianno.biblia.data.bible.ChapterRef
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChapterNavigationTest {
    private val malachi = BookEntity(39, "MAL", "Malaquias", "Ml", "AT", 4)
    private val matthew = BookEntity(40, "MAT", "Mateus", "Mt", "NT", 28)
    private val books = listOf(malachi, matthew)

    @Test
    fun movesWithinBook() {
        assertEquals(ChapterRef(matthew, 6), ChapterNavigation.next(books, ChapterRef(matthew, 5)))
        assertEquals(ChapterRef(matthew, 4), ChapterNavigation.previous(books, ChapterRef(matthew, 5)))
    }

    @Test
    fun crossesBookBoundary() {
        assertEquals(ChapterRef(matthew, 1), ChapterNavigation.next(books, ChapterRef(malachi, 4)))
        assertEquals(ChapterRef(malachi, 4), ChapterNavigation.previous(books, ChapterRef(matthew, 1)))
    }

    @Test
    fun stopsAtBothEnds() {
        assertNull(ChapterNavigation.previous(books, ChapterRef(malachi, 1)))
        assertNull(ChapterNavigation.next(books, ChapterRef(matthew, 28)))
    }

    @Test
    fun resolvesInvalidLocations() {
        assertEquals(ChapterRef(malachi, 1), ChapterNavigation.resolve(books, 99, 7))
        assertEquals(ChapterRef(malachi, 4), ChapterNavigation.resolve(books, 39, 50))
        assertEquals(ChapterRef(malachi, 1), ChapterNavigation.resolve(books, 39, 0))
    }
}
