package io.github.tatianno.biblia.data.bible

data class ChapterRef(val book: BookEntity, val chapter: Int)

/** Navegação sequencial pela Bíblia, atravessando a fronteira entre os livros. */
object ChapterNavigation {

    /** Localiza a passagem; se ela não existir, usa a posição válida mais próxima. */
    fun resolve(books: List<BookEntity>, bookId: Int, chapter: Int): ChapterRef {
        val book = books.firstOrNull { it.id == bookId } ?: return ChapterRef(books.first(), 1)
        return ChapterRef(book, chapter.coerceIn(1, book.chaptersCount))
    }

    fun previous(books: List<BookEntity>, current: ChapterRef): ChapterRef? {
        if (current.chapter > 1) return current.copy(chapter = current.chapter - 1)
        val book = books.getOrNull(books.indexOf(current.book) - 1) ?: return null
        return ChapterRef(book, book.chaptersCount)
    }

    fun next(books: List<BookEntity>, current: ChapterRef): ChapterRef? {
        if (current.chapter < current.book.chaptersCount) {
            return current.copy(chapter = current.chapter + 1)
        }
        val book = books.getOrNull(books.indexOf(current.book) + 1) ?: return null
        return ChapterRef(book, 1)
    }
}
