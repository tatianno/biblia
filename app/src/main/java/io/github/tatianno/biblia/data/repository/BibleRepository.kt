package io.github.tatianno.biblia.data.repository

import io.github.tatianno.biblia.data.bible.BibleDao
import io.github.tatianno.biblia.data.bible.BookEntity
import io.github.tatianno.biblia.data.bible.TranslationEntity
import io.github.tatianno.biblia.data.bible.VerseEntity
import io.github.tatianno.biblia.data.bible.VerseSearchResult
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

    suspend fun searchVerses(
        translationId: String,
        rawQuery: String,
        limit: Int = 100,
    ): List<VerseSearchResult> {
        val ftsQuery = buildFtsQuery(rawQuery) ?: return emptyList()
        return bibleDao.searchVerses(translationId, ftsQuery, limit)
    }

    companion object {
        private val TOKEN_REGEX = Regex("[\\p{L}\\p{N}]+")

        /**
         * Converte texto livre do usuário em uma consulta FTS4 segura usando busca
         * por prefixo (ex.: "deus amor" -> "deus* amor*"), evitando erros de sintaxe
         * com operadores ou pontuação especial.
         */
        fun buildFtsQuery(rawQuery: String): String? {
            val tokens = TOKEN_REGEX.findAll(rawQuery)
                .map { it.value.trim() }
                .filter { it.isNotEmpty() }
                .toList()
            if (tokens.isEmpty()) return null
            return tokens.joinToString(separator = " ") { "$it*" }
        }
    }
}
