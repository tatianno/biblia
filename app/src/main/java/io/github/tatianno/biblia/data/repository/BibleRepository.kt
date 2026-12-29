package io.github.tatianno.biblia.data.repository

import io.github.tatianno.biblia.data.bible.BibleDao
import io.github.tatianno.biblia.data.bible.BookEntity
import io.github.tatianno.biblia.data.bible.SearchResults
import io.github.tatianno.biblia.data.bible.SearchTerm
import io.github.tatianno.biblia.data.bible.TranslationEntity
import io.github.tatianno.biblia.data.bible.VerseEntity
import io.github.tatianno.biblia.data.bible.searchTerms
import io.github.tatianno.biblia.data.bible.toFtsQuery
import kotlinx.coroutines.flow.Flow

class BibleRepository(private val bibleDao: BibleDao) {

    fun observeTranslations(): Flow<List<TranslationEntity>> = bibleDao.observeTranslations()

    fun observeBooks(): Flow<List<BookEntity>> = bibleDao.observeBooks()

    fun observeBooksByTestament(testament: String): Flow<List<BookEntity>> =
        bibleDao.observeBooksByTestament(testament)

    suspend fun getBookById(bookId: Int): BookEntity? = bibleDao.getBookById(bookId)

    suspend fun getChapterVerses(
        translationId: String,
        bookId: Int,
        chapter: Int,
    ): List<VerseEntity> = bibleDao.getChapterVerses(translationId, bookId, chapter)

    /**
     * Versículos que contêm todas as palavras, na ordem da Bíblia. Palavras curtas são
     * buscadas inteiras; se nada for encontrado, vale também o começo delas, para que a
     * busca já responda enquanto a pessoa digita.
     */
    suspend fun searchVerses(
        translationId: String,
        rawQuery: String,
        limit: Int = SEARCH_LIMIT,
    ): SearchResults {
        val terms = searchTerms(rawQuery)
        if (terms.isEmpty()) return SearchResults(emptyList(), 0, emptyList())
        val results = search(translationId, terms, limit)
        if (results.total > 0 || terms.all { it.prefix }) return results
        return search(translationId, terms.map { it.copy(prefix = true) }, limit)
    }

    private suspend fun search(
        translationId: String,
        terms: List<SearchTerm>,
        limit: Int,
    ): SearchResults {
        val ftsQuery = terms.toFtsQuery()
        return SearchResults(
            terms = terms,
            total = bibleDao.countSearchResults(translationId, ftsQuery),
            verses = bibleDao.searchVerses(translationId, ftsQuery, limit),
        )
    }

    companion object {
        const val SEARCH_LIMIT = 500
    }
}
