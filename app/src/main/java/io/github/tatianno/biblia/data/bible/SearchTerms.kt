package io.github.tatianno.biblia.data.bible

import java.text.Normalizer

/** Palavra buscada, já sem acentos e em minúsculas. */
data class SearchTerm(val text: String, val prefix: Boolean) {
    fun matches(foldedWord: String) =
        if (prefix) foldedWord.startsWith(text) else foldedWord == text
}

data class SearchResults(
    val terms: List<SearchTerm>,
    val total: Int,
    val verses: List<VerseSearchResult>,
)

private val WORD_REGEX = Regex("[\\p{L}\\p{N}]+")
private val MARKS_REGEX = Regex("\\p{Mn}+")

/** Até este tamanho o começo diria pouco: "fé" acharia "fez" e "feriu". */
private const val WHOLE_WORD_MAX_LENGTH = 3

private fun fold(text: String): String =
    Normalizer.normalize(text, Normalizer.Form.NFD).replace(MARKS_REGEX, "").lowercase()

/** Só letras e números viram termos, então nada do que se digita quebra a sintaxe do FTS4. */
fun searchTerms(rawQuery: String): List<SearchTerm> =
    WORD_REGEX.findAll(fold(rawQuery))
        .map { SearchTerm(it.value, prefix = it.value.length > WHOLE_WORD_MAX_LENGTH) }
        .distinct()
        .toList()

fun List<SearchTerm>.toFtsQuery(): String =
    joinToString(" ") { if (it.prefix) "${it.text}*" else it.text }

/** Onde estão, no texto original, as palavras que correspondem à busca. */
fun findMatches(text: String, terms: List<SearchTerm>): List<IntRange> =
    WORD_REGEX.findAll(text)
        .filter { word -> fold(word.value).let { folded -> terms.any { it.matches(folded) } } }
        .map { it.range }
        .toList()

private const val MAX_LEAD = 80
private const val EXCERPT_LEAD = 40

/** Em versículos longos, começa perto da palavra encontrada, para ela sempre aparecer. */
fun searchExcerpt(text: String, terms: List<SearchTerm>): String {
    val firstMatch = findMatches(text, terms).firstOrNull()?.first ?: return text
    if (firstMatch <= MAX_LEAD) return text
    val start = text.indexOf(' ', firstMatch - EXCERPT_LEAD) + 1
    return "…" + text.substring(start)
}
