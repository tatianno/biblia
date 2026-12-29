package io.github.tatianno.biblia.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.tatianno.biblia.ui.theme.BibliaThemeTokens
import io.github.tatianno.biblia.ui.theme.HighlightColor

class LineRect(
    val left: Float,
    val right: Float,
    val top: Float,
    val bottom: Float,
    val baseline: Float,
)

/** Área que o trecho ocupa em cada linha. */
fun TextLayoutResult.lineRects(range: TextRange): List<LineRect> {
    // Ao trocar o texto, o desenho pode vir antes do novo layout.
    if (range.end > layoutInput.text.length) return emptyList()
    val first = getLineForOffset(range.start)
    val last = getLineForOffset(range.end)
    return (first..last).map { line ->
        lineRect(
            line,
            left = if (line == first) getHorizontalPosition(range.start, true) else getLineLeft(line),
            right = if (line == last) getHorizontalPosition(range.end, true) else getLineRight(line),
        )
    }.filter { it.right > it.left }
}

private fun TextLayoutResult.lineRect(line: Int, left: Float, right: Float) =
    LineRect(left, right, getLineTop(line), getLineBottom(line), getLineBaseline(line))

/** Pinta uma linha de grifo, como um marca-texto atrás das palavras. */
fun DrawScope.drawHighlight(line: LineRect, fontPx: Float, color: Color) {
    val padding = 3.dp.toPx()
    drawRoundRect(
        color,
        Offset(line.left - padding, line.baseline - fontPx * 1.02f),
        Size(line.right - line.left + 2 * padding, fontPx * 1.4f),
        CornerRadius(padding),
    )
}

/** Trecho bíblico curto, com a cor em todo ele ou só nas partes indicadas. */
@Composable
fun HighlightedText(
    text: String,
    color: HighlightColor?,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    parts: List<TextRange>? = null,
) {
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val paint = color?.colorFor(BibliaThemeTokens.extras.isDark)
    Text(
        text,
        modifier.drawBehind {
            val result = layout ?: return@drawBehind
            if (paint == null) return@drawBehind
            val lines = if (parts == null) {
                List(result.lineCount) { line ->
                    result.lineRect(line, result.getLineLeft(line), result.getLineRight(line))
                }
            } else {
                // O que as reticências esconderam não é pintado.
                val visibleEnd = result.getLineEnd(result.lineCount - 1, visibleEnd = true)
                parts.filter { it.end <= visibleEnd }.flatMap { result.lineRects(it) }
            }
            lines.forEach { drawHighlight(it, 16.sp.toPx(), paint) }
        },
        color = MaterialTheme.colorScheme.onBackground,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp, lineHeight = 25.6.sp),
        onTextLayout = { layout = it },
    )
}
