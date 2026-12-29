package io.github.tatianno.biblia.ui.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.tatianno.biblia.BibleApplication
import io.github.tatianno.biblia.data.bible.ChapterRef
import io.github.tatianno.biblia.data.preferences.ReadingPreferences
import io.github.tatianno.biblia.data.repository.BibleRepository
import io.github.tatianno.biblia.data.repository.UserStudyRepository
import io.github.tatianno.biblia.ui.reader.formatReference
import io.github.tatianno.biblia.ui.theme.HighlightColor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** O que abrir no editor: uma nota existente ou uma nova, ligada a versículos. */
sealed interface NoteTarget {
    data class Existing(val noteId: Long) : NoteTarget
    data class New(val bookId: Int, val chapter: Int, val verses: Set<Int>) : NoteTarget
}

data class NoteEditorState(
    val noteId: Long,
    val ref: ChapterRef,
    val verses: Set<Int>,
    val reference: String,
    val quote: String,
    val quoteColor: HighlightColor?,
    val title: String,
    val body: String,
    val updatedAt: Long?,
)

class NoteEditorViewModel(
    private val target: NoteTarget,
    private val bibleRepository: BibleRepository,
    private val userStudyRepository: UserStudyRepository,
    private val readingPreferences: ReadingPreferences,
) : ViewModel() {

    private val _state = MutableStateFlow<NoteEditorState?>(null)
    val state: StateFlow<NoteEditorState?> = _state.asStateFlow()

    /** Evita que dois toques em Salvar criem duas notas. */
    private var closing = false

    init {
        viewModelScope.launch { _state.value = load() }
    }

    private suspend fun load(): NoteEditorState? {
        val existing = (target as? NoteTarget.Existing)
            ?.let { userStudyRepository.getNoteById(it.noteId) }
        val place = when (target) {
            is NoteTarget.New -> target
            is NoteTarget.Existing -> {
                val link = existing?.links?.firstOrNull() ?: return null
                NoteTarget.New(link.bookId, link.chapter, existing.verses)
            }
        }
        val book = bibleRepository.getBookById(place.bookId) ?: return null
        val ref = ChapterRef(book, place.chapter)
        val translationId = readingPreferences.settings.first().translationId
        val quote = bibleRepository.getChapterVerses(translationId, book.id, place.chapter)
            .filter { it.verse in place.verses }
            .joinToString(" ") { it.text }
        val colors = userStudyRepository.observeChapterHighlights(book.id, place.chapter).first()
            .associate { it.verse to HighlightColor.fromHex(it.colorHex) }
        return NoteEditorState(
            noteId = existing?.note?.id ?: 0L,
            ref = ref,
            verses = place.verses,
            reference = formatReference(ref, place.verses),
            quote = quote,
            quoteColor = place.verses.map { colors[it] }.distinct().singleOrNull(),
            title = existing?.note?.title.orEmpty(),
            body = existing?.note?.body.orEmpty(),
            updatedAt = existing?.note?.updatedAt,
        )
    }

    fun save(title: String, body: String, onSaved: () -> Unit) = closeAfter(onSaved) { note ->
        userStudyRepository.saveNote(
            id = note.noteId,
            title = title,
            body = body,
            bookId = note.ref.book.id,
            chapter = note.ref.chapter,
            verses = note.verses,
        )
    }

    fun delete(onDeleted: () -> Unit) = closeAfter(onDeleted) { note ->
        userStudyRepository.deleteNoteById(note.noteId)
    }

    private fun closeAfter(onDone: () -> Unit, action: suspend (NoteEditorState) -> Unit) {
        val note = _state.value ?: return
        if (closing) return
        closing = true
        viewModelScope.launch {
            action(note)
            onDone()
        }
    }

    companion object {
        fun factory(target: NoteTarget) = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as BibleApplication).container
                NoteEditorViewModel(
                    target,
                    container.bibleRepository,
                    container.userStudyRepository,
                    container.readingPreferences,
                )
            }
        }
    }
}
