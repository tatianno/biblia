package io.github.tatianno.biblia.ui.reader

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.tatianno.biblia.BibleApplication
import io.github.tatianno.biblia.data.bible.BookEntity
import io.github.tatianno.biblia.data.bible.ChapterNavigation
import io.github.tatianno.biblia.data.bible.ChapterRef
import io.github.tatianno.biblia.data.bible.VerseEntity
import io.github.tatianno.biblia.data.preferences.ReadingPreferences
import io.github.tatianno.biblia.data.preferences.ReadingSettings
import io.github.tatianno.biblia.data.repository.BibleRepository
import io.github.tatianno.biblia.data.repository.UserStudyRepository
import io.github.tatianno.biblia.ui.theme.HighlightColor
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ReaderUiState(
    val books: List<BookEntity>,
    val current: ChapterRef,
    val verses: List<VerseEntity>,
    val previous: ChapterRef?,
    val next: ChapterRef?,
    val translationName: String,
    val highlights: Map<Int, HighlightColor>,
)

/**
 * A posição de leitura salva nas preferências é a única fonte da verdade: abrir um
 * capítulo grava a posição, e a tela reage a ela. Assim o app sempre reabre onde parou.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ReaderViewModel(
    private val bibleRepository: BibleRepository,
    private val userStudyRepository: UserStudyRepository,
    private val readingPreferences: ReadingPreferences,
) : ViewModel() {

    val settings: StateFlow<ReadingSettings?> = readingPreferences.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val location = readingPreferences.settings
        .map { Triple(it.translationId, it.lastBookId, it.lastChapter) }
        .distinctUntilChanged()

    val uiState: StateFlow<ReaderUiState?> = combine(
        bibleRepository.observeBooks().filter { it.isNotEmpty() },
        location,
        ::Pair,
    ).flatMapLatest { (books, location) ->
        val (translationId, bookId, chapter) = location
        val current = ChapterNavigation.resolve(books, bookId, chapter)
        val chapterState = ReaderUiState(
            books = books,
            current = current,
            verses = bibleRepository.getChapterVerses(
                translationId,
                current.book.id,
                current.chapter,
            ),
            previous = ChapterNavigation.previous(books, current),
            next = ChapterNavigation.next(books, current),
            translationName = bibleRepository.observeTranslations().first()
                .firstOrNull { it.id == translationId }?.name.orEmpty(),
            highlights = emptyMap(),
        )
        // Texto e grifos saem juntos: um capítulo nunca aparece com os grifos de outro.
        userStudyRepository.observeChapterHighlights(current.book.id, current.chapter)
            .map { highlights ->
                chapterState.copy(
                    highlights = highlights.associate {
                        it.verse to HighlightColor.fromHex(it.colorHex)
                    },
                )
            }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun open(ref: ChapterRef) {
        viewModelScope.launch {
            readingPreferences.saveLastLocation(ref.book.id, ref.chapter)
        }
    }

    fun highlight(ref: ChapterRef, verses: Set<Int>, color: HighlightColor) {
        viewModelScope.launch {
            userStudyRepository.setVerseHighlights(ref.book.id, ref.chapter, verses, color.hex)
        }
    }

    fun clearHighlight(ref: ChapterRef, verses: Set<Int>) {
        viewModelScope.launch {
            userStudyRepository.clearVerseHighlights(ref.book.id, ref.chapter, verses)
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as BibleApplication).container
                ReaderViewModel(
                    container.bibleRepository,
                    container.userStudyRepository,
                    container.readingPreferences,
                )
            }
        }
    }
}
