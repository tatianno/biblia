package io.github.tatianno.biblia.ui.reader

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.em
import io.github.tatianno.biblia.data.bible.VerseEntity

private const val NO_BREAK_SPACE = '\u00A0'
private const val NOTE_MARK = '•'

/** Texto corrido do capítulo e o trecho que cada versículo ocupa nele. */
class ChapterText(val text: AnnotatedString, val ranges: Map<Int, TextRange>)

/**
 * Monta o capítulo em texto corrido, com o número de cada versículo sobrescrito.
 * Um ponto ao lado do número marca onde começa uma anotação.
 * Cada versículo é um link, o que o torna tocável também por leitores de tela e teclado.
 */
fun buildChapterText(
    verses: List<VerseEntity>,
    numberColor: Color,
    notedVerses: Set<Int> = emptySet(),
    onVerseClick: (Int) -> Unit = {},
): ChapterText {
    val numberStyle = SpanStyle(
        color = numberColor,
        fontSize = 0.62.em,
        fontWeight = FontWeight.SemiBold,
        baselineShift = BaselineShift(0.4f),
    )
    // Sem estilo próprio, o Material pintaria e sublinharia o texto como link de site.
    val linkStyles = TextLinkStyles(
        style = SpanStyle(),
        focusedStyle = SpanStyle(background = numberColor.copy(alpha = 0.16f)),
    )
    val ranges = mutableMapOf<Int, TextRange>()
    val text = buildAnnotatedString {
        verses.forEachIndexed { index, verse ->
            if (index > 0) append(' ')
            val start = length
            val link = LinkAnnotation.Clickable(verse.verse.toString(), linkStyles) {
                onVerseClick(verse.verse)
            }
            withLink(link) {
                // O espaço rígido impede que o número fique sozinho no fim da linha.
                withStyle(numberStyle) {
                    append(verse.verse.toString())
                    if (verse.verse in notedVerses) append(NOTE_MARK)
                    append(NO_BREAK_SPACE)
                }
                append(verse.text)
            }
            ranges[verse.verse] = TextRange(start, length)
        }
    }
    return ChapterText(text, ranges)
}
