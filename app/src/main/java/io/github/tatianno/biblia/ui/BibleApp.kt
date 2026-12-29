package io.github.tatianno.biblia.ui

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import io.github.tatianno.biblia.data.bible.ChapterRef
import io.github.tatianno.biblia.ui.reader.ReaderScreen
import io.github.tatianno.biblia.ui.reader.ReaderUiState
import io.github.tatianno.biblia.ui.selector.BooksScreen
import io.github.tatianno.biblia.ui.selector.ChaptersScreen
import io.github.tatianno.biblia.ui.theme.HighlightColor

private object Routes {
    const val READER = "reader"
    const val BOOKS = "books"
    const val BOOK_ID = "bookId"
    const val CHAPTERS = "chapters/{$BOOK_ID}"

    fun chapters(bookId: Int) = "chapters/$bookId"
}

@Composable
fun BibleApp(
    state: ReaderUiState,
    fontSizeSp: Float,
    onOpenChapter: (ChapterRef) -> Unit,
    onHighlight: (ChapterRef, Set<Int>, HighlightColor) -> Unit,
    onClearHighlight: (ChapterRef, Set<Int>) -> Unit,
) {
    val navController = rememberNavController()

    fun openFromSelector(ref: ChapterRef) {
        onOpenChapter(ref)
        navController.popBackStack(Routes.READER, inclusive = false)
    }

    NavHost(navController, startDestination = Routes.READER) {
        composable(Routes.READER) {
            ReaderScreen(
                state = state,
                fontSizeSp = fontSizeSp,
                onChoosePassage = {
                    navController.navigate(Routes.BOOKS) { launchSingleTop = true }
                },
                onOpenChapter = onOpenChapter,
                onHighlight = onHighlight,
                onClearHighlight = onClearHighlight,
            )
        }
        composable(Routes.BOOKS) {
            BooksScreen(
                books = state.books,
                currentBook = state.current.book,
                onBack = { navController.popBackStack(Routes.READER, inclusive = false) },
                onBookClick = { book ->
                    if (book.chaptersCount == 1) {
                        openFromSelector(ChapterRef(book, 1))
                    } else {
                        navController.navigate(Routes.chapters(book.id)) { launchSingleTop = true }
                    }
                },
            )
        }
        composable(
            Routes.CHAPTERS,
            arguments = listOf(navArgument(Routes.BOOK_ID) { type = NavType.IntType }),
        ) { entry ->
            val bookId = entry.arguments?.getInt(Routes.BOOK_ID)
            val book = state.books.first { it.id == bookId }
            ChaptersScreen(
                book = book,
                current = state.current,
                onBack = { navController.popBackStack(Routes.BOOKS, inclusive = false) },
                onChapterClick = { chapter -> openFromSelector(ChapterRef(book, chapter)) },
            )
        }
    }
}
