package io.github.tatianno.biblia.ui.image

import io.github.tatianno.biblia.data.bible.ChapterRef
import io.github.tatianno.biblia.data.bible.VerseEntity
import io.github.tatianno.biblia.data.bible.groupConsecutive
import io.github.tatianno.biblia.ui.reader.formatReference

data class VerseImageContent(
    val text: String,
    val reference: String,
    val credit: String,
    val firstVerse: Int,
)

private const val PSALMS = 19
private const val STANZA_VERSES = 8
private val StanzaTitle = Regex("""^\p{L}+: """)

/** Monta o texto da imagem. Trechos separados ficam ligados por "[…]", para não parecerem um só. */
fun verseImageContent(
    ref: ChapterRef,
    verses: List<VerseEntity>,
    translationName: String,
): VerseImageContent {
    val texts = verses.associate { it.verse to imageText(it) }
    return VerseImageContent(
        text = groupConsecutive(texts.keys).joinToString(" […] ") { group ->
            group.mapNotNull { texts[it] }.joinToString(" ")
        },
        reference = formatReference(ref, texts.keys),
        credit = translationName,
        firstVerse = texts.keys.minOrNull() ?: 0,
    )
}

/** Em Salmos 119, cada estrofe abre com o nome de uma letra hebraica, que não é parte do verso. */
private fun imageText(verse: VerseEntity): String {
    val opensStanza = verse.bookId == PSALMS && verse.chapter == 119 &&
        verse.verse % STANZA_VERSES == 1
    return if (opensStanza) verse.text.replaceFirst(StanzaTitle, "") else verse.text
}
