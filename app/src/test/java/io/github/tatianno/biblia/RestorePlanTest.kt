package io.github.tatianno.biblia

import io.github.tatianno.biblia.data.backup.Backup
import io.github.tatianno.biblia.data.backup.planRestore
import io.github.tatianno.biblia.data.user.HighlightEntity
import io.github.tatianno.biblia.data.user.NoteEntity
import io.github.tatianno.biblia.data.user.NoteLinkEntity
import io.github.tatianno.biblia.data.user.NoteWithLinks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RestorePlanTest {
    private fun highlight(verse: Int, updatedAt: Long, color: String = "#AAAAAA", id: Long = 0) =
        HighlightEntity(
            id = id, bookId = 1, chapter = 1, verse = verse,
            colorHex = color, createdAt = 1, updatedAt = updatedAt,
        )

    private fun note(createdAt: Long, updatedAt: Long, body: String, id: Long = 0) = NoteWithLinks(
        NoteEntity(id = id, body = body, createdAt = createdAt, updatedAt = updatedAt),
        listOf(NoteLinkEntity(id, 1, 1, 1, 2)),
    )

    @Test
    fun addsWhatIsMissingWithoutKeepingForeignIds() {
        val plan = planRestore(
            listOf(highlight(1, 10, id = 7)),
            emptyList(),
            Backup(0, listOf(highlight(2, 5, id = 7)), listOf(note(1, 1, "a", id = 9))),
        )
        assertEquals(listOf(highlight(2, 5)), plan.newHighlights)
        assertEquals(0L, plan.newNotes.single().note.id)
        assertTrue(plan.updatedHighlights.isEmpty() && plan.updatedNotes.isEmpty())
    }

    @Test
    fun keepsTheMostRecentVersion() {
        val current = listOf(highlight(1, 10, "#111111", id = 3), highlight(2, 10, "#111111", id = 4))
        val plan = planRestore(
            current,
            listOf(note(1, 10, "local antiga", id = 5), note(2, 10, "local nova", id = 6)),
            Backup(
                0,
                listOf(highlight(1, 20, "#222222"), highlight(2, 5, "#222222")),
                listOf(note(1, 20, "backup nova"), note(2, 5, "backup antiga")),
            ),
        )
        assertEquals(listOf(highlight(1, 20, "#222222", id = 3)), plan.updatedHighlights)
        assertEquals(5L to "backup nova", plan.updatedNotes.single().note.let { it.id to it.body })
        assertTrue(plan.newHighlights.isEmpty() && plan.newNotes.isEmpty())
    }

    @Test
    fun importingTheSameBackupTwiceChangesNothing() {
        val highlights = listOf(highlight(1, 10, id = 1))
        val notes = listOf(note(1, 10, "a", id = 1))
        assertTrue(planRestore(highlights, notes, Backup(0, highlights, notes)).isEmpty)
    }

    @Test
    fun repeatedItemsInTheFileEnterOnce() {
        val plan = planRestore(
            emptyList(),
            emptyList(),
            Backup(0, listOf(highlight(1, 20, "#222222"), highlight(1, 10)), emptyList()),
        )
        assertEquals(listOf(highlight(1, 20, "#222222")), plan.newHighlights)
    }
}
