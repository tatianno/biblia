package io.github.tatianno.biblia.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.tatianno.biblia.BibleApplication
import io.github.tatianno.biblia.data.bible.SearchResults
import io.github.tatianno.biblia.data.preferences.ReadingPreferences
import io.github.tatianno.biblia.data.repository.BibleRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn

/** Uma letra só traria quase a Bíblia inteira. */
private const val MIN_QUERY_LENGTH = 2
private const val TYPING_PAUSE_MILLIS = 250L

data class SearchUiState(val query: String, val results: SearchResults)

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class SearchViewModel(
    private val bibleRepository: BibleRepository,
    private val readingPreferences: ReadingPreferences,
) : ViewModel() {
    private val query = MutableStateFlow("")

    /** `null` enquanto não há o que buscar. */
    val uiState: StateFlow<SearchUiState?> = query
        .debounce { if (it.length < MIN_QUERY_LENGTH) 0L else TYPING_PAUSE_MILLIS }
        .mapLatest { text ->
            if (text.length < MIN_QUERY_LENGTH) return@mapLatest null
            val translationId = readingPreferences.settings.first().translationId
            SearchUiState(text, bibleRepository.searchVerses(translationId, text))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun search(text: String) {
        query.value = text.trim()
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as BibleApplication).container
                SearchViewModel(container.bibleRepository, container.readingPreferences)
            }
        }
    }
}
