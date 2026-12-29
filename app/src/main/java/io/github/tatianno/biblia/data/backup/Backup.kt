package io.github.tatianno.biblia.data.backup

import io.github.tatianno.biblia.data.user.HighlightEntity
import io.github.tatianno.biblia.data.user.NoteWithLinks

/** Grifos e anotações de um arquivo de backup. Os ids não valem nada fora do banco de origem. */
data class Backup(
    val createdAt: Long,
    val highlights: List<HighlightEntity>,
    val notes: List<NoteWithLinks>,
    /** Itens do arquivo que não puderam ser lidos. */
    val skipped: Int = 0,
) {
    val isEmpty: Boolean get() = highlights.isEmpty() && notes.isEmpty()
}

data class RestorePlan(
    val newHighlights: List<HighlightEntity>,
    val updatedHighlights: List<HighlightEntity>,
    val newNotes: List<NoteWithLinks>,
    val updatedNotes: List<NoteWithLinks>,
) {
    val isEmpty: Boolean
        get() = newHighlights.isEmpty() && updatedHighlights.isEmpty() &&
            newNotes.isEmpty() && updatedNotes.isEmpty()
}

/**
 * Decide como juntar o backup ao que já existe. Nada é apagado: o que falta é adicionado, e o
 * que está nos dois lugares só muda quando a versão do backup é mais recente.
 */
fun planRestore(
    currentHighlights: List<HighlightEntity>,
    currentNotes: List<NoteWithLinks>,
    backup: Backup,
): RestorePlan {
    val highlights = merge(currentHighlights, backup.highlights, { it.key }, { it.updatedAt })
    val notes = merge(currentNotes, backup.notes, { it.key }, { it.note.updatedAt })
    return RestorePlan(
        newHighlights = highlights.added.map { it.copy(id = 0) },
        updatedHighlights = highlights.updated.map { (current, new) -> new.copy(id = current.id) },
        newNotes = notes.added.map { it.copy(note = it.note.copy(id = 0)) },
        updatedNotes = notes.updated.map { (current, new) ->
            new.copy(note = new.note.copy(id = current.note.id))
        },
    )
}

private val HighlightEntity.key: Any
    get() = listOf(bookId, chapter, verse, translationId, startOffset, endOffset)

/** O instante de criação identifica a nota, e editar o texto não o altera. */
private val NoteWithLinks.key: Any
    get() = Triple(note.createdAt, links.firstOrNull()?.bookId, links.firstOrNull()?.chapter)

private class Merge<T>(val added: List<T>, val updated: List<Pair<T, T>>)

private fun <T> merge(
    current: List<T>,
    incoming: List<T>,
    key: (T) -> Any,
    updatedAt: (T) -> Long,
): Merge<T> {
    val existing = current.associateBy(key)
    val newest = incoming.sortedBy(updatedAt).associateBy(key)
    return Merge(
        added = newest.filterKeys { it !in existing }.values.toList(),
        updated = newest.mapNotNull { (itemKey, item) ->
            existing[itemKey]?.takeIf { updatedAt(item) > updatedAt(it) }?.let { it to item }
        },
    )
}
