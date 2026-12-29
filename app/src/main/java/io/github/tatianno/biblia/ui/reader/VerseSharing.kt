package io.github.tatianno.biblia.ui.reader

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.widget.Toast
import io.github.tatianno.biblia.R
import io.github.tatianno.biblia.data.bible.ChapterRef
import io.github.tatianno.biblia.data.bible.VerseEntity

/** Ex.: "João 3:16", "João 3:16–18" ou "João 3:16–18, 21". */
fun formatReference(ref: ChapterRef, verses: Set<Int>): String {
    val groups = mutableListOf<IntRange>()
    for (verse in verses.sorted()) {
        val last = groups.lastOrNull()
        if (last != null && verse == last.last + 1) {
            groups[groups.lastIndex] = last.first..verse
        } else {
            groups += verse..verse
        }
    }
    val numbers = groups.joinToString(", ") {
        if (it.first == it.last) "${it.first}" else "${it.first}–${it.last}"
    }
    return "${ref.book.name} ${ref.chapter}:$numbers"
}

/** Texto dos versículos seguido da referência e do nome da tradução. */
fun formatVersesForCopy(
    ref: ChapterRef,
    verses: List<VerseEntity>,
    translationName: String,
): String {
    val text = verses.singleOrNull()?.text
        ?: verses.joinToString(" ") { "${it.verse} ${it.text}" }
    val reference = formatReference(ref, verses.map { it.verse }.toSet())
    return "$text\n$reference ($translationName)"
}

fun copyVerses(context: Context, text: String) {
    context.getSystemService(ClipboardManager::class.java)
        .setPrimaryClip(ClipData.newPlainText(null, text))
    // A partir do Android 13 o próprio sistema confirma a cópia.
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        Toast.makeText(context, R.string.copied, Toast.LENGTH_SHORT).show()
    }
}
