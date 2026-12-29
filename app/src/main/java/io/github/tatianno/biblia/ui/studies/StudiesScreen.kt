package io.github.tatianno.biblia.ui.studies

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.tatianno.biblia.R
import io.github.tatianno.biblia.data.bible.ChapterRef
import io.github.tatianno.biblia.ui.components.BackButton
import io.github.tatianno.biblia.ui.components.HighlightedText
import io.github.tatianno.biblia.ui.theme.BibliaThemeTokens
import io.github.tatianno.biblia.ui.theme.HighlightColor

private val Tabs = listOf(R.string.highlights_tab, R.string.notes_tab)

@Composable
fun StudiesScreen(
    state: StudiesUiState?,
    onBack: () -> Unit,
    onOpenPassage: (ChapterRef, Int) -> Unit,
    onOpenNote: (Long) -> Unit,
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var color by rememberSaveable { mutableStateOf<HighlightColor?>(null) }
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
    ) {
        Row(Modifier.padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
            BackButton(onBack)
            Text(
                stringResource(R.string.studies_title),
                Modifier.padding(start = 4.dp),
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
            )
        }
        PrimaryTabRow(tab, containerColor = MaterialTheme.colorScheme.background) {
            Tabs.forEachIndexed { index, label ->
                Tab(
                    selected = index == tab,
                    onClick = { tab = index },
                    text = { Text(stringResource(label)) },
                    selectedContentColor = MaterialTheme.colorScheme.onBackground,
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (state == null) return@Column
        if (tab == 0) {
            Highlights(state.highlights, color, { color = it }, onOpenPassage)
        } else {
            Notes(state.notes, onOpenPassage, onOpenNote)
        }
    }
}

@Composable
private fun Highlights(
    highlights: List<HighlightItem>,
    color: HighlightColor?,
    onColorChange: (HighlightColor?) -> Unit,
    onOpenPassage: (ChapterRef, Int) -> Unit,
) {
    if (highlights.isEmpty()) {
        EmptyMessage(stringResource(R.string.no_highlights), stringResource(R.string.no_highlights_hint))
        return
    }
    ColorFilter(color, onColorChange)
    val visible = if (color == null) highlights else highlights.filter { it.passage.color == color }
    if (visible.isEmpty() && color != null) {
        EmptyMessage(stringResource(R.string.no_highlights_in_color, color.label), null)
        return
    }
    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
        items(visible, key = { it.passage.key }) { item ->
            Column(
                Modifier
                    .fillMaxWidth()
                    .clickable { onOpenPassage(item.passage.ref, item.passage.verses.first) }
                    .padding(horizontal = 24.dp),
            ) {
                Reference(item.reference, Modifier.padding(top = 16.dp, bottom = 6.dp))
                HighlightedText(item.text, item.passage.color, maxLines = 3)
                ItemDivider(Modifier.padding(top = 16.dp))
            }
        }
    }
}

@Composable
private fun Notes(
    notes: List<NoteItem>,
    onOpenPassage: (ChapterRef, Int) -> Unit,
    onOpenNote: (Long) -> Unit,
) {
    if (notes.isEmpty()) {
        EmptyMessage(stringResource(R.string.no_notes), stringResource(R.string.no_notes_hint))
        return
    }
    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
        items(notes, key = { it.id }) { note ->
            Column(
                Modifier
                    .clickable(onClickLabel = stringResource(R.string.open_note)) { onOpenNote(note.id) }
                    .padding(start = 24.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(
                        Modifier
                            .weight(1f)
                            .padding(vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Reference(note.reference)
                        note.title?.let {
                            Text(
                                it,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.titleLarge,
                            )
                        }
                        if (note.body.isNotEmpty()) {
                            Text(
                                note.body,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 15.sp,
                                    lineHeight = 22.sp,
                                ),
                            )
                        }
                    }
                    IconButton(
                        onClick = { onOpenPassage(note.ref, note.firstVerse) },
                        modifier = Modifier.padding(horizontal = 12.dp),
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_passage),
                            stringResource(R.string.open_passage, note.reference),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                ItemDivider(Modifier.padding(end = 24.dp))
            }
        }
    }
}

@Composable
private fun ColorFilter(selected: HighlightColor?, onSelect: (HighlightColor?) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 18.dp, top = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .clip(CircleShape)
                .background(if (selected == null) colors.secondary else colors.surfaceVariant)
                .selectable(selected = selected == null, role = Role.RadioButton) { onSelect(null) }
                .height(48.dp)
                .padding(horizontal = 18.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                stringResource(R.string.all_colors),
                color = if (selected == null) colors.background else colors.onBackground,
                style = MaterialTheme.typography.labelLarge,
            )
        }
        HighlightColor.entries.forEach { color ->
            val description = stringResource(R.string.filter_by_color, color.label)
            Box(
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .selectable(selected = color == selected, role = Role.RadioButton) {
                        onSelect(color)
                    }
                    .semantics { contentDescription = description }
                    .padding(7.dp)
                    .clip(CircleShape)
                    .background(color.colorFor(BibliaThemeTokens.extras.isDark))
                    .border(
                        if (color == selected) 2.5.dp else 1.dp,
                        if (color == selected) colors.primary else colors.onBackground.copy(alpha = 0.14f),
                        CircleShape,
                    ),
            )
        }
    }
}

@Composable
private fun Reference(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier,
        color = MaterialTheme.colorScheme.primary,
        style = MaterialTheme.typography.labelLarge,
    )
}

@Composable
private fun ItemDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(modifier, color = MaterialTheme.colorScheme.outline)
}

@Composable
private fun EmptyMessage(title: String, hint: String?) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 40.dp, vertical = 96.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        if (hint != null) {
            Text(
                hint,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
        }
    }
}
