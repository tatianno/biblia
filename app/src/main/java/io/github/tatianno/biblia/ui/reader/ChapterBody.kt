package io.github.tatianno.biblia.ui.reader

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
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.tatianno.biblia.data.bible.VerseEntity
import io.github.tatianno.biblia.ui.theme.BibliaThemeTokens
import io.github.tatianno.biblia.ui.theme.HighlightColor

private const val LINE_HEIGHT_FACTOR = 1.6f

/** O texto do capítulo, com os grifos pintados atrás das palavras. */
@Composable
fun ChapterBody(
    verses: List<VerseEntity>,
    highlights: Map<Int, HighlightColor>,
    selection: Set<Int>,
    verseInView: Int?,
    fontSizeSp: Float,
    onVerseClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val numberColor = MaterialTheme.colorScheme.primary
    val extras = BibliaThemeTokens.extras
    val currentOnVerseClick by rememberUpdatedState(onVerseClick)
    val chapter = remember(verses, numberColor) {
        buildChapterText(verses, numberColor) { currentOnVerseClick(it) }
    }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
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

    Text(
        text = chapter.text,
        modifier = modifier
            .bringIntoViewRequester(viewRequester)
            .drawBehind {
                val result = layout ?: return@drawBehind
                val fontPx = fontSizeSp.sp.toPx()
                val padding = 3.dp.toPx()
                fun paint(range: TextRange, color: Color) = result.lineRects(range).forEach { line ->
                    val top = line.baseline - fontPx * 1.02f
                    drawRoundRect(
                        color,
                        Offset(line.left - padding, top),
                        Size(
                            line.right - line.left + 2 * padding,
                            fontPx * 1.4f,
                        ),
                        CornerRadius(padding),
                    )
                }
                highlights.forEach { (verse, color) ->
                    chapter.ranges[verse]?.let { paint(it, color.colorFor(extras.isDark)) }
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

private class LineRect(
    val left: Float,
    val right: Float,
    val top: Float,
    val bottom: Float,
    val baseline: Float,
)

/** Área que o trecho ocupa em cada linha. */
private fun TextLayoutResult.lineRects(range: TextRange): List<LineRect> {
    // Ao trocar o texto, o desenho pode vir antes do novo layout.
    if (range.end > layoutInput.text.length) return emptyList()
    val first = getLineForOffset(range.start)
    val last = getLineForOffset(range.end)
    return (first..last).map { line ->
        LineRect(
            left = if (line == first) getHorizontalPosition(range.start, true) else getLineLeft(line),
            right = if (line == last) getHorizontalPosition(range.end, true) else getLineRight(line),
            top = getLineTop(line),
            bottom = getLineBottom(line),
            baseline = getLineBaseline(line),
        )
    }.filter { it.right > it.left }
}
