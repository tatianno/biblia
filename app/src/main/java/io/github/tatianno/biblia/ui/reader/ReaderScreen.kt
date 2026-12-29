package io.github.tatianno.biblia.ui.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.tatianno.biblia.R
import io.github.tatianno.biblia.data.bible.ChapterRef

private const val LINE_HEIGHT_FACTOR = 1.6f
private val MaxTextWidth = 640.dp

@Composable
fun ReaderScreen(
    state: ReaderUiState,
    fontSizeSp: Float,
    onChoosePassage: () -> Unit,
    onOpenChapter: (ChapterRef) -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
    ) {
        PassageSelector(state.current, onChoosePassage)
        // A chave faz cada capítulo começar do topo.
        key(state.current.book.id, state.current.chapter) {
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ChapterHeading(state.current)
                val numberColor = MaterialTheme.colorScheme.primary
                val text = remember(state.verses, numberColor) {
                    buildChapterText(state.verses, numberColor)
                }
                Text(
                    text = text,
                    modifier = Modifier
                        .widthIn(max = MaxTextWidth)
                        .fillMaxWidth()
                        .padding(bottom = 32.dp)
                        .testTag("chapter_text"),
                    color = MaterialTheme.colorScheme.onBackground,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = fontSizeSp.sp,
                        lineHeight = (fontSizeSp * LINE_HEIGHT_FACTOR).sp,
                    ),
                )
            }
        }
        ChapterFooter(state, onOpenChapter)
    }
}

@Composable
private fun PassageSelector(current: ChapterRef, onClick: () -> Unit) {
    Row(
        Modifier
            .padding(horizontal = 12.dp, vertical = 4.dp)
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
            color = MaterialTheme.colorScheme.onBackground,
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
private fun ChapterFooter(state: ReaderUiState, onOpenChapter: (ChapterRef) -> Unit) {
    HorizontalDivider(
        Modifier.padding(horizontal = 24.dp),
        color = MaterialTheme.colorScheme.outline,
    )
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // O Box vazio mantém o outro botão no seu lado nas pontas da Bíblia.
        Box { state.previous?.let { ChapterButton(it, state.current, false, onOpenChapter) } }
        Box { state.next?.let { ChapterButton(it, state.current, true, onOpenChapter) } }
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
