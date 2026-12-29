package io.github.tatianno.biblia.data.user

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import io.github.tatianno.biblia.data.backup.Backup
import io.github.tatianno.biblia.data.backup.RestorePlan
import io.github.tatianno.biblia.data.backup.planRestore
import kotlinx.coroutines.flow.Flow

@Dao
interface UserStudyDao {

    // === Grifos ===

    @Query(
        """
        SELECT * FROM highlights
        WHERE book_id = :bookId AND chapter = :chapter
        ORDER BY verse, id
        """,
    )
    fun observeChapterHighlights(bookId: Int, chapter: Int): Flow<List<HighlightEntity>>

    @Query("SELECT * FROM highlights ORDER BY updated_at DESC")
    fun observeAllHighlights(): Flow<List<HighlightEntity>>

    @Query("SELECT * FROM highlights WHERE color_hex = :colorHex ORDER BY updated_at DESC")
    fun observeHighlightsByColor(colorHex: String): Flow<List<HighlightEntity>>

    @Insert
    suspend fun insertHighlights(highlights: List<HighlightEntity>)

    @Update
    suspend fun updateHighlight(highlight: HighlightEntity)

    @Query(
        """
        DELETE FROM highlights
        WHERE book_id = :bookId
          AND chapter = :chapter
          AND verse IN (:verses)
          AND start_offset IS NULL
          AND end_offset IS NULL
        """,
    )
    suspend fun deleteVerseHighlights(bookId: Int, chapter: Int, verses: Collection<Int>)

    /** Troca os grifos de uma vez só, para nunca perder o antigo sem gravar o novo. */
    @Transaction
    suspend fun replaceVerseHighlights(
        bookId: Int,
        chapter: Int,
        highlights: List<HighlightEntity>,
    ) {
        deleteVerseHighlights(bookId, chapter, highlights.map { it.verse })
        insertHighlights(highlights)
    }

    @Query("DELETE FROM highlights WHERE id = :id")
    suspend fun deleteHighlightById(id: Long)

    // === Anotações ===

    @Transaction
    @Query("SELECT * FROM notes ORDER BY updated_at DESC")
    fun observeAllNotes(): Flow<List<NoteWithLinks>>

    @Transaction
    @Query(
        """
        SELECT DISTINCT n.* FROM notes n
        INNER JOIN note_links l ON l.note_id = n.id
        WHERE l.book_id = :bookId AND l.chapter = :chapter
        ORDER BY l.verse_start, n.updated_at DESC
        """,
    )
    fun observeChapterNotes(bookId: Int, chapter: Int): Flow<List<NoteWithLinks>>

    @Transaction
    @Query("SELECT * FROM notes WHERE id = :noteId LIMIT 1")
    suspend fun getNoteById(noteId: Long): NoteWithLinks?

    @Insert
    suspend fun insertNote(note: NoteEntity): Long

    @Update
    suspend fun updateNote(note: NoteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNoteLinks(links: List<NoteLinkEntity>)

    @Query("DELETE FROM note_links WHERE note_id = :noteId")
    suspend fun deleteLinksForNote(noteId: Long)

    @Query("DELETE FROM notes WHERE id = :noteId")
    suspend fun deleteNoteById(noteId: Long)

    @Transaction
    suspend fun saveNoteWithLinks(note: NoteEntity, links: List<NoteLinkEntity>): Long {
        val noteId = if (note.id == 0L) {
            insertNote(note)
        } else {
            updateNote(note)
            deleteLinksForNote(note.id)
            note.id
        }
        if (links.isNotEmpty()) {
            insertNoteLinks(links.map { it.copy(noteId = noteId) })
        }
        return noteId
    }

    // === Backup ===

    @Query("SELECT * FROM highlights ORDER BY id")
    suspend fun getAllHighlights(): List<HighlightEntity>

    @Transaction
    @Query("SELECT * FROM notes ORDER BY id")
    suspend fun getAllNotes(): List<NoteWithLinks>

    @Transaction
    suspend fun createBackup(createdAt: Long): Backup =
        Backup(createdAt, getAllHighlights(), getAllNotes())

    /** Tudo entra de uma vez: se algo falhar, os dados ficam como estavam. */
    @Transaction
    suspend fun restore(backup: Backup): RestorePlan {
        val plan = planRestore(getAllHighlights(), getAllNotes(), backup)
        insertHighlights(plan.newHighlights)
        plan.updatedHighlights.forEach { updateHighlight(it) }
        (plan.newNotes + plan.updatedNotes).forEach { saveNoteWithLinks(it.note, it.links) }
        return plan
    }
}
