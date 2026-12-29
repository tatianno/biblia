package io.github.tatianno.biblia.ui.reader

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.em
import io.github.tatianno.biblia.data.bible.VerseEntity

private const val NO_BREAK_SPACE = '\u00A0'

/** Monta o capítulo em texto corrido, com o número de cada versículo sobrescrito. */
fun buildChapterText(verses: List<VerseEntity>, numberColor: Color): AnnotatedString {
    val numberStyle = SpanStyle(
        color = numberColor,
        fontSize = 0.62.em,
        fontWeight = FontWeight.SemiBold,
        baselineShift = BaselineShift(0.4f),
    )
    return buildAnnotatedString {
        verses.forEachIndexed { index, verse ->
            if (index > 0) append(' ')
            // O espaço rígido impede que o número fique sozinho no fim da linha.
            withStyle(numberStyle) {
                append(verse.verse.toString())
                append(NO_BREAK_SPACE)
            }
            append(verse.text)
        }
    }
}
