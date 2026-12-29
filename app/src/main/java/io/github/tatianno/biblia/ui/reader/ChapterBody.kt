package io.github.tatianno.biblia.ui.reader

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.tatianno.biblia.data.bible.VerseEntity
import io.github.tatianno.biblia.ui.components.drawHighlight
import io.github.tatianno.biblia.ui.components.lineRects
import io.github.tatianno.biblia.ui.theme.BibliaThemeTokens
import io.github.tatianno.biblia.ui.theme.HighlightColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first

private const val LINE_HEIGHT_FACTOR = 1.6f
private const val FLASH_ALPHA = 0.26f
private const val FLASH_HOLD_MILLIS = 1_200L
private const val FLASH_FADE_MILLIS = 1_200

/** O texto do capítulo, com os grifos pintados atrás das palavras. */
@Composable
fun ChapterBody(
    verses: List<VerseEntity>,
    highlights: Map<Int, HighlightColor>,
    notedVerses: Set<Int>,
    selection: Set<Int>,
    verseInView: Int?,
    verseToShow: Int?,
    onVerseShown: () -> Unit,
    fontSizeSp: Float,
    onVerseClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val numberColor = MaterialTheme.colorScheme.primary
    val extras = BibliaThemeTokens.extras
    val currentOnVerseClick by rememberUpdatedState(onVerseClick)
    val chapter = remember(verses, numberColor, notedVerses) {
        buildChapterText(verses, numberColor, notedVerses) { currentOnVerseClick(it) }
    }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val density = LocalDensity.current
    var flashedVerse by remember { mutableStateOf<Int?>(null) }
    val flashAlpha = remember { Animatable(0f) }
    val viewRequester = remember { BringIntoViewRequester() }

    // As ações cobrem parte da tela; o versículo tocado continua à vista.
    LaunchedEffect(verseInView) {
        val range = chapter.ranges[verseInView] ?: return@LaunchedEffect
        withFrameNanos { }
        val lines = layout?.lineRects(range).orEmpty()
        if (lines.isEmpty()) return@LaunchedEffect
        viewRequester.bringIntoView(
            Rect(0f, lines.first().top, lines.last().right, lines.last().bottom),
        )
    }

    // Vindo de outra tela, a passagem aparece com espaço para ler o que vem depois.
    LaunchedEffect(verseToShow) {
        val range = chapter.ranges[verseToShow] ?: return@LaunchedEffect
        val result = snapshotFlow { layout }.filterNotNull().first()
        withFrameNanos { }
        val top = result.getLineTop(result.getLineForOffset(range.start))
        with(density) {
            viewRequester.bringIntoView(
                Rect(0f, top - 24.dp.toPx(), 1f, top + 320.dp.toPx()),
            )
        }
        flashedVerse = verseToShow
        onVerseShown()
    }

    // Um realce que some sozinho mostra qual era o versículo procurado.
    LaunchedEffect(flashedVerse) {
        if (flashedVerse == null) return@LaunchedEffect
        flashAlpha.snapTo(FLASH_ALPHA)
        delay(FLASH_HOLD_MILLIS)
        flashAlpha.animateTo(0f, tween(FLASH_FADE_MILLIS))
        flashedVerse = null
    }

    Text(
        text = chapter.text,
        modifier = modifier
            .bringIntoViewRequester(viewRequester)
            .drawBehind {
                val result = layout ?: return@drawBehind
                val fontPx = fontSizeSp.sp.toPx()
                fun paint(range: TextRange, color: Color) =
                    result.lineRects(range).forEach { drawHighlight(it, fontPx, color) }
                highlights.forEach { (verse, color) ->
                    chapter.ranges[verse]?.let { paint(it, color.colorFor(extras.isDark)) }
                }
                chapter.ranges[flashedVerse]?.let {
                    paint(it, numberColor.copy(alpha = flashAlpha.value))
                }
                selection.forEach { verse ->
                    val range = chapter.ranges[verse] ?: return@forEach
                    if (verse !in highlights) paint(range, extras.selectionTint)
                    result.lineRects(range).forEach { line ->
                        val y = line.baseline + fontPx * 0.36f
                        drawLine(
                            numberColor,
                            Offset(line.left, y),
                            Offset(line.right, y),
                            strokeWidth = 1.5.dp.toPx(),
                            cap = StrokeCap.Round,
                            pathEffect = PathEffect.dashPathEffect(
                                floatArrayOf(1.5.dp.toPx(), 3.5.dp.toPx()),
                            ),
                        )
                    }
                }
            }
            .testTag("chapter_text"),
        color = MaterialTheme.colorScheme.onBackground,
        style = MaterialTheme.typography.bodyLarge.copy(
            fontSize = fontSizeSp.sp,
            lineHeight = (fontSizeSp * LINE_HEIGHT_FACTOR).sp,
        ),
        onTextLayout = { layout = it },
    )
}
