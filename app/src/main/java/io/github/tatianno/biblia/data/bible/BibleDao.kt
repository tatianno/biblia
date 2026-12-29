package io.github.tatianno.biblia.data.bible

import androidx.room.Dao
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BibleDao {

    @Query("SELECT * FROM translations ORDER BY name")
    fun observeTranslations(): Flow<List<TranslationEntity>>

    @Query("SELECT * FROM books ORDER BY id")
    fun observeBooks(): Flow<List<BookEntity>>

    @Query("SELECT * FROM books WHERE testament = :testament ORDER BY id")
    fun observeBooksByTestament(testament: String): Flow<List<BookEntity>>

    @Query("SELECT * FROM books WHERE id = :bookId LIMIT 1")
    suspend fun getBookById(bookId: Int): BookEntity?

    @Query(
        """
        SELECT * FROM verses
        WHERE translation_id = :translationId
          AND book_id = :bookId
          AND chapter = :chapter
        ORDER BY verse
        """,
    )
    suspend fun getChapterVerses(
        translationId: String,
        bookId: Int,
        chapter: Int,
    ): List<VerseEntity>

    @Query(
        """
        SELECT v.id, v.translation_id, v.book_id, v.chapter, v.verse, v.text,
               b.name AS book_name, b.abbrev AS book_abbrev
        FROM verses_fts f
        JOIN verses v ON v.id = f.rowid
        JOIN books b ON b.id = v.book_id
        WHERE verses_fts MATCH :ftsQuery
          AND v.translation_id = :translationId
        ORDER BY v.book_id, v.chapter, v.verse
        LIMIT :limit
        """,
    )
    suspend fun searchVerses(
        translationId: String,
        ftsQuery: String,
        limit: Int,
    ): List<VerseSearchResult>

    @Query(
        """
        SELECT COUNT(*) FROM verses_fts f
        JOIN verses v ON v.id = f.rowid
        WHERE verses_fts MATCH :ftsQuery
          AND v.translation_id = :translationId
        """,
    )
    suspend fun countSearchResults(translationId: String, ftsQuery: String): Int
}
