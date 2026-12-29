package io.github.tatianno.biblia.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.tatianno.biblia.R
import io.github.tatianno.biblia.data.bible.SearchTerm
import io.github.tatianno.biblia.data.bible.VerseSearchResult
import io.github.tatianno.biblia.data.bible.findMatches
import io.github.tatianno.biblia.data.bible.searchExcerpt
import io.github.tatianno.biblia.ui.components.BackButton
import io.github.tatianno.biblia.ui.components.EmptyMessage
import io.github.tatianno.biblia.ui.components.HighlightedText
import io.github.tatianno.biblia.ui.theme.HighlightColor
import java.text.NumberFormat
import java.util.Locale

private val Portuguese = Locale.forLanguageTag("pt-BR")

@Composable
fun SearchScreen(
    state: SearchUiState?,
    onQueryChange: (String) -> Unit,
    onBack: () -> Unit,
    onOpenResult: (VerseSearchResult) -> Unit,
) {
    val query = rememberTextFieldState()
    LaunchedEffect(query) { snapshotFlow { query.text.toString() }.collect(onQueryChange) }
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
    ) {
        Row(
            Modifier.padding(start = 4.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BackButton(onBack)
            SearchField(query, Modifier.weight(1f))
        }
        when {
            query.text.isBlank() -> EmptyMessage(
                stringResource(R.string.search_empty_title),
                stringResource(R.string.search_empty_hint),
            )
            state == null -> Unit
            state.results.total == 0 -> EmptyMessage(
                stringResource(R.string.search_no_results),
                stringResource(R.string.search_no_results_hint),
            )
            else -> Results(state, onOpenResult)
        }
    }
}

@Composable
private fun SearchField(query: TextFieldState, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val style = MaterialTheme.typography.bodyMedium.copy(fontSize = 17.sp, lineHeight = 24.sp)
    val hint = stringResource(R.string.search_hint)
    val focus = remember { FocusRequester() }
    // Ao voltar para uma busca já feita, o teclado não cobre os resultados.
    LaunchedEffect(Unit) { if (query.text.isEmpty()) focus.requestFocus() }
    Row(
        modifier
            .clip(CircleShape)
            .background(colors.primaryContainer)
            .heightIn(min = 48.dp)
            .padding(start = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicTextField(
            state = query,
            modifier = Modifier
                .weight(1f)
                .focusRequester(focus)
                .semantics { contentDescription = hint }
                .testTag("search_field"),
            textStyle = style.copy(color = colors.onBackground),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            lineLimits = TextFieldLineLimits.SingleLine,
            cursorBrush = SolidColor(colors.primary),
            decorator = { field ->
                Box {
                    if (query.text.isEmpty()) Text(hint, color = colors.onSurfaceVariant, style = style)
                    field()
                }
            },
        )
        if (query.text.isNotEmpty()) {
            IconButton({
                query.clearText()
                focus.requestFocus()
            }) {
                Icon(
                    painterResource(R.drawable.ic_close),
                    stringResource(R.string.clear_search),
                    tint = colors.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun Results(state: SearchUiState, onOpenResult: (VerseSearchResult) -> Unit) {
    val results = state.results
    val listState = rememberLazyListState()
    val focusManager = LocalFocusManager.current
    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) focusManager.clearFocus()
    }
    // Uma busca nova começa do topo; a mesma busca reaberta fica onde estava.
    var shownQuery by rememberSaveable { mutableStateOf(state.query) }
    LaunchedEffect(state.query) {
        if (state.query != shownQuery) {
            shownQuery = state.query
            listState.scrollToItem(0)
        }
    }
    LazyColumn(
        Modifier.testTag("search_results"),
        state = listState,
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        item {
            Text(
                pluralStringResource(
                    R.plurals.verses_found,
                    results.total,
                    NumberFormat.getIntegerInstance(Portuguese).format(results.total),
                ),
                Modifier
                    .padding(start = 24.dp, end = 24.dp, top = 12.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        items(results.verses, key = { it.id }) { result ->
            ResultItem(result, results.terms) { onOpenResult(result) }
        }
        if (results.verses.size < results.total) {
            item {
                Text(
                    stringResource(R.string.search_truncated, results.verses.size),
                    Modifier.padding(24.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
private fun ResultItem(result: VerseSearchResult, terms: List<SearchTerm>, onClick: () -> Unit) {
    val excerpt = remember(result.text, terms) { searchExcerpt(result.text, terms) }
    val matches = remember(excerpt, terms) {
        findMatches(excerpt, terms).map { TextRange(it.first, it.last + 1) }
    }
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp),
    ) {
        Text(
            "${result.bookName} ${result.chapter}:${result.verse}",
            Modifier.padding(top = 14.dp, bottom = 4.dp),
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.labelLarge,
        )
        HighlightedText(excerpt, HighlightColor.GOLD, maxLines = 3, parts = matches)
        HorizontalDivider(
            Modifier.padding(top = 14.dp),
            color = MaterialTheme.colorScheme.outline,
        )
    }
}
