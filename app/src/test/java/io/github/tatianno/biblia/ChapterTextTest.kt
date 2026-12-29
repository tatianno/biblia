package io.github.tatianno.biblia

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import io.github.tatianno.biblia.data.bible.VerseEntity
import io.github.tatianno.biblia.ui.reader.buildChapterText
import org.junit.Assert.assertEquals
import org.junit.Test

class ChapterTextTest {
    @Test
    fun joinsVersesWithStyledNumbers() {
        val verses = listOf("Haja luz.", "E houve luz.").mapIndexed { i, text ->
            VerseEntity(i, "blivre", 1, 1, i + 1, text)
        }
        val result = buildChapterText(verses, Color.Red)
        val text = result.text
        assertEquals("1\u00A0Haja luz. 2\u00A0E houve luz.", text.text)
        assertEquals(
            listOf("1\u00A0", "2\u00A0"),
            text.spanStyles.map { text.text.substring(it.start, it.end) },
        )
        assertEquals(
            mapOf(1 to "1\u00A0Haja luz.", 2 to "2\u00A0E houve luz."),
            result.ranges.mapValues { (_, range) -> text.text.substring(range.start, range.end) },
        )
    }

    @Test
    fun versesDoNotLookLikeWebLinks() {
        val verses = listOf(VerseEntity(1, "blivre", 1, 1, 1, "Haja luz."))
        val text = buildChapterText(verses, Color.Red).text
        val link = text.getLinkAnnotations(0, text.length).single().item
        // Estilo nulo faria o Material aplicar cor e sublinhado de link.
        assertEquals(SpanStyle(), link.styles?.style)
    }

    @Test
    fun marksVersesWithNotes() {
        val verses = listOf(1, 2).map { VerseEntity(it, "blivre", 1, 1, it, "Texto.") }
        assertEquals(
            "1\u00A0Texto. 2•\u00A0Texto.",
            buildChapterText(verses, Color.Red, setOf(2)).text.text,
        )
    }
}
