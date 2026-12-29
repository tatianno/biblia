package io.github.tatianno.biblia

import io.github.tatianno.biblia.data.bible.findMatches
import io.github.tatianno.biblia.data.bible.searchExcerpt
import io.github.tatianno.biblia.data.bible.searchTerms
import io.github.tatianno.biblia.data.bible.toFtsQuery
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchTermsTest {
    private fun ftsQuery(raw: String) = searchTerms(raw).toFtsQuery()

    @Test
    fun buildsSafeQueries() {
        assertEquals("coracao*", ftsQuery("  Coração "))
        assertEquals("fe paz esperanca*", ftsQuery("fé, paz-esperança!"))
        // Operadores e aspas do FTS4 viram palavras comuns ou somem.
        assertEquals("deus* or near* 5", ftsQuery("\"Deus\" OR NEAR/5 *:(-"))
        assertTrue(searchTerms("\"*()-").isEmpty())
        // Acento digitado como caractere separado.
        assertEquals("fe", ftsQuery("fe\u0301"))
    }

    @Test
    fun findsWordsIgnoringAccents() {
        val text = "Os PASTORES e a pastora; o Bom Pastor. Compastor"
        val found = findMatches(text, searchTerms("pastor")).map { text.substring(it) }
        assertEquals(listOf("PASTORES", "pastora", "Pastor"), found)
        val short = "Pela fé ele fez."
        assertEquals(listOf("fé"), findMatches(short, searchTerms("fe")).map { short.substring(it) })
    }

    @Test
    fun excerptAlwaysShowsTheMatch() {
        assertEquals("Texto com luz.", searchExcerpt("Texto com luz.", searchTerms("luz")))
        val long = "palavra ".repeat(30) + "luz do mundo"
        val excerpt = searchExcerpt(long, searchTerms("luz"))
        assertTrue(excerpt, excerpt.startsWith("…palavra"))
        assertTrue(excerpt, excerpt.indexOf("luz") in 20..50)
    }
}
