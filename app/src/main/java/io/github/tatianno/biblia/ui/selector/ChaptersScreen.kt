package io.github.tatianno.biblia.ui.selector

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.tatianno.biblia.R
import io.github.tatianno.biblia.data.bible.BookEntity
import io.github.tatianno.biblia.data.bible.ChapterRef
import io.github.tatianno.biblia.ui.components.BackButton

@Composable
fun ChaptersScreen(
    book: BookEntity,
    current: ChapterRef,
    onBack: () -> Unit,
    onChapterClick: (Int) -> Unit,
) {
    val currentChapter = current.chapter.takeIf { current.book == book }
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
    ) {
        BackButton(onBack, Modifier.padding(4.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
        ) {
            Text(
                book.name,
                Modifier
                    .weight(1f)
                    .alignByBaseline()
                    .semantics { heading() },
                fontFamily = FontFamily.Serif,
                fontSize = 28.sp,
                lineHeight = 36.sp,
            )
            Text(
                pluralStringResource(
                    R.plurals.chapters_count,
                    book.chaptersCount,
                    book.chaptersCount,
                ),
                Modifier
                    .padding(start = 12.dp)
                    .alignByBaseline(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 52.dp),
            modifier = Modifier
                .fillMaxSize()
                .testTag("chapters_grid"),
            // Abre com o capítulo atual à vista.
            state = rememberLazyGridState(((currentChapter ?: 1) - 21).coerceAtLeast(0)),
            contentPadding = PaddingValues(24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items((1..book.chaptersCount).toList()) { chapter ->
                ChapterCell(chapter, chapter == currentChapter) { onChapterClick(chapter) }
            }
        }
    }
}

@Composable
private fun ChapterCell(chapter: Int, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val description = stringResource(R.string.chapter_number, chapter)
    Box(contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(if (selected) colors.primary else colors.surfaceVariant)
                .selectable(selected = selected, role = Role.Button, onClick = onClick)
                .semantics { contentDescription = description },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                chapter.toString(),
                color = if (selected) colors.onPrimary else colors.onBackground,
                fontFamily = FontFamily.Serif,
                fontSize = 17.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            )
        }
    }
}
