package io.github.tatianno.biblia.data.backup

import io.github.tatianno.biblia.data.user.HighlightEntity
import io.github.tatianno.biblia.data.user.NoteEntity
import io.github.tatianno.biblia.data.user.NoteLinkEntity
import io.github.tatianno.biblia.data.user.NoteWithLinks
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** O arquivo não é um backup deste aplicativo. */
class InvalidBackupException(cause: Throwable? = null) : Exception(cause)

/** O backup foi feito por uma versão mais nova, com um formato que esta não conhece. */
class NewerBackupException : Exception()

/** Converte o backup de e para JSON. Mudanças incompatíveis exigem aumentar [VERSION]. */
object BackupFormat {
    private const val APP = "io.github.tatianno.biblia"
    private const val VERSION = 1

    /** Salmos 119 tem 176 versículos, e nenhum capítulo passa disso. */
    private const val MAX_VERSE = 176
    private val ColorPattern = Regex("#[0-9A-Fa-f]{6}")

    fun write(backup: Backup): String = JSONObject()
        .put("app", APP)
        .put("version", VERSION)
        .put("created_at", backup.createdAt)
        .put("highlights", JSONArray(backup.highlights.map(::highlightToJson)))
        .put("notes", JSONArray(backup.notes.map(::noteToJson)))
        .toString(1)

    /** [chapters] traz o número de capítulos de cada livro, para recusar passagens inexistentes. */
    fun read(text: String, chapters: Map<Int, Int>): Backup {
        try {
            val json = JSONObject(text)
            if (json.getString("app") != APP) throw InvalidBackupException()
            if (json.getInt("version") > VERSION) throw NewerBackupException()
            val highlights = json.getJSONArray("highlights")
            val notes = json.getJSONArray("notes")
            val validHighlights = highlights.readEach { highlightFromJson(it, chapters) }
            val validNotes = notes.readEach { noteFromJson(it, chapters) }
            return Backup(
                createdAt = json.getLong("created_at"),
                highlights = validHighlights,
                notes = validNotes,
                skipped = highlights.length() + notes.length() -
                    validHighlights.size - validNotes.size,
            )
        } catch (e: JSONException) {
            throw InvalidBackupException(e)
        }
    }

    /** Um item estragado fica de fora sem impedir a leitura dos outros. */
    private fun <T : Any> JSONArray.readEach(read: (JSONObject) -> T?): List<T> =
        (0 until length()).mapNotNull { index ->
            try {
                read(getJSONObject(index))
            } catch (_: JSONException) {
                null
            }
        }

    private fun highlightToJson(highlight: HighlightEntity) = JSONObject()
        .put("book", highlight.bookId)
        .put("chapter", highlight.chapter)
        .put("verse", highlight.verse)
        // Valores nulos não são gravados.
        .put("translation", highlight.translationId)
        .put("start_offset", highlight.startOffset)
        .put("end_offset", highlight.endOffset)
        .put("color", highlight.colorHex)
        .put("created_at", highlight.createdAt)
        .put("updated_at", highlight.updatedAt)

    private fun highlightFromJson(json: JSONObject, chapters: Map<Int, Int>): HighlightEntity? {
        val highlight = HighlightEntity(
            bookId = json.getInt("book"),
            chapter = json.getInt("chapter"),
            verse = json.getInt("verse"),
            translationId = if (json.isNull("translation")) null else json.getString("translation"),
            startOffset = if (json.isNull("start_offset")) null else json.getInt("start_offset"),
            endOffset = if (json.isNull("end_offset")) null else json.getInt("end_offset"),
            colorHex = json.getString("color"),
            createdAt = json.getLong("created_at"),
            updatedAt = json.getLong("updated_at"),
        )
        return highlight.takeIf {
            chapters.has(it.bookId, it.chapter) && it.verse in 1..MAX_VERSE &&
                ColorPattern.matches(it.colorHex)
        }
    }

    private fun noteToJson(item: NoteWithLinks) = JSONObject()
        .put("title", item.note.title)
        .put("body", item.note.body)
        .put("created_at", item.note.createdAt)
        .put("updated_at", item.note.updatedAt)
        .put(
            "passages",
            JSONArray(
                item.links.map {
                    JSONObject()
                        .put("book", it.bookId)
                        .put("chapter", it.chapter)
                        .put("verse_start", it.verseStart)
                        .put("verse_end", it.verseEnd)
                },
            ),
        )

    private fun noteFromJson(json: JSONObject, chapters: Map<Int, Int>): NoteWithLinks? {
        val links = json.getJSONArray("passages")
            .readEach { passage ->
                NoteLinkEntity(
                    noteId = 0,
                    bookId = passage.getInt("book"),
                    chapter = passage.getInt("chapter"),
                    verseStart = passage.getInt("verse_start"),
                    verseEnd = passage.getInt("verse_end"),
                ).takeIf {
                    chapters.has(it.bookId, it.chapter) && it.verseStart >= 1 &&
                        it.verseEnd in it.verseStart..MAX_VERSE
                }
            }
        // Uma nota pertence a um só capítulo.
        val first = links.firstOrNull() ?: return null
        val note = NoteEntity(
            title = if (json.isNull("title")) null else json.getString("title"),
            body = json.getString("body"),
            createdAt = json.getLong("created_at"),
            updatedAt = json.getLong("updated_at"),
        )
        return NoteWithLinks(
            note,
            links.filter { it.bookId == first.bookId && it.chapter == first.chapter }.distinct(),
        )
    }

    private fun Map<Int, Int>.has(bookId: Int, chapter: Int) = chapter in 1..(this[bookId] ?: 0)
}
