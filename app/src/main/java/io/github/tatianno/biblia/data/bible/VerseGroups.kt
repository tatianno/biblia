package io.github.tatianno.biblia.data.bible

/** Agrupa versículos seguidos: {2, 16, 17} vira [2..2, 16..17]. */
fun groupConsecutive(verses: Collection<Int>): List<IntRange> {
    val groups = mutableListOf<IntRange>()
    for (verse in verses.toSortedSet()) {
        val last = groups.lastOrNull()
        if (last != null && verse == last.last + 1) {
            groups[groups.lastIndex] = last.first..verse
        } else {
            groups += verse..verse
        }
    }
    return groups
}
