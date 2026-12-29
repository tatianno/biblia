package io.github.tatianno.biblia.data.bible

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Fts4
import androidx.room.FtsOptions
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "translations")
data class TranslationEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val language: String,
    val year: Int?,
    val license: String?,
)

@Entity(
    tableName = "books",
    indices = [
        Index(name = "idx_books_code", value = ["code"], unique = true),
    ],
)
data class BookEntity(
    @PrimaryKey
    val id: Int,
    val code: String,
    val name: String,
    val abbrev: String,
    val testament: String,
    @ColumnInfo(name = "chapters_count")
    val chaptersCount: Int,
)

@Entity(
    tableName = "verses",
    foreignKeys = [
        ForeignKey(
            entity = TranslationEntity::class,
            parentColumns = ["id"],
            childColumns = ["translation_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["id"],
            childColumns = ["book_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(
            name = "idx_verses_unique",
            value = ["translation_id", "book_id", "chapter", "verse"],
            unique = true,
        ),
        Index(
            name = "idx_verses_lookup",
            value = ["translation_id", "book_id", "chapter"],
        ),
    ],
)
data class VerseEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    @ColumnInfo(name = "translation_id")
    val translationId: String,
    @ColumnInfo(name = "book_id")
    val bookId: Int,
    val chapter: Int,
    val verse: Int,
    val text: String,
)

@Fts4(
    contentEntity = VerseEntity::class,
    tokenizer = FtsOptions.TOKENIZER_UNICODE61,
)
@Entity(tableName = "verses_fts")
data class VerseFtsEntity(
    val text: String,
)

data class VerseSearchResult(
    val id: Int,
    @ColumnInfo(name = "translation_id")
    val translationId: String,
    @ColumnInfo(name = "book_id")
    val bookId: Int,
    val chapter: Int,
    val verse: Int,
    val text: String,
    @ColumnInfo(name = "book_name")
    val bookName: String,
    @ColumnInfo(name = "book_abbrev")
    val bookAbbrev: String,
)
