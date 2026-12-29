package io.github.tatianno.biblia

import androidx.compose.ui.graphics.Color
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
        assertEquals("1\u00A0Haja luz. 2\u00A0E houve luz.", result.text)
        assertEquals(
            listOf("1\u00A0", "2\u00A0"),
            result.spanStyles.map { result.text.substring(it.start, it.end) },
        )
    }
}
