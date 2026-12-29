package io.github.tatianno.biblia.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import io.github.tatianno.biblia.data.bible.ChapterRef
import io.github.tatianno.biblia.data.preferences.ReadingSettings
import io.github.tatianno.biblia.ui.about.AboutScreen
import io.github.tatianno.biblia.ui.backup.BackupScreen
import io.github.tatianno.biblia.ui.backup.BackupViewModel
import io.github.tatianno.biblia.ui.image.VerseImageScreen
import io.github.tatianno.biblia.ui.image.verseImageContent
import io.github.tatianno.biblia.ui.notes.NoteEditorScreen
import io.github.tatianno.biblia.ui.notes.NoteEditorViewModel
import io.github.tatianno.biblia.ui.notes.NoteTarget
import io.github.tatianno.biblia.ui.reader.ReaderScreen
import io.github.tatianno.biblia.ui.reader.ReaderUiState
import io.github.tatianno.biblia.ui.reader.ReaderViewModel
import io.github.tatianno.biblia.ui.search.SearchScreen
import io.github.tatianno.biblia.ui.search.SearchViewModel
import io.github.tatianno.biblia.ui.selector.BooksScreen
import io.github.tatianno.biblia.ui.selector.ChaptersScreen
import io.github.tatianno.biblia.ui.studies.StudiesScreen
import io.github.tatianno.biblia.ui.studies.StudiesViewModel

private object Routes {
    const val BOOK_ID = "bookId"
    const val CHAPTER = "chapter"
    const val VERSES = "verses"
    const val NOTE_ID = "noteId"

    const val READER = "reader"
    const val BOOKS = "books"
    const val CHAPTERS = "chapters/{$BOOK_ID}"
    const val STUDIES = "studies"
    const val SEARCH = "search"
    const val ABOUT = "about"
    const val BACKUP = "backup"
    const val IMAGE = "image/{$VERSES}"
    const val NOTE = "note/{$NOTE_ID}"
    const val NEW_NOTE = "new-note/{$BOOK_ID}/{$CHAPTER}/{$VERSES}"

    fun chapters(bookId: Int) = "chapters/$bookId"
    fun image(verses: Set<Int>) = "image/${verses.sorted().joinToString(",")}"
    fun note(noteId: Long) = "note/$noteId"
    fun newNote(ref: ChapterRef, verses: Set<Int>) =
        "new-note/${ref.book.id}/${ref.chapter}/${verses.joinToString(",")}"
}

private fun intArgument(name: String) = navArgument(name) { type = NavType.IntType }

@Composable
fun BibleApp(state: ReaderUiState, settings: ReadingSettings, reader: ReaderViewModel) {
    val navController = rememberNavController()

    fun openInReader(ref: ChapterRef, verse: Int? = null) {
        reader.open(ref, verse)
        navController.popBackStack(Routes.READER, inclusive = false)
    }

    fun openNote(noteId: Long) =
        navController.navigate(Routes.note(noteId)) { launchSingleTop = true }

    NavHost(navController, startDestination = Routes.READER) {
        composable(Routes.READER) {
            val verseTarget by reader.verseTarget.collectAsStateWithLifecycle()
            ReaderScreen(
                state = state,
                verseTarget = verseTarget,
                settings = settings,
                onVerseShown = reader::onVerseShown,
                onThemeChange = reader::setTheme,
                onFontSizeChange = reader::setFontSize,
                onLineSpacingChange = reader::setLineSpacing,
                onAbout = { navController.navigate(Routes.ABOUT) { launchSingleTop = true } },
                onSearch = {
                    navController.navigate(Routes.SEARCH) {
                        launchSingleTop = true
                        // Quem abriu um resultado volta à mesma lista, no mesmo ponto.
                        restoreState = true
                    }
                },
                onOpenStudies = {
                    navController.navigate(Routes.STUDIES) { launchSingleTop = true }
                },
                onNewNote = { ref, verses ->
                    navController.navigate(Routes.newNote(ref, verses)) { launchSingleTop = true }
                },
                onOpenNote = ::openNote,
                onCreateImage = { verses ->
                    navController.navigate(Routes.image(verses)) { launchSingleTop = true }
                },
                onChoosePassage = {
                    navController.navigate(Routes.BOOKS) { launchSingleTop = true }
                },
                onOpenChapter = { reader.open(it) },
                onHighlight = reader::highlight,
                onClearHighlight = reader::clearHighlight,
            )
        }
        composable(Routes.BOOKS) {
            BooksScreen(
                books = state.books,
                currentBook = state.current.book,
                onBack = { navController.popBackStack(Routes.READER, inclusive = false) },
                onBookClick = { book ->
                    if (book.chaptersCount == 1) {
                        openInReader(ChapterRef(book, 1))
                    } else {
                        navController.navigate(Routes.chapters(book.id)) { launchSingleTop = true }
                    }
                },
            )
        }
        composable(Routes.CHAPTERS, listOf(intArgument(Routes.BOOK_ID))) { entry ->
            val bookId = entry.arguments?.getInt(Routes.BOOK_ID)
            val book = state.books.first { it.id == bookId }
            ChaptersScreen(
                book = book,
                current = state.current,
                onBack = { navController.popBackStack(Routes.BOOKS, inclusive = false) },
                onChapterClick = { chapter -> openInReader(ChapterRef(book, chapter)) },
            )
        }
        composable(Routes.STUDIES) {
            val studies: StudiesViewModel = viewModel(factory = StudiesViewModel.Factory)
            val studiesState by studies.uiState.collectAsStateWithLifecycle()
            StudiesScreen(
                state = studiesState,
                onBack = { navController.popBackStack(Routes.READER, inclusive = false) },
                onOpenPassage = { ref, verse -> openInReader(ref, verse) },
                onOpenNote = ::openNote,
                onBackup = { navController.navigate(Routes.BACKUP) { launchSingleTop = true } },
            )
        }
        composable(Routes.BACKUP) {
            val backup: BackupViewModel = viewModel(factory = BackupViewModel.Factory)
            val counts by backup.counts.collectAsStateWithLifecycle()
            val status by backup.status.collectAsStateWithLifecycle()
            BackupScreen(
                counts = counts,
                status = status,
                onExport = backup::export,
                onRead = backup::read,
                onImport = backup::import,
                onNoFilePicker = backup::onNoFilePicker,
                onDismiss = backup::dismiss,
                onBack = { navController.popBackStack(Routes.STUDIES, inclusive = false) },
            )
        }
        composable(Routes.IMAGE) { entry ->
            val verses = entry.arguments?.getString(Routes.VERSES).orEmpty()
                .split(",").map { it.toInt() }.toSet()
            VerseImageScreen(
                content = remember(state.current, state.verses, verses) {
                    verseImageContent(
                        state.current,
                        state.verses.filter { it.verse in verses },
                        state.translationName,
                    )
                },
                template = settings.imageTemplate,
                format = settings.imageFormat,
                onTemplateChange = reader::setImageTemplate,
                onFormatChange = reader::setImageFormat,
                onBack = { navController.popBackStack(Routes.READER, inclusive = false) },
            )
        }
        composable(Routes.ABOUT) {
            AboutScreen(
                onBack = { navController.popBackStack(Routes.READER, inclusive = false) },
            )
        }
        composable(Routes.SEARCH) {
            val search: SearchViewModel = viewModel(factory = SearchViewModel.Factory)
            val searchState by search.uiState.collectAsStateWithLifecycle()
            SearchScreen(
                state = searchState,
                onQueryChange = search::search,
                onBack = { navController.popBackStack(Routes.READER, inclusive = false) },
                onOpenResult = { result ->
                    val book = state.books.first { it.id == result.bookId }
                    reader.open(ChapterRef(book, result.chapter), result.verse)
                    navController.popBackStack(Routes.READER, inclusive = false, saveState = true)
                },
            )
        }
        composable(
            Routes.NOTE,
            listOf(navArgument(Routes.NOTE_ID) { type = NavType.LongType }),
        ) { entry ->
            NoteEditor(NoteTarget.Existing(entry.arguments?.getLong(Routes.NOTE_ID) ?: 0L)) {
                navController.popBackStack(Routes.NOTE, inclusive = true)
            }
        }
        composable(
            Routes.NEW_NOTE,
            listOf(intArgument(Routes.BOOK_ID), intArgument(Routes.CHAPTER)),
        ) { entry ->
            val arguments = requireNotNull(entry.arguments)
            val target = NoteTarget.New(
                arguments.getInt(Routes.BOOK_ID),
                arguments.getInt(Routes.CHAPTER),
                arguments.getString(Routes.VERSES).orEmpty().split(",").map { it.toInt() }.toSet(),
            )
            NoteEditor(target) { navController.popBackStack(Routes.NEW_NOTE, inclusive = true) }
        }
    }
}

@Composable
private fun NoteEditor(target: NoteTarget, onClose: () -> Unit) {
    val editor: NoteEditorViewModel = viewModel(factory = NoteEditorViewModel.factory(target))
    val note by editor.state.collectAsStateWithLifecycle()
    NoteEditorScreen(
        state = note,
        onSave = { title, body -> editor.save(title, body, onClose) },
        onDelete = { editor.delete(onClose) },
        onClose = onClose,
    )
}
