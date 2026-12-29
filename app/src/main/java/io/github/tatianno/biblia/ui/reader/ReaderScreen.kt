package io.github.tatianno.biblia.ui.reader

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.tatianno.biblia.R
import io.github.tatianno.biblia.data.bible.ChapterRef
import io.github.tatianno.biblia.data.preferences.LineSpacing
import io.github.tatianno.biblia.data.preferences.ReadingSettings
import io.github.tatianno.biblia.data.preferences.ThemeMode
import io.github.tatianno.biblia.ui.settings.ReadingSettingsSheet
import io.github.tatianno.biblia.ui.theme.HighlightColor
import kotlin.math.roundToInt

private val MaxTextWidth = 640.dp

@Composable
fun ReaderScreen(
    state: ReaderUiState,
    verseTarget: VerseTarget?,
    settings: ReadingSettings,
    onVerseShown: () -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onFontSizeChange: (Float) -> Unit,
    onLineSpacingChange: (LineSpacing) -> Unit,
    onAbout: () -> Unit,
    onSearch: () -> Unit,
    onOpenStudies: () -> Unit,
    onNewNote: (ChapterRef, Set<Int>) -> Unit,
    onOpenNote: (Long) -> Unit,
    onCreateImage: (Set<Int>) -> Unit,
    onChoosePassage: () -> Unit,
    onOpenChapter: (ChapterRef) -> Unit,
    onHighlight: (ChapterRef, Set<Int>, HighlightColor) -> Unit,
    onClearHighlight: (ChapterRef, Set<Int>) -> Unit,
) {
    val current = state.current
    val context = LocalContext.current
    // Trocar de capítulo descarta a seleção; girar a tela, não.
    var selection by rememberSaveable(current.book.id, current.chapter) {
        mutableStateOf(emptySet<Int>())
    }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var lastTapped by remember(current) { mutableStateOf<Int?>(null) }
    val notedVerses = remember(state.notes) {
        state.notes.flatMap { note -> note.links.map { it.verseStart } }.toSet()
    }
    // A chave faz cada capítulo começar do topo.
    val scrollState = key(current.book.id, current.chapter) { rememberScrollState() }
    // Mudar a letra muda a altura do texto; a leitura continua no mesmo trecho.
    LaunchedEffect(showSettings, scrollState) {
        if (!showSettings || scrollState.maxValue == 0) return@LaunchedEffect
        val position = scrollState.value.toFloat() / scrollState.maxValue
        snapshotFlow { scrollState.maxValue }
            .collect { scrollState.scrollTo((position * it).roundToInt()) }
    }
    BackHandler(enabled = selection.isNotEmpty()) { selection = emptySet() }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
            ),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PassageSelector(current, onChoosePassage, Modifier.weight(1f))
            IconButton(onSearch) {
                Icon(
                    painterResource(R.drawable.ic_search),
                    stringResource(R.string.search),
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
            val settingsLabel = stringResource(R.string.reading_settings)
            // Em dp para não estourar o botão quando a letra do sistema é grande.
            val labelSize = with(LocalDensity.current) { 18.dp.toSp() }
            IconButton({ showSettings = true }) {
                Text(
                    "Aa",
                    Modifier.clearAndSetSemantics { contentDescription = settingsLabel },
                    fontFamily = FontFamily.Serif,
                    fontSize = labelSize,
                    lineHeight = labelSize,
                )
            }
        }
        key(current.book.id, current.chapter) {
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ChapterHeading(current)
                ChapterBody(
                    verses = state.verses,
                    highlights = state.highlights,
                    notedVerses = notedVerses,
                    selection = selection,
                    verseInView = lastTapped.takeIf { it in selection },
                    verseToShow = verseTarget?.takeIf { it.ref == current }?.verse,
                    onVerseShown = onVerseShown,
                    fontSizeSp = settings.fontSizeSp,
                    lineHeightFactor = settings.lineSpacing.factor,
                    onVerseClick = { verse ->
                        lastTapped = verse
                        selection = if (verse in selection) selection - verse else selection + verse
                    },
                    modifier = Modifier
                        .widthIn(max = MaxTextWidth)
                        .fillMaxWidth()
                        .padding(bottom = 32.dp),
                )
            }
        }
        if (selection.isEmpty()) {
            ChapterFooter(state, onOpenChapter, onOpenStudies)
        } else {
            VerseActions(
                reference = formatReference(current, selection),
                selectedColors = selection.map { state.highlights[it] }.toSet(),
                notes = state.notes.filter { note -> note.verses.any { it in selection } },
                onNoteClick = { noteId ->
                    selection = emptySet()
                    onOpenNote(noteId)
                },
                onAnnotate = {
                    val verses = selection
                    selection = emptySet()
                    onNewNote(current, verses)
                },
                onColorClick = { color ->
                    onHighlight(current, selection, color)
                    selection = emptySet()
                },
                onCopy = {
                    copyVerses(
                        context,
                        formatVersesForCopy(
                            current,
                            state.verses.filter { it.verse in selection },
                            state.translationName,
                        ),
                    )
                    selection = emptySet()
                },
                // A seleção continua, para quem quiser voltar e mudar o trecho.
                onImage = { onCreateImage(selection) },
                onClear = {
                    onClearHighlight(current, selection)
                    selection = emptySet()
                },
                onClose = { selection = emptySet() },
            )
        }
    }
    if (showSettings) {
        ReadingSettingsSheet(
            settings = settings,
            onThemeChange = onThemeChange,
            onFontSizeChange = onFontSizeChange,
            onLineSpacingChange = onLineSpacingChange,
            onAbout = {
                showSettings = false
                onAbout()
            },
            onDismiss = { showSettings = false },
        )
    }
}

@Composable
private fun PassageSelector(
    current: ChapterRef,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // O Box ocupa a sobra da linha; só o nome da passagem é tocável.
    Box(modifier) { PassageButton(current, onClick) }
}

@Composable
private fun PassageButton(current: ChapterRef, onClick: () -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                onClickLabel = stringResource(R.string.choose_passage),
                role = Role.Button,
                onClick = onClick,
            )
            .heightIn(min = 48.dp)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.book_and_chapter, current.book.name, current.chapter),
            Modifier.weight(1f, fill = false),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
        )
        Spacer(Modifier.width(4.dp))
        Icon(
            painterResource(R.drawable.ic_expand),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ChapterHeading(current: ChapterRef) {
    val description = stringResource(R.string.book_and_chapter, current.book.name, current.chapter)
    Column(
        Modifier
            .padding(top = 20.dp, bottom = 24.dp)
            .clearAndSetSemantics {
                heading()
                contentDescription = description
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            current.book.name,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontFamily = FontFamily.Serif,
            fontSize = 17.sp,
            textAlign = TextAlign.Center,
        )
        Text(
            current.chapter.toString(),
            color = MaterialTheme.colorScheme.primary,
            fontFamily = FontFamily.Serif,
            fontSize = 50.sp,
            lineHeight = 58.sp,
        )
        Row(
            Modifier.padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val gold = MaterialTheme.colorScheme.primary
            HorizontalDivider(Modifier.width(74.dp), color = gold)
            Box(
                Modifier
                    .size(6.dp)
                    .rotate(45f)
                    .background(gold),
            )
            HorizontalDivider(Modifier.width(74.dp), color = gold)
        }
    }
}

@Composable
private fun ChapterFooter(
    state: ReaderUiState,
    onOpenChapter: (ChapterRef) -> Unit,
    onOpenStudies: () -> Unit,
) {
    HorizontalDivider(
        Modifier.padding(horizontal = 24.dp),
        color = MaterialTheme.colorScheme.outline,
    )
    Row(
        Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
            .heightIn(min = 56.dp)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Lados com o mesmo peso mantêm o marcador no centro, mesmo nas pontas da Bíblia.
        Box(Modifier.weight(1f)) { state.previous?.let { ChapterButton(it, state.current, false, onOpenChapter) } }
        IconButton(onOpenStudies) {
            Icon(
                painterResource(R.drawable.ic_studies),
                stringResource(R.string.studies_title),
                tint = MaterialTheme.colorScheme.onBackground,
            )
        }
        Box(Modifier.weight(1f), Alignment.CenterEnd) { state.next?.let { ChapterButton(it, state.current, true, onOpenChapter) } }
    }
}

@Composable
private fun ChapterButton(
    target: ChapterRef,
    current: ChapterRef,
    forward: Boolean,
    onOpenChapter: (ChapterRef) -> Unit,
) {
    val fullName = stringResource(R.string.book_and_chapter, target.book.name, target.chapter)
    val label = if (target.book == current.book) target.chapter.toString() else fullName
    val description = stringResource(
        if (forward) R.string.next_chapter else R.string.previous_chapter,
        fullName,
    )
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button) { onOpenChapter(target) }
            .heightIn(min = 48.dp)
            .widthIn(min = 64.dp)
            .padding(horizontal = 12.dp)
            .semantics(mergeDescendants = true) { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(
            4.dp,
            if (forward) Alignment.End else Alignment.Start,
        ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!forward) Icon(painterResource(R.drawable.ic_previous), null, Modifier.size(20.dp), color)
        Text(
            label,
            Modifier.clearAndSetSemantics { },
            color = color,
            style = MaterialTheme.typography.bodyMedium,
        )
        if (forward) Icon(painterResource(R.drawable.ic_next), null, Modifier.size(20.dp), color)
    }
}
