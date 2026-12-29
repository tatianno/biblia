package io.github.tatianno.biblia.data.repository

import io.github.tatianno.biblia.data.bible.groupConsecutive
import io.github.tatianno.biblia.data.user.HighlightEntity
import io.github.tatianno.biblia.data.user.NoteEntity
import io.github.tatianno.biblia.data.user.NoteLinkEntity
import io.github.tatianno.biblia.data.user.NoteWithLinks
import io.github.tatianno.biblia.data.user.UserStudyDao
import kotlinx.coroutines.flow.Flow

class UserStudyRepository(private val userStudyDao: UserStudyDao) {

    fun observeChapterHighlights(bookId: Int, chapter: Int): Flow<List<HighlightEntity>> =
        userStudyDao.observeChapterHighlights(bookId, chapter)

    fun observeAllHighlights(): Flow<List<HighlightEntity>> =
        userStudyDao.observeAllHighlights()

    fun observeHighlightsByColor(colorHex: String): Flow<List<HighlightEntity>> =
        userStudyDao.observeHighlightsByColor(colorHex)

    suspend fun setVerseHighlights(
        bookId: Int,
        chapter: Int,
        verses: Collection<Int>,
        colorHex: String,
    ) {
        val now = System.currentTimeMillis()
        userStudyDao.replaceVerseHighlights(
            bookId,
            chapter,
            verses.map { verse ->
                HighlightEntity(
                    bookId = bookId,
                    chapter = chapter,
                    verse = verse,
                    colorHex = colorHex,
                    createdAt = now,
                    updatedAt = now,
                )
            },
        )
    }

    suspend fun clearVerseHighlights(bookId: Int, chapter: Int, verses: Collection<Int>) {
        userStudyDao.deleteVerseHighlights(bookId, chapter, verses)
    }

    suspend fun deleteHighlightById(id: Long) {
        userStudyDao.deleteHighlightById(id)
    }

    fun observeAllNotes(): Flow<List<NoteWithLinks>> =
        userStudyDao.observeAllNotes()

    fun observeChapterNotes(bookId: Int, chapter: Int): Flow<List<NoteWithLinks>> =
        userStudyDao.observeChapterNotes(bookId, chapter)

    suspend fun getNoteById(noteId: Long): NoteWithLinks? =
        userStudyDao.getNoteById(noteId)

    suspend fun saveNote(
        id: Long = 0L,
        title: String?,
        body: String,
        bookId: Int,
        chapter: Int,
        verses: Collection<Int>,
    ): Long {
        val now = System.currentTimeMillis()
        val existingCreatedAt = if (id != 0L) userStudyDao.getNoteById(id)?.note?.createdAt else null
        val note = NoteEntity(
            id = id,
            title = title?.trim()?.ifEmpty { null },
            body = body.trim(),
            createdAt = existingCreatedAt ?: now,
            updatedAt = now,
        )
        val links = groupConsecutive(verses).map {
            NoteLinkEntity(
                noteId = id,
                bookId = bookId,
                chapter = chapter,
                verseStart = it.first,
                verseEnd = it.last,
            )
        }
        return userStudyDao.saveNoteWithLinks(note, links)
    }

    suspend fun deleteNoteById(noteId: Long) {
        userStudyDao.deleteNoteById(noteId)
    }
}
