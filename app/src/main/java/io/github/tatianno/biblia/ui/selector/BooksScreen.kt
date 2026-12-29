package io.github.tatianno.biblia.ui.selector

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.tatianno.biblia.R
import io.github.tatianno.biblia.data.bible.BookEntity
import io.github.tatianno.biblia.ui.components.BackButton

private val Testaments = listOf("AT" to R.string.old_testament, "NT" to R.string.new_testament)

@Composable
fun BooksScreen(
    books: List<BookEntity>,
    currentBook: BookEntity,
    onBack: () -> Unit,
    onBookClick: (BookEntity) -> Unit,
) {
    var testament by rememberSaveable { mutableStateOf(currentBook.testament) }
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
    ) {
        Row(Modifier.padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
            BackButton(onBack)
            Text(
                stringResource(R.string.books_title),
                Modifier.padding(start = 4.dp),
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
            )
        }
        PrimaryTabRow(
            selectedTabIndex = Testaments.indexOfFirst { it.first == testament },
            containerColor = MaterialTheme.colorScheme.background,
        ) {
            Testaments.forEach { (code, label) ->
                Tab(
                    selected = code == testament,
                    onClick = { testament = code },
                    text = { Text(stringResource(label)) },
                    selectedContentColor = MaterialTheme.colorScheme.onBackground,
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        key(testament) {
            val visibleBooks = books.filter { it.testament == testament }
            // Abre com o livro atual à vista, mostrando também alguns anteriores.
            val listState = rememberLazyListState(
                (visibleBooks.indexOf(currentBook) - 3).coerceAtLeast(0),
            )
            LazyColumn(
                Modifier
                    .fillMaxSize()
                    .testTag("books_list"),
                state = listState,
                contentPadding = PaddingValues(12.dp),
            ) {
                items(visibleBooks, key = { it.id }) { book ->
                    BookRow(book, selected = book == currentBook) { onBookClick(book) }
                }
            }
        }
    }
}

@Composable
private fun BookRow(book: BookEntity, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val chapters = pluralStringResource(
        R.plurals.chapters_count,
        book.chaptersCount,
        book.chaptersCount,
    )
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) colors.primaryContainer else colors.background)
            .selectable(selected = selected, role = Role.Button, onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            book.name,
            Modifier.weight(1f),
            color = if (selected) colors.primary else colors.onBackground,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
        )
        Text(
            book.chaptersCount.toString(),
            Modifier.semantics { contentDescription = chapters },
            color = if (selected) colors.primary else colors.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
