package io.github.tatianno.biblia.data.user

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(
    tableName = "highlights",
    indices = [
        Index(name = "idx_highlights_chapter", value = ["book_id", "chapter"]),
    ],
)
data class HighlightEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "book_id")
    val bookId: Int,
    val chapter: Int,
    val verse: Int,
    @ColumnInfo(name = "translation_id")
    val translationId: String? = null,
    @ColumnInfo(name = "start_offset")
    val startOffset: Int? = null,
    @ColumnInfo(name = "end_offset")
    val endOffset: Int? = null,
    @ColumnInfo(name = "color_hex")
    val colorHex: String,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
)

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String? = null,
    val body: String,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
)

@Entity(
    tableName = "note_links",
    primaryKeys = ["note_id", "book_id", "chapter", "verse_start", "verse_end"],
    foreignKeys = [
        ForeignKey(
            entity = NoteEntity::class,
            parentColumns = ["id"],
            childColumns = ["note_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(name = "idx_note_links_chapter", value = ["book_id", "chapter"]),
    ],
)
data class NoteLinkEntity(
    @ColumnInfo(name = "note_id")
    val noteId: Long,
    @ColumnInfo(name = "book_id")
    val bookId: Int,
    val chapter: Int,
    @ColumnInfo(name = "verse_start")
    val verseStart: Int,
    @ColumnInfo(name = "verse_end")
    val verseEnd: Int,
)

data class NoteWithLinks(
    @Embedded
    val note: NoteEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "note_id",
    )
    val links: List<NoteLinkEntity>,
) {
    /** Uma nota pertence a um só capítulo, mas pode cobrir trechos separados dele. */
    val verses: Set<Int>
        get() = links.flatMap { it.verseStart..it.verseEnd }.toSet()
}
