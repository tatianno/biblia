package io.github.tatianno.biblia

import io.github.tatianno.biblia.data.bible.BookEntity
import io.github.tatianno.biblia.data.bible.groupConsecutive
import io.github.tatianno.biblia.data.user.HighlightEntity
import io.github.tatianno.biblia.ui.studies.groupHighlights
import io.github.tatianno.biblia.ui.theme.HighlightColor
import org.junit.Assert.assertEquals
import org.junit.Test

class StudiesTest {
    private val john = BookEntity(43, "JHN", "João", "Jo", "NT", 21)

    private fun highlight(verse: Int, color: HighlightColor, time: Long) =
        HighlightEntity(0, 43, 3, verse, colorHex = color.hex, createdAt = time, updatedAt = time)

    @Test
    fun groupsVerses() {
        assertEquals(listOf(2..2, 16..18, 21..21), groupConsecutive(listOf(18, 2, 16, 21, 17)))
        assertEquals(emptyList<IntRange>(), groupConsecutive(emptyList()))
    }

    @Test
    fun joinsHighlightsMadeTogether() {
        val passages = groupHighlights(
            listOf(
                highlight(16, HighlightColor.GOLD, 1),
                highlight(17, HighlightColor.GOLD, 1),
                highlight(20, HighlightColor.GOLD, 1),
                // Seguido, mas grifado em outro momento e com outra cor.
                highlight(18, HighlightColor.SKY, 2),
            ),
            mapOf(43 to john),
        )
        assertEquals(listOf(18..18, 16..17, 20..20), passages.map { it.verses })
        assertEquals(HighlightColor.SKY, passages.first().color)
    }
}
