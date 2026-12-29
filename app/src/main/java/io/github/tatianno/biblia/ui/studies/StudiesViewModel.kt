package io.github.tatianno.biblia.ui.studies

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.tatianno.biblia.BibleApplication
import io.github.tatianno.biblia.data.bible.BookEntity
import io.github.tatianno.biblia.data.bible.ChapterRef
import io.github.tatianno.biblia.data.bible.groupConsecutive
import io.github.tatianno.biblia.data.preferences.ReadingPreferences
import io.github.tatianno.biblia.data.repository.BibleRepository
import io.github.tatianno.biblia.data.repository.UserStudyRepository
import io.github.tatianno.biblia.data.user.HighlightEntity
import io.github.tatianno.biblia.data.user.NoteWithLinks
import io.github.tatianno.biblia.ui.reader.formatReference
import io.github.tatianno.biblia.ui.theme.HighlightColor
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn

/** Versículos seguidos grifados de uma vez, mostrados como uma passagem só. */
data class HighlightedPassage(
    val ref: ChapterRef,
    val verses: IntRange,
    val color: HighlightColor,
    val updatedAt: Long,
) {
    val key: String get() = "${ref.book.id}:${ref.chapter}:${verses.first}"
}

data class HighlightItem(val passage: HighlightedPassage, val reference: String, val text: String)

data class NoteItem(
    val id: Long,
    val ref: ChapterRef,
    val firstVerse: Int,
    val reference: String,
    val title: String?,
    val body: String,
)

data class StudiesUiState(val highlights: List<HighlightItem>, val notes: List<NoteItem>)

/** Junta em passagens os versículos grifados na mesma ação; as mais recentes vêm primeiro. */
fun groupHighlights(
    highlights: List<HighlightEntity>,
    books: Map<Int, BookEntity>,
): List<HighlightedPassage> = highlights
    .groupBy { listOf(it.bookId, it.chapter, it.colorHex, it.updatedAt) }
    .values
    .flatMap { group ->
        val sample = group.first()
        val book = books[sample.bookId] ?: return@flatMap emptyList()
        groupConsecutive(group.map { it.verse }).map { verses ->
            HighlightedPassage(
                ChapterRef(book, sample.chapter),
                verses,
                HighlightColor.fromHex(sample.colorHex),
                sample.updatedAt,
            )
        }
    }
    .sortedByDescending { it.updatedAt }

class StudiesViewModel(
    private val bibleRepository: BibleRepository,
    userStudyRepository: UserStudyRepository,
    private val readingPreferences: ReadingPreferences,
) : ViewModel() {

    /** Textos já lidos, para não buscar tudo de novo a cada mudança. */
    private val chapterTexts = mutableMapOf<ChapterRef, Map<Int, String>>()

    val uiState: StateFlow<StudiesUiState?> = combine(
        bibleRepository.observeBooks().filter { it.isNotEmpty() },
        userStudyRepository.observeAllHighlights(),
        userStudyRepository.observeAllNotes(),
    ) { books, highlights, notes ->
        val booksById = books.associateBy { it.id }
        StudiesUiState(
            highlights = groupHighlights(highlights, booksById).map { passage ->
                val texts = textsOf(passage.ref)
                HighlightItem(
                    passage,
                    formatReference(passage.ref, passage.verses.toSet()),
                    passage.verses.mapNotNull { texts[it] }.joinToString(" "),
                )
            },
            notes = notes.mapNotNull { it.toItem(booksById) },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private suspend fun textsOf(ref: ChapterRef): Map<Int, String> =
        chapterTexts.getOrPut(ref) {
            val translationId = readingPreferences.settings.first().translationId
            bibleRepository.getChapterVerses(translationId, ref.book.id, ref.chapter)
                .associate { it.verse to it.text }
        }

    private fun NoteWithLinks.toItem(books: Map<Int, BookEntity>): NoteItem? {
        val link = links.firstOrNull() ?: return null
        val ref = ChapterRef(books[link.bookId] ?: return null, link.chapter)
        return NoteItem(
            note.id,
            ref,
            verses.min(),
            formatReference(ref, verses),
            note.title,
            note.body,
        )
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as BibleApplication).container
                StudiesViewModel(
                    container.bibleRepository,
                    container.userStudyRepository,
                    container.readingPreferences,
                )
            }
        }
    }
}
