package io.github.tatianno.biblia

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Abre o bible.db real empacotado no app, passando pela validação de esquema do Room. */
@RunWith(AndroidJUnit4::class)
class BibleDatabaseTest {
    private val repository = InstrumentationRegistry.getInstrumentation().targetContext
        .let { (it.applicationContext as BibleApplication).container.bibleRepository }

    @Test
    fun everyChapterHasVerses() = runBlocking {
        val books = repository.observeBooks().first()
        assertEquals(66, books.size)
        var total = 0
        for (book in books) for (chapter in 1..book.chaptersCount) {
            val verses = repository.getChapterVerses("blivre", book.id, chapter)
            assertTrue("${book.name} $chapter vazio", verses.isNotEmpty())
            total += verses.size
        }
        assertEquals(31103, total)
    }

    @Test
    fun creditsTranslationLicense() = runBlocking {
        assertEquals("CC BY", repository.observeTranslations().first().single().license)
    }

    @Test
    fun keepsSpacesAfterPunctuation() = runBlocking {
        val text = repository.getChapterVerses("blivre", 19, 119).first { it.verse == 81 }.text
        assertTrue(text, text.startsWith("Cafe: Minha alma"))
    }
}
