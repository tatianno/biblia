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
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ReaderUiState(
    val books: List<BookEntity>,
    val current: ChapterRef,
    val verses: List<VerseEntity>,
    val previous: ChapterRef?,
    val next: ChapterRef?,
)

/**
 * A posição de leitura salva nas preferências é a única fonte da verdade: abrir um
 * capítulo grava a posição, e a tela reage a ela. Assim o app sempre reabre onde parou.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ReaderViewModel(
    private val bibleRepository: BibleRepository,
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
    ).mapLatest { (books, location) ->
        val (translationId, bookId, chapter) = location
        val current = ChapterNavigation.resolve(books, bookId, chapter)
        ReaderUiState(
            books = books,
            current = current,
            verses = bibleRepository.getChapterVerses(
                translationId,
                current.book.id,
                current.chapter,
            ),
            previous = ChapterNavigation.previous(books, current),
            next = ChapterNavigation.next(books, current),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun open(ref: ChapterRef) {
        viewModelScope.launch {
            readingPreferences.saveLastLocation(ref.book.id, ref.chapter)
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as BibleApplication).container
                ReaderViewModel(container.bibleRepository, container.readingPreferences)
            }
        }
    }
}
