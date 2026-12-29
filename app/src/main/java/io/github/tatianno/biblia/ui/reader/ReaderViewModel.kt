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
import io.github.tatianno.biblia.data.preferences.ImageFormat
import io.github.tatianno.biblia.data.preferences.ImageTemplate
import io.github.tatianno.biblia.data.preferences.LineSpacing
import io.github.tatianno.biblia.data.preferences.ReadingPreferences
import io.github.tatianno.biblia.data.preferences.ReadingSettings
import io.github.tatianno.biblia.data.preferences.ThemeMode
import io.github.tatianno.biblia.data.repository.BibleRepository
import io.github.tatianno.biblia.data.repository.UserStudyRepository
import io.github.tatianno.biblia.data.user.NoteWithLinks
import io.github.tatianno.biblia.ui.theme.HighlightColor
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
    val notes: List<NoteWithLinks>,
)

/** Versículo a mostrar assim que o capítulo dele abrir. */
data class VerseTarget(val ref: ChapterRef, val verse: Int)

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
            notes = emptyList(),
        )
        // Texto, grifos e notas saem juntos: um capítulo nunca aparece com os de outro.
        combine(
            userStudyRepository.observeChapterHighlights(current.book.id, current.chapter),
            userStudyRepository.observeChapterNotes(current.book.id, current.chapter),
        ) { highlights, notes ->
            chapterState.copy(
                highlights = highlights.associate {
                    it.verse to HighlightColor.fromHex(it.colorHex)
                },
                notes = notes,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _verseTarget = MutableStateFlow<VerseTarget?>(null)
    val verseTarget: StateFlow<VerseTarget?> = _verseTarget.asStateFlow()

    fun open(ref: ChapterRef, verse: Int? = null) {
        _verseTarget.value = verse?.let { VerseTarget(ref, it) }
        viewModelScope.launch {
            readingPreferences.saveLastLocation(ref.book.id, ref.chapter)
        }
    }

    fun onVerseShown() {
        _verseTarget.value = null
    }

    fun setTheme(themeMode: ThemeMode) {
        viewModelScope.launch { readingPreferences.saveThemeMode(themeMode) }
    }

    fun setFontSize(fontSizeSp: Float) {
        viewModelScope.launch { readingPreferences.saveFontSize(fontSizeSp) }
    }

    fun setLineSpacing(lineSpacing: LineSpacing) {
        viewModelScope.launch { readingPreferences.saveLineSpacing(lineSpacing) }
    }

    fun setImageTemplate(template: ImageTemplate) {
        viewModelScope.launch { readingPreferences.saveImageTemplate(template) }
    }

    fun setImageFormat(format: ImageFormat) {
        viewModelScope.launch { readingPreferences.saveImageFormat(format) }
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
